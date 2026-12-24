import { FormEvent, useState } from 'react';
import { api, Count, CountDetail, date, dateTime, Unit, User } from '../api';
import { ErrorBox, Table, Title, useAction, useLoad } from '../ui';

export default function Counts({ user }: { user: User }) {
  const counts = useLoad(() => api<Count[]>('/counts'), []);
  const units = useLoad(() => api<Unit[]>('/units'), []);
  const [selected, setSelected] = useState<number>();
  const [name, setName] = useState(`${new Date().getFullYear()} yıl sonu sayımı`);
  const [unitId, setUnitId] = useState('');
  const { error, run } = useAction(counts.reload);

  const open = (e: FormEvent) => {
    e.preventDefault();
    run(async () => setSelected((await api<Count>('/counts', 'POST', { name, unitId: Number(unitId) })).id));
  };

  return (
    <>
      <Title>Yıl Sonu Sayımı</Title>
      <ErrorBox message={error || counts.error} />
      {user.role === 'ADMIN' && (
        <form onSubmit={open} className="card mb-4 grid gap-2 sm:grid-cols-[1fr_1fr_auto]">
          <input className="input" aria-label="Sayım adı" required value={name} onChange={e => setName(e.target.value)} />
          <select className="input" aria-label="Birim" required value={unitId} onChange={e => setUnitId(e.target.value)}>
            <option value="">Sayılacak birim</option>
            {units.data?.map(u => <option key={u.id} value={u.id}>{u.name}</option>)}
          </select>
          <button className="btn">Sayım aç</button>
        </form>
      )}
      <Table head={['Sayım', 'Birim', 'Başlangıç', 'Durum', '']} empty={counts.data?.length === 0}>
        {counts.data?.map(c => (
          <tr key={c.id} className={c.id === selected ? 'bg-blue-50' : ''}>
            <td>{c.name}</td><td>{c.unitName}</td><td>{date(c.startedAt)}</td><td>{c.closed ? 'Kapalı' : 'Açık'}</td>
            <td className="text-right"><button className="btn-light" onClick={() => setSelected(c.id)}>Görüntüle</button></td>
          </tr>
        ))}
      </Table>
      {selected !== undefined && <Sheet key={selected} id={selected} user={user} onClosed={counts.reload} />}
    </>
  );
}

function Sheet({ id, user, onClosed }: { id: number; user: User; onClosed: () => void }) {
  const detail = useLoad(() => api<CountDetail>(`/counts/${id}`), [id]);
  const [tag, setTag] = useState('');
  const { error, run } = useAction(detail.reload);
  const d = detail.data;
  if (!d) return <ErrorBox message={detail.error} />;

  const scan = async (e: FormEvent) => {
    e.preventDefault();
    if (await run(() => api(`/counts/${id}/scan`, 'POST', { tag }))) setTag('');
  };

  return (
    <section className="mt-6">
      <h2 className="mb-2 font-semibold">{d.count.name} · {d.count.unitName}</h2>
      <div className="mb-3 grid grid-cols-2 gap-2 sm:grid-cols-4">
        {([['Kayıtlı', d.expected], ['Bulunan', d.found], [d.count.closed ? 'Eksik' : 'Okutulmayan', d.missing], ['Fazla', d.surplus]] as const).map(([k, v]) =>
          <div key={k} className="card"><div className="label">{k}</div><div className="text-2xl font-semibold">{v}</div></div>)}
      </div>
      <ErrorBox message={error} />
      {!d.count.closed && (
        <form onSubmit={scan} className="mb-3 flex gap-2">
          <input className="input" aria-label="Demirbaş kodu" autoFocus required placeholder="Demirbaş kodunu okutun veya yazın" value={tag} onChange={e => setTag(e.target.value)} />
          <button className="btn">İşaretle</button>
          {user.role === 'ADMIN' && <button type="button" className="btn-light whitespace-nowrap" onClick={() =>
            confirm('Sayım kapatılsın mı? Kapatılan sayım değiştirilemez.') && run(async () => { await api(`/counts/${id}/close`, 'POST'); onClosed(); })}>Sayımı kapat</button>}
        </form>
      )}
      <Table head={['Kod', 'Ad', 'Sonuç', 'Okutulma']} empty={d.items.length === 0}>
        {d.items.map(i => (
          <tr key={i.tag}>
            <td className="font-mono">{i.tag}</td><td>{i.name}</td>
            <td className={!i.expected ? 'text-amber-700' : i.foundAt ? 'text-green-700' : 'text-red-700'}>
              {!i.expected ? 'Fazla (bu birimde kayıtlı değil)' : i.foundAt ? 'Bulundu' : d.count.closed ? 'Eksik' : 'Bekliyor'}
            </td>
            <td>{dateTime(i.foundAt)}</td>
          </tr>
        ))}
      </Table>
    </section>
  );
}
