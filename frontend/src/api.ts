export type Role = 'ADMIN' | 'TEKNISYEN' | 'PERSONEL';
export interface User { id: number; username: string; fullName: string; role: Role; unitId: number; unitName: string }
export interface Unit { id: number; code: string; name: string }
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface Asset {
  id: number; tag: string; name: string; category: string; serialNo: string | null; unitId: number; unitName: string;
  status: 'DEPODA' | 'ONAY_BEKLIYOR' | 'ZIMMETLI' | 'HURDA'; acquiredOn: string | null; warrantyUntil: string | null;
}
export interface Assignment {
  id: number; receiptNo: string; assetId: number; assetTag: string; assetName: string; serialNo: string | null;
  userName: string; unitName: string; assignedBy: string;
  status: 'BEKLIYOR' | 'ONAYLANDI' | 'REDDEDILDI' | 'IADE_EDILDI';
  assignedAt: string; respondedAt: string | null; returnedAt: string | null; note: string | null;
}
export interface AssetDetail { asset: Asset; faultCount: number; history: Assignment[] }
export interface ServiceRequest {
  id: number; type: 'ARIZA' | 'YENI_DONANIM' | 'DIGER'; priority: 'DUSUK' | 'NORMAL' | 'YUKSEK';
  status: 'ACIK' | 'ISLEMDE' | 'COZULDU' | 'IPTAL'; title: string; description: string;
  requesterId: number; requesterName: string; assetId: number | null; assetTag: string | null;
  technicianName: string | null; resolution: string | null; createdAt: string; resolvedAt: string | null;
}
export interface Count { id: number; name: string; unitName: string; closed: boolean; startedAt: string; closedAt: string | null }
export interface CountDetail {
  count: Count; expected: number; found: number; missing: number; surplus: number;
  items: { tag: string; name: string; expected: boolean; foundAt: string | null }[];
}
export interface AuditEntry {
  id: number; username: string; ipAddress: string | null; action: string; entityType: string; entityId: number;
  oldValues: string | null; newValues: string | null; occurredAt: string;
}

// Token sekme kapanınca silinir.
export const token = {
  get: () => sessionStorage.getItem('token'),
  set: (t: string) => sessionStorage.setItem('token', t),
  clear: () => sessionStorage.removeItem('token'),
};

export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const headers: Record<string, string> = {};
  const t = token.get();
  if (t) headers.Authorization = `Bearer ${t}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`/api${path}`, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  if (res.status === 401 && t) {
    token.clear();
    location.assign('/');
  }
  const text = await res.text();
  const data = text ? JSON.parse(text) : undefined;
  if (!res.ok) throw new Error(data?.detail ?? `İstek başarısız (${res.status})`);
  return data as T;
}

export const labels: Record<string, string> = {
  ADMIN: 'Bilgi İşlem Yöneticisi', TEKNISYEN: 'Destek Personeli', PERSONEL: 'Kurum Personeli',
  DEPODA: 'Depoda', ONAY_BEKLIYOR: 'Onay bekliyor', ZIMMETLI: 'Zimmetli', HURDA: 'Hurda',
  BEKLIYOR: 'Onay bekliyor', ONAYLANDI: 'Teslim alındı', REDDEDILDI: 'Reddedildi', IADE_EDILDI: 'İade edildi',
  ARIZA: 'Arıza', YENI_DONANIM: 'Yeni donanım', DIGER: 'Diğer',
  DUSUK: 'Düşük', NORMAL: 'Normal', YUKSEK: 'Yüksek',
  ACIK: 'Açık', ISLEMDE: 'İşlemde', COZULDU: 'Çözüldü', IPTAL: 'İptal',
  CREATE: 'Ekleme', UPDATE: 'Güncelleme', DELETE: 'Silme',
  Asset: 'Demirbaş', Assignment: 'Zimmet', ServiceRequest: 'Talep', AppUser: 'Kullanıcı', StockCount: 'Sayım',
};
export const date = (v: string | null) => (v ? new Date(v).toLocaleDateString('tr-TR') : '—');
export const dateTime = (v: string | null) => (v ? new Date(v).toLocaleString('tr-TR') : '—');
