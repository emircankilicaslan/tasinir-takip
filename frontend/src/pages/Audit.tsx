import { useState } from 'react';
import { api, AuditEntry, dateTime, labels, Page } from '../api';
import { ErrorBox, Pager, Table, Title, useLoad } from '../ui';

export default function Audit() {
  const [entityType, setType] = useState('');
  const [username, setUsername] = useState('');
  const [page, setPage] = useState(0);
  const list = useLoad(() => api<Page<AuditEntry>>(
    `/audit?${new URLSearchParams({ entityType, username, page: String(page), size: '15' })}`), [entityType, username, page]);
  return (
    <>
      <Title>Denetim İzi</Title>
      <div className="mb-3 grid gap-2 sm:grid-cols-2">
        <input className="input" aria-label="Kullanıcı adı" placeholder="Kullanıcı adı (tam)" value={username} onChange={e => { setUsername(e.target.value); setPage(0); }} />
        <select className="input" aria-label="Kayıt türü" value={entityType} onChange={e => { setType(e.target.value); setPage(0); }}>
          <option value="">Tüm kayıt türleri</option>
          {['Asset', 'Assignment', 'ServiceRequest', 'AppUser', 'StockCount'].map(t => <option key={t} value={t}>{labels[t]}</option>)}
        </select>
      </div>
      <ErrorBox message={list.error} />
      <Table head={['Zaman', 'Kullanıcı', 'IP', 'İşlem', 'Kayıt', 'Değişiklik']} empty={list.data?.content.length === 0}>
        {list.data?.content.map(e => (
          <tr key={e.id} className="align-top">
            <td className="whitespace-nowrap">{dateTime(e.occurredAt)}</td><td>{e.username}</td><td>{e.ipAddress ?? '—'}</td>
            <td>{labels[e.action]}</td><td className="whitespace-nowrap">{labels[e.entityType] ?? e.entityType} #{e.entityId}</td>
            <td className="max-w-md break-all font-mono text-xs">
              {e.oldValues && <div className="text-red-700">− {e.oldValues}</div>}
              {e.newValues && <div className="text-green-800">+ {e.newValues}</div>}
            </td>
          </tr>
        ))}
      </Table>
      <Pager page={list.data} onChange={setPage} />
    </>
  );
}
