import { FormEvent, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, Asset, AssetDetail, date, Page, Unit, User } from '../api';
import { Badge, ErrorBox, Field, Modal, Pager, Table, Title, useAction, useLoad } from '../ui';

const empty = { tag: '', name: '', category: '', serialNo: '', unitId: '', acquiredOn: '', warrantyUntil: '' };

export default function Assets({ user }: { user: User }) {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('');
  const [unitId, setUnitId] = useState('');
  const [page, setPage] = useState(0);
  const [edit, setEdit] = useState<Asset | 'new'>();
  const [open, setOpen] = useState<number>();
  const units = useLoad(() => api<Unit[]>('/units'), []);
  const list = useLoad(() => api<Page<Asset>>(
    `/assets?${new URLSearchParams({ q, status, unitId, page: String(page), size: '10' })}`), [q, status, unitId, page]);
  const filter = (set: (v: string) => void) => (v: string) => { set(v); setPage(0); };

  return (
    <>
      <Title action={<button className="btn" onClick={() => setEdit('new')}>Yeni demirbaş</button>}>Demirbaşlar</Title>
      <div className="mb-3 grid gap-2 sm:grid-cols-3">
        <input className="input" aria-label="Ara" placeholder="Kod, ad veya seri no ara" value={q} onChange={e => filter(setQ)(e.target.value)} />
        <select className="input" aria-label="Birim" value={unitId} onChange={e => filter(setUnitId)(e.target.value)}>
          <option value="">Tüm birimler</option>
          {units.data?.map(u => <option key={u.id} value={u.id}>{u.name}</option>)}
        </select>
        <select className="input" aria-label="Durum" value={status} onChange={e => filter(setStatus)(e.target.value)}>
          <option value="">Tüm durumlar</option>
          <option value="DEPODA">Depoda</option><option value="ONAY_BEKLIYOR">Onay bekliyor</option>
          <option value="ZIMMETLI">Zimmetli</option><option value="HURDA">Hurda</option>
        </select>
      </div>
      <ErrorBox message={list.error} />
      <Table head={['Kod', 'Ad', 'Birim', 'Durum', 'Garanti bitişi', '']} empty={list.data?.content.length === 0}>
        {list.data?.content.map(a => (
          <tr key={a.id}>
            <td className="whitespace-nowrap font-mono">{a.tag}</td><td>{a.name}</td><td>{a.unitName}</td><td><Badge value={a.status} /></td>
            <td>{date(a.warrantyUntil)}</td>
            <td className="space-x-2 whitespace-nowrap text-right">
              <button className="btn-light" onClick={() => setOpen(a.id)}>Ayrıntı</button>
              <button className="btn-light" onClick={() => setEdit(a)}>Düzenle</button>
            </td>
          </tr>
        ))}
      </Table>
      <Pager page={list.data} onChange={setPage} />
      {edit && <AssetForm asset={edit === 'new' ? undefined : edit} units={units.data ?? []}
        onClose={() => setEdit(undefined)} onSaved={() => { setEdit(undefined); list.reload(); }} />}
      {open !== undefined && <Detail id={open} user={user} onClose={() => setOpen(undefined)} onChanged={list.reload} />}
    </>
  );
}

function AssetForm({ asset, units, onClose, onSaved }: { asset?: Asset; units: Unit[]; onClose: () => void; onSaved: () => void }) {
  const [form, setForm] = useState(asset ? {
    tag: asset.tag, name: asset.name, category: asset.category, serialNo: asset.serialNo ?? '',
    unitId: String(asset.unitId), acquiredOn: asset.acquiredOn ?? '', warrantyUntil: asset.warrantyUntil ?? '',
  } : empty);
  const { error, run } = useAction(onSaved);
  const input = (key: keyof typeof empty, label: string, type = 'text', required = false) => (
    <Field label={label}>
      <input className="input" type={type} required={required} value={form[key]} onChange={e => setForm({ ...form, [key]: e.target.value })} />
    </Field>
  );
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const body = { ...form, unitId: Number(form.unitId), acquiredOn: form.acquiredOn || null, warrantyUntil: form.warrantyUntil || null };
    run(() => asset ? api(`/assets/${asset.id}`, 'PUT', body) : api('/assets', 'POST', body));
  };
  return (
    <Modal title={asset ? `${asset.tag} düzenle` : 'Yeni demirbaş'} onClose={onClose}>
      <ErrorBox message={error} />
      <form onSubmit={submit} className="grid gap-3 sm:grid-cols-2">
        {input('tag', 'Demirbaş kodu', 'text', true)}{input('name', 'Ad', 'text', true)}
        {input('category', 'Kategori', 'text', true)}{input('serialNo', 'Seri no')}
        <Field label="Birim">
          <select className="input" required value={form.unitId} onChange={e => setForm({ ...form, unitId: e.target.value })}>
            <option value="">Seçiniz</option>
            {units.map(u => <option key={u.id} value={u.id}>{u.name}</option>)}
          </select>
        </Field>
        {input('acquiredOn', 'Alım tarihi', 'date')}{input('warrantyUntil', 'Garanti bitişi', 'date')}
        <div className="flex items-end justify-end"><button className="btn">Kaydet</button></div>
      </form>
    </Modal>
  );
}

function Detail({ id, user, onClose, onChanged }: { id: number; user: User; onClose: () => void; onChanged: () => void }) {
  const detail = useLoad(() => api<AssetDetail>(`/assets/${id}`), [id]);
  const users = useLoad(() => api<User[]>('/users'), []);
  const [target, setTarget] = useState('');
  const { error, run } = useAction(() => { detail.reload(); onChanged(); });
  const asset = detail.data?.asset;
  const active = detail.data?.history.find(a => a.status === 'ONAYLANDI');

  return (
    <Modal title={asset ? `${asset.tag} · ${asset.name}` : 'Demirbaş'} onClose={onClose}>
      <ErrorBox message={error || detail.error} />
      {asset && detail.data && (
        <div className="space-y-4 text-sm">
          <p><Badge value={asset.status} /> · {asset.category} · {asset.unitName} · Seri no: {asset.serialNo || '—'}</p>
          {detail.data.faultCount >= 3 && (
            <p className="rounded border border-amber-300 bg-amber-50 p-2">
              Bu cihaz için {detail.data.faultCount} arıza kaydı var. Onarım yerine yenileme değerlendirilmeli.
            </p>
          )}
          {asset.status === 'DEPODA' && (
            <form className="flex gap-2" onSubmit={e => { e.preventDefault(); run(() => api(`/assets/${id}/assign`, 'POST', { userId: Number(target) })); }}>
              <select className="input" aria-label="Personel" required value={target} onChange={e => setTarget(e.target.value)}>
                <option value="">Zimmetlenecek personel</option>
                {users.data?.map(u => <option key={u.id} value={u.id}>{u.fullName} ({u.unitName})</option>)}
              </select>
              <button className="btn">Zimmetle</button>
            </form>
          )}
          <div className="flex gap-2">
            {active && <button className="btn-light" onClick={() => run(() => api(`/assignments/${active.id}/return`, 'POST'))}>İade al</button>}
            {user.role === 'ADMIN' && asset.status === 'DEPODA' && (
              <button className="btn-light" onClick={() => confirm('Demirbaş hurdaya ayrılsın mı?') && run(() => api(`/assets/${id}/scrap`, 'POST'))}>Hurdaya ayır</button>
            )}
            {user.role === 'ADMIN' && (asset.status === 'DEPODA' || asset.status === 'HURDA') && (
              <button className="btn-light text-red-700" onClick={() => confirm('Kayıt pasife alınsın mı?') &&
                api(`/assets/${id}`, 'DELETE').then(() => { onChanged(); onClose(); })}>Sil (pasife al)</button>
            )}
          </div>
          <div>
            <h3 className="mb-1 font-semibold">Zimmet geçmişi</h3>
            {detail.data.history.length === 0 && <p className="text-slate-500">Henüz zimmet yok.</p>}
            <ul className="divide-y">
              {detail.data.history.map(h => (
                <li key={h.id} className="flex items-center justify-between py-2">
                  <span>{h.userName} · {date(h.assignedAt)}</span>
                  <span className="space-x-2"><Badge value={h.status} /><Link className="text-blue-800 underline" to={`/tutanak/${h.id}`}>Tutanak</Link></span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
    </Modal>
  );
}
