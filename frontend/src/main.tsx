import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter, Navigate, NavLink, Route, Routes } from 'react-router-dom';
import { api, labels, Role, token, User } from './api';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import Assets from './pages/Assets';
import Assignments, { Receipt } from './pages/Assignments';
import Requests from './pages/Requests';
import Counts from './pages/Counts';
import Users from './pages/Users';
import Audit from './pages/Audit';
import './index.css';

const staff: Role[] = ['ADMIN', 'TEKNISYEN'];

function App() {
  const [user, setUser] = useState<User | null>();

  useEffect(() => {
    if (!token.get()) setUser(null);
    else api<User>('/auth/me').then(setUser).catch(() => setUser(null));
  }, []);

  if (user === undefined) return <p className="p-8">Yükleniyor…</p>;
  if (user === null) return <Login onLogin={setUser} />;

  // Menü yalnızca kolaylık içindir; yetki kararı her zaman sunucuda verilir.
  const menu = [
    { to: '/', text: 'Genel Bakış', element: <Dashboard user={user} />, roles: ['ADMIN', 'TEKNISYEN', 'PERSONEL'] },
    { to: '/demirbaslar', text: 'Demirbaşlar', element: <Assets user={user} />, roles: staff },
    { to: '/zimmetlerim', text: 'Zimmetlerim', element: <Assignments />, roles: ['ADMIN', 'TEKNISYEN', 'PERSONEL'] },
    { to: '/talepler', text: 'Talepler', element: <Requests user={user} />, roles: ['ADMIN', 'TEKNISYEN', 'PERSONEL'] },
    { to: '/sayimlar', text: 'Yıl Sonu Sayımı', element: <Counts user={user} />, roles: staff },
    { to: '/kullanicilar', text: 'Kullanıcılar', element: <Users me={user} />, roles: ['ADMIN'] },
    { to: '/denetim', text: 'Denetim İzi', element: <Audit />, roles: ['ADMIN'] },
  ].filter(m => m.roles.includes(user.role));

  return (
    <BrowserRouter>
      <div className="flex min-h-screen flex-col md:flex-row">
        <aside className="shrink-0 bg-blue-950 text-blue-50 md:w-60 print:hidden">
          <div className="border-b border-blue-900 p-4">
            <div className="font-semibold">Taşınır Takip</div>
            <div className="text-xs text-blue-300">Bilgi İşlem Daire Başkanlığı</div>
          </div>
          <nav className="flex flex-wrap gap-1 p-2 md:flex-col">
            {menu.map(m => (
              <NavLink key={m.to} to={m.to} end className={({ isActive }) =>
                `rounded px-3 py-2 text-sm ${isActive ? 'bg-blue-800 font-semibold' : 'hover:bg-blue-900'}`}>{m.text}</NavLink>
            ))}
          </nav>
          <div className="border-t border-blue-900 p-4 text-sm">
            <div>{user.fullName}</div>
            <div className="text-xs text-blue-300">{labels[user.role]}</div>
            <button className="mt-2 text-xs underline" onClick={() => { token.clear(); location.assign('/'); }}>Oturumu kapat</button>
          </div>
        </aside>
        <main className="min-w-0 flex-1 p-4 md:p-6">
          <Routes>
            {menu.map(m => <Route key={m.to} path={m.to} element={m.element} />)}
            <Route path="/tutanak/:id" element={<Receipt />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}

createRoot(document.getElementById('root')!).render(<StrictMode><App /></StrictMode>);
