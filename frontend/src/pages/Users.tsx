import { FormEvent, useState } from 'react';
import { api, labels, Unit, User } from '../api';
import { ErrorBox, Table, Title, useAction, useLoad } from '../ui';

const empty = { username: '', password: '', fullName: '', role: 'PERSONEL', unitId: '' };

export default function Users({ me }: { me: User }) {
  const users = useLoad(() => api<User[]>('/users'), []);
  const units = useLoad(() => api<Unit[]>('/units'), []);
  const [form, setForm] = useState(empty);
  const { error, run } = useAction(users.reload);
  const set = (k: keyof typeof empty) => (e: { target: { value: string } }) => setForm({ ...form, [k]: e.target.value });
  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (await run(() => api('/users', 'POST', { ...form, unitId: Number(form.unitId) }))) setForm(empty);
  };
  return (
    <>
      <Title>Kullanıcılar</Title>
      <ErrorBox message={error || users.error} />
      <form onSubmit={submit} className="card mb-4 grid gap-2 sm:grid-cols-3">
        <input className="input" aria-label="Kullanıcı adı" placeholder="Kullanıcı adı" required value={form.username} onChange={set('username')} />
        <input className="input" aria-label="Geçici parola" placeholder="Geçici parola (en az 8)" type="password" autoComplete="new-password" minLength={8} required value={form.password} onChange={set('password')} />
        <input className="input" aria-label="Ad soyad" placeholder="Ad soyad" required value={form.fullName} onChange={set('fullName')} />
        <select className="input" aria-label="Rol" value={form.role} onChange={set('role')}>
          {['PERSONEL', 'TEKNISYEN', 'ADMIN'].map(r => <option key={r} value={r}>{labels[r]}</option>)}
        </select>
        <select className="input" aria-label="Birim" required value={form.unitId} onChange={set('unitId')}>
          <option value="">Birim</option>
          {units.data?.map(u => <option key={u.id} value={u.id}>{u.name}</option>)}
        </select>
        <button className="btn">Kullanıcı ekle</button>
      </form>
      <Table head={['Ad soyad', 'Kullanıcı adı', 'Rol', 'Birim', '']} empty={users.data?.length === 0}>
        {users.data?.map(u => (
          <tr key={u.id}>
            <td>{u.fullName}</td><td>{u.username}</td><td>{labels[u.role]}</td><td>{u.unitName}</td>
            <td className="text-right">{u.id !== me.id && <button className="btn-light text-red-700" onClick={() =>
              confirm(`${u.fullName} pasife alınsın mı?`) && run(() => api(`/users/${u.id}`, 'DELETE'))}>Pasife al</button>}</td>
          </tr>
        ))}
      </Table>
    </>
  );
}
