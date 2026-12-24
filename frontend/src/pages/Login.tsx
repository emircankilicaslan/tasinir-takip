import { FormEvent, useState } from 'react';
import { api, token, User } from '../api';
import { ErrorBox, Field, useAction } from '../ui';

export default function Login({ onLogin }: { onLogin: (u: User) => void }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const { error, run } = useAction();

  const submit = (e: FormEvent) => {
    e.preventDefault();
    run(async () => {
      const res = await api<{ token: string; user: User }>('/auth/login', 'POST', { username, password });
      token.set(res.token);
      onLogin(res.user);
    });
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-blue-950 p-4">
      <form onSubmit={submit} className="w-full max-w-sm space-y-4 rounded bg-white p-6 shadow-xl">
        <div className="text-center">
          <h1 className="text-xl font-semibold">Taşınır Takip Sistemi</h1>
          <p className="text-sm text-slate-500">Demirbaş zimmet, sayım ve destek talebi</p>
        </div>
        <ErrorBox message={error} />
        <Field label="Kullanıcı adı"><input className="input" autoComplete="username" required value={username} onChange={e => setUsername(e.target.value)} /></Field>
        <Field label="Parola"><input className="input" type="password" autoComplete="current-password" required value={password} onChange={e => setPassword(e.target.value)} /></Field>
        <button className="btn w-full">Giriş yap</button>
      </form>
    </div>
  );
}
