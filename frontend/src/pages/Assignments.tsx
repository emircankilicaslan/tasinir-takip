import { Link, useParams } from 'react-router-dom';
import { api, Assignment, date, dateTime, labels } from '../api';
import { Badge, ErrorBox, Table, Title, useAction, useLoad } from '../ui';

export default function Assignments() {
  const list = useLoad(() => api<Assignment[]>('/assignments/mine'), []);
  const { error, run } = useAction(list.reload);
  return (
    <>
      <Title>Zimmetlerim</Title>
      <ErrorBox message={error || list.error} />
      <Table head={['Tutanak', 'Demirbaş', 'Tarih', 'Durum', '']} empty={list.data?.length === 0}>
        {list.data?.map(a => (
          <tr key={a.id}>
            <td><Link className="text-blue-800 underline" to={`/tutanak/${a.id}`}>{a.receiptNo}</Link></td>
            <td>{a.assetTag} · {a.assetName}</td><td>{date(a.assignedAt)}</td><td><Badge value={a.status} /></td>
            <td className="space-x-2 whitespace-nowrap text-right">
              {a.status === 'BEKLIYOR' && <>
                <button className="btn" onClick={() => run(() => api(`/assignments/${a.id}/accept`, 'POST'))}>Teslim aldım</button>
                <button className="btn-light" onClick={() => run(() => api(`/assignments/${a.id}/reject`, 'POST'))}>Reddet</button>
              </>}
            </td>
          </tr>
        ))}
      </Table>
    </>
  );
}

/** Yazdırılabilir zimmet tutanağı. */
export function Receipt() {
  const { id } = useParams();
  const { data, error } = useLoad(() => api<Assignment>(`/assignments/${id}`), [id]);
  if (!data) return <ErrorBox message={error} />;
  const rows = [
    ['Tutanak no', data.receiptNo], ['Demirbaş kodu', data.assetTag], ['Demirbaş', data.assetName],
    ['Seri no', data.serialNo || '—'], ['Teslim alan', `${data.userName} (${data.unitName})`],
    ['Teslim eden', data.assignedBy], ['Zimmet tarihi', dateTime(data.assignedAt)],
    ['Durum', labels[data.status]], ['Personel yanıtı', dateTime(data.respondedAt)], ['İade tarihi', dateTime(data.returnedAt)],
  ];
  return (
    <div className="mx-auto max-w-2xl bg-white p-8 shadow print:shadow-none">
      <h1 className="mb-6 text-center text-lg font-bold">TAŞINIR ZİMMET TUTANAĞI</h1>
      <table className="w-full border text-sm">
        <tbody>{rows.map(([k, v]) => <tr key={k} className="border"><th className="w-44 border p-2 text-left">{k}</th><td className="p-2">{v}</td></tr>)}</tbody>
      </table>
      <p className="mt-6 text-sm">Yukarıda bilgileri yazılı taşınır, görevde kullanılmak üzere teslim edilmiştir. Teslim alan, taşınırı korumak ve görevden ayrılırken iade etmekle yükümlüdür.</p>
      <div className="mt-12 flex justify-between text-sm"><span>Teslim eden (imza)</span><span>Teslim alan (imza)</span></div>
      <button className="btn mt-8 print:hidden" onClick={() => print()}>Yazdır</button>
    </div>
  );
}
