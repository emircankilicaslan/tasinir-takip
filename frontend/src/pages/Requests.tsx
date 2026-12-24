import { FormEvent, useState } from 'react';
import { api, Assignment, date, labels, Page, ServiceRequest, User } from '../api';
import { Badge, ErrorBox, Field, Modal, Pager, Table, Title, useAction, useLoad } from '../ui';

export default function Requests({ user }: { user: User }) {
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const [edit, setEdit] = useState<ServiceRequest | 'new'>();
  const [solve, setSolve] = useState<ServiceRequest>();
  const list = useLoad(() => api<Page<ServiceRequest>>(
    `/requests?${new URLSearchParams({ q, status, page: String(page), size: '10' })}`), [q, status, page]);
  const { error, run } = useAction(list.reload);
  const staff = user.role !== 'PERSONEL';

  return (
    <>
      <Title action={<button className="btn" onClick={() => setEdit('new')}>Yeni talep</button>}>Talepler</Title>
      <div className="mb-3 grid gap-2 sm:grid-cols-2">
        <input className="input" aria-label="Ara" placeholder="Başlıkta ara" value={q} onChange={e => { setQ(e.target.value); setPage(0); }} />
        <select className="input" aria-label="Durum" value={status} onChange={e => { setStatus(e.target.value); setPage(0); }}>
          <option value="">Tüm durumlar</option>
          {['ACIK', 'ISLEMDE', 'COZULDU', 'IPTAL'].map(s => <option key={s} value={s}>{labels[s]}</option>)}
        </select>
      </div>
      <ErrorBox message={error || list.error} />
      <Table head={['Tarih', 'Talep', 'Talep eden', 'Öncelik', 'Durum', '']} empty={list.data?.content.length === 0}>
        {list.data?.content.map(r => (
          <tr key={r.id}>
            <td>{date(r.createdAt)}</td>
            <td>
              <div className="font-medium">{r.title}</div>
              <div className="text-xs text-slate-500">{labels[r.type]}{r.assetTag && ` · ${r.assetTag}`} · {r.description}</div>
              {r.resolution && <div className="text-xs text-green-800">Çözüm: {r.resolution}</div>}
            </td>
            <td>{r.requesterName}</td><td><Badge value={r.priority} /></td><td><Badge value={r.status} /></td>
            <td className="space-x-2 whitespace-nowrap text-right">
              {r.status === 'ACIK' && staff && <button className="btn-light" onClick={() => run(() => api(`/requests/${r.id}/take`, 'POST'))}>Üstlen</button>}
              {r.status === 'ISLEMDE' && staff && <button className="btn-light" onClick={() => setSolve(r)}>Çöz</button>}
              {r.status === 'ACIK' && <>
                <button className="btn-light" onClick={() => setEdit(r)}>Düzenle</button>
                <button className="btn-light" onClick={() => confirm('Talep iptal edilsin mi?') && run(() => api(`/requests/${r.id}/cancel`, 'POST'))}>İptal</button>
              </>}
              {user.role === 'ADMIN' && <button className="btn-light text-red-700" onClick={() => confirm('Kayıt pasife alınsın mı?') && run(() => api(`/requests/${r.id}`, 'DELETE'))}>Sil</button>}
            </td>
          </tr>
        ))}
      </Table>
      <Pager page={list.data} onChange={setPage} />
      {edit && <RequestForm request={edit === 'new' ? undefined : edit} onClose={() => setEdit(undefined)}
        onSaved={() => { setEdit(undefined); list.reload(); }} />}
      {solve && <Resolve request={solve} onClose={() => setSolve(undefined)} onSaved={() => { setSolve(undefined); list.reload(); }} />}
    </>
  );
}

function RequestForm({ request, onClose, onSaved }: { request?: ServiceRequest; onClose: () => void; onSaved: () => void }) {
  const [form, setForm] = useState({
    type: request?.type ?? 'ARIZA', priority: request?.priority ?? 'NORMAL', title: request?.title ?? '',
    description: request?.description ?? '', assetId: request?.assetId ? String(request.assetId) : '',
  });
  const mine = useLoad(() => api<Assignment[]>('/assignments/mine'), []);
  const { error, run } = useAction(onSaved);
  const options = (mine.data ?? []).filter(a => a.status === 'ONAYLANDI').map(a => ({ id: a.assetId, text: `${a.assetTag} · ${a.assetName}` }));
  if (request?.assetId && !options.some(o => o.id === request.assetId)) options.push({ id: request.assetId, text: request.assetTag! });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const body = { ...form, assetId: form.assetId ? Number(form.assetId) : null };
    run(() => request ? api(`/requests/${request.id}`, 'PUT', body) : api('/requests', 'POST', body));
  };
  return (
    <Modal title={request ? 'Talebi düzenle' : 'Yeni talep'} onClose={onClose}>
      <ErrorBox message={error} />
      <form onSubmit={submit} className="space-y-3">
        <div className="grid gap-3 sm:grid-cols-2">
          <Field label="Tür">
            <select className="input" value={form.type} onChange={e => setForm({ ...form, type: e.target.value as ServiceRequest['type'] })}>
              {['ARIZA', 'YENI_DONANIM', 'DIGER'].map(v => <option key={v} value={v}>{labels[v]}</option>)}
            </select>
          </Field>
          <Field label="Öncelik">
            <select className="input" value={form.priority} onChange={e => setForm({ ...form, priority: e.target.value as ServiceRequest['priority'] })}>
              {['DUSUK', 'NORMAL', 'YUKSEK'].map(v => <option key={v} value={v}>{labels[v]}</option>)}
            </select>
          </Field>
        </div>
        <Field label="İlgili demirbaşım">
          <select className="input" value={form.assetId} onChange={e => setForm({ ...form, assetId: e.target.value })}>
            <option value="">Yok</option>
            {options.map(o => <option key={o.id} value={o.id}>{o.text}</option>)}
          </select>
        </Field>
        <Field label="Başlık"><input className="input" required maxLength={150} value={form.title} onChange={e => setForm({ ...form, title: e.target.value })} /></Field>
        <Field label="Açıklama"><textarea className="input" required rows={4} maxLength={2000} value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} /></Field>
        <div className="text-right"><button className="btn">Kaydet</button></div>
      </form>
    </Modal>
  );
}

function Resolve({ request, onClose, onSaved }: { request: ServiceRequest; onClose: () => void; onSaved: () => void }) {
  const [resolution, setResolution] = useState('');
  const { error, run } = useAction(onSaved);
  return (
    <Modal title={`Çözüm: ${request.title}`} onClose={onClose}>
      <ErrorBox message={error} />
      <form className="space-y-3" onSubmit={e => { e.preventDefault(); run(() => api(`/requests/${request.id}/resolve`, 'POST', { resolution })); }}>
        <Field label="Yapılan işlem"><textarea className="input" required rows={3} maxLength={1000} value={resolution} onChange={e => setResolution(e.target.value)} /></Field>
        <div className="text-right"><button className="btn">Çözüldü olarak kaydet</button></div>
      </form>
    </Modal>
  );
}
