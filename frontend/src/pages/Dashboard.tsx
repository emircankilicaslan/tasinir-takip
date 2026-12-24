import { Link } from 'react-router-dom';
import { api, Assignment, Page, ServiceRequest, User } from '../api';
import { ErrorBox, Table, Title, useLoad } from '../ui';

interface Summary {
  assets: { unit: string; total: number; assigned: number; inStore: number }[];
  requests: { unit: string; open: number; resolved: number }[];
}

const Stat = ({ label, value, to }: { label: string; value: number | undefined; to: string }) =>
  <Link to={to} className="card block hover:border-blue-800">
    <div className="label">{label}</div>
    <div className="text-3xl font-semibold text-blue-950">{value ?? '…'}</div>
  </Link>;

export default function Dashboard({ user }: { user: User }) {
  return user.role === 'PERSONEL' ? <Personal user={user} /> : <Institution />;
}

function Personal({ user }: { user: User }) {
  const mine = useLoad(() => api<Assignment[]>('/assignments/mine'), []);
  const open = useLoad(() => api<Page<ServiceRequest>>('/requests?status=ACIK&size=1'), []);
  const working = useLoad(() => api<Page<ServiceRequest>>('/requests?status=ISLEMDE&size=1'), []);
  return (
    <>
      <Title>Hoş geldiniz, {user.fullName}</Title>
      <ErrorBox message={mine.error || open.error} />
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Stat label="Üzerimdeki demirbaş" value={mine.data?.filter(a => a.status === 'ONAYLANDI').length} to="/zimmetlerim" />
        <Stat label="Onayımı bekleyen" value={mine.data?.filter(a => a.status === 'BEKLIYOR').length} to="/zimmetlerim" />
        <Stat label="Açık talebim" value={open.data?.totalElements} to="/talepler" />
        <Stat label="İşlemdeki talebim" value={working.data?.totalElements} to="/talepler" />
      </div>
    </>
  );
}

function Institution() {
  const { data, error } = useLoad(() => api<Summary>('/reports/summary'), []);
  const sum = <T,>(rows: T[] | undefined, pick: (r: T) => number) => rows?.reduce((n, r) => n + pick(r), 0);
  return (
    <>
      <Title>Kurum Genel Bakışı</Title>
      <ErrorBox message={error} />
      <div className="mb-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Stat label="Toplam demirbaş" value={sum(data?.assets, r => r.total)} to="/demirbaslar" />
        <Stat label="Zimmetli" value={sum(data?.assets, r => r.assigned)} to="/demirbaslar" />
        <Stat label="Açık talep" value={sum(data?.requests, r => r.open)} to="/talepler" />
        <Stat label="Çözülen talep" value={sum(data?.requests, r => r.resolved)} to="/talepler" />
      </div>
      <h2 className="mb-2 font-semibold">Birim bazında demirbaş dağılımı</h2>
      <Table head={['Birim', 'Toplam', 'Zimmetli', 'Depoda']} empty={data?.assets.length === 0}>
        {data?.assets.map(r => <tr key={r.unit}><td>{r.unit}</td><td>{r.total}</td><td>{r.assigned}</td><td>{r.inStore}</td></tr>)}
      </Table>
      <h2 className="mb-2 mt-6 font-semibold">Birim bazında destek talepleri</h2>
      <Table head={['Birim', 'Açık / işlemde', 'Çözülen']} empty={data?.requests.length === 0}>
        {data?.requests.map(r => <tr key={r.unit}><td>{r.unit}</td><td>{r.open}</td><td>{r.resolved}</td></tr>)}
      </Table>
    </>
  );
}
