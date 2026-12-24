import { ReactNode, useCallback, useEffect, useState } from 'react';
import { labels, Page } from './api';

/** Veri yükler; `reload` ile yeniler. Geç gelen eski yanıt yok sayılır. */
export function useLoad<T>(load: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T>();
  const [error, setError] = useState('');
  const [tick, setTick] = useState(0);
  useEffect(() => {
    let current = true;
    load().then(d => { if (current) { setData(d); setError(''); } })
      .catch((e: Error) => { if (current) setError(e.message); });
    return () => { current = false; };
  }, [...deps, tick]);
  return { data, error, reload: useCallback(() => setTick(t => t + 1), []) };
}

/** İşlem çalıştırır, hata iletisini gösterir. */
export function useAction(after?: () => void) {
  const [error, setError] = useState('');
  const run = async (action: () => Promise<unknown>) => {
    try {
      setError('');
      await action();
      after?.();
      return true;
    } catch (e) {
      setError((e as Error).message);
      return false;
    }
  };
  return { error, run };
}

export const ErrorBox = ({ message }: { message: string }) =>
  message ? <div role="alert" className="mb-3 rounded border border-red-300 bg-red-50 p-3 text-sm text-red-800">{message}</div> : null;

const colors: Record<string, string> = {
  DEPODA: 'bg-slate-100 text-slate-700', ZIMMETLI: 'bg-green-100 text-green-800', ONAYLANDI: 'bg-green-100 text-green-800',
  COZULDU: 'bg-green-100 text-green-800', ONAY_BEKLIYOR: 'bg-amber-100 text-amber-800', BEKLIYOR: 'bg-amber-100 text-amber-800',
  ACIK: 'bg-amber-100 text-amber-800', ISLEMDE: 'bg-blue-100 text-blue-800', HURDA: 'bg-red-100 text-red-800',
  REDDEDILDI: 'bg-red-100 text-red-800', YUKSEK: 'bg-red-100 text-red-800',
};
export const Badge = ({ value }: { value: string }) =>
  <span className={`whitespace-nowrap rounded px-2 py-0.5 text-xs font-medium ${colors[value] ?? 'bg-slate-100 text-slate-700'}`}>{labels[value] ?? value}</span>;

export const Title = ({ children, action }: { children: ReactNode; action?: ReactNode }) =>
  <div className="mb-4 flex items-center justify-between gap-3"><h1 className="text-xl font-semibold">{children}</h1>{action}</div>;

export function Table({ head, children, empty }: { head: string[]; children: ReactNode; empty: boolean }) {
  return (
    <div className="overflow-x-auto rounded border border-slate-200 bg-white">
      <table className="w-full text-left text-sm">
        <thead className="bg-slate-50 text-xs uppercase text-slate-500">
          <tr>{head.map(h => <th key={h} className="px-3 py-2">{h}</th>)}</tr>
        </thead>
        <tbody className="divide-y divide-slate-100 [&_td]:px-3 [&_td]:py-2">{children}</tbody>
      </table>
      {empty && <p className="p-4 text-center text-sm text-slate-500">Kayıt bulunamadı.</p>}
    </div>
  );
}

export function Pager({ page, onChange }: { page?: Page<unknown>; onChange: (p: number) => void }) {
  if (!page) return null;
  return (
    <div className="mt-3 flex items-center justify-end gap-3 text-sm">
      <span className="text-slate-500">Toplam {page.totalElements} kayıt · Sayfa {page.page + 1}/{Math.max(page.totalPages, 1)}</span>
      <button className="btn-light" disabled={page.page === 0} onClick={() => onChange(page.page - 1)}>Önceki</button>
      <button className="btn-light" disabled={page.page + 1 >= page.totalPages} onClick={() => onChange(page.page + 1)}>Sonraki</button>
    </div>
  );
}

export function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const key = (e: KeyboardEvent) => e.key === 'Escape' && onClose();
    addEventListener('keydown', key);
    return () => removeEventListener('keydown', key);
  }, [onClose]);
  return (
    <div className="fixed inset-0 z-10 flex items-start justify-center overflow-y-auto bg-slate-900/40 p-4">
      <div role="dialog" aria-modal="true" aria-label={title} className="mt-10 w-full max-w-xl rounded bg-white p-5 shadow-xl">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-lg font-semibold">{title}</h2>
          <button className="btn-light" onClick={onClose}>Kapat</button>
        </div>
        {children}
      </div>
    </div>
  );
}

export const Field = ({ label, children }: { label: string; children: ReactNode }) =>
  <label className="block"><span className="label">{label}</span>{children}</label>;
