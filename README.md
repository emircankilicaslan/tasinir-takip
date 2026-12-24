# Taşınır Takip

Bilgi İşlem Daire Başkanlıkları için **demirbaş zimmet, yıl sonu sayımı ve destek talebi** sistemi.

**Java 21 · Spring Boot 3 · PostgreSQL · React · TypeScript · Tailwind CSS · Docker Compose**

> **English summary:** IT asset management for public institutions: two-step custody (assign → employee accepts), printable custody receipts, year-end stock counts, help-desk requests, role-based access with JWT, soft delete and a database-enforced append-only audit trail.

> Bu bir demo projesidir. Ekrandaki tutanak, resmî Taşınır İşlem Fişi yerine geçmez.

## Kurulum

```bash
docker compose up --build
```

- Arayüz: <http://localhost:8088>
- Swagger: <http://localhost:8088/swagger-ui.html>

| Demo kullanıcı | Rol | Birim |
|---|---|---|
| `admin` | ADMIN | Bilgi İşlem |
| `teknisyen` | TEKNISYEN | Bilgi İşlem |
| `personel` | PERSONEL | Personel Daire Başkanlığı |
| `personel2` | PERSONEL | Strateji Geliştirme |

Demo parolası hepsinde `Demo1234!`. Bu kullanıcılar `data.sql` ile gelir; gerçek ortamda kaldırın.

## Neler yapar?

| Konu | Davranış |
|---|---|
| **Onaylı zimmet** | Teknisyen zimmetler → personel teslim alır ya da reddeder → iade. Yazdırılabilir tutanak. |
| **Yıl sonu sayımı** | Birim için sayım açılır, demirbaş listesi dondurulur, kodlar okutulur; eksik ve fazla raporlanır. |
| **Destek talebi** | Açık → İşlemde → Çözüldü / İptal. Aynı cihazda 3+ arıza varsa yenileme uyarısı. |
| **Yetki (RBAC)** | `ADMIN`, `TEKNISYEN`, `PERSONEL`. Karar sunucuda verilir; personel yalnızca kendi kayıtlarını görür. |
| **Denetim izi** | Kim, ne zaman, hangi IP'den, hangi kayıtta, eski ve yeni değer. |
| **Soft delete** | `is_deleted` + `deleted_at`; uygulamada fiziksel silme yoktur. |
| **Raporlar** | Birim bazında zimmet dağılımı ve açık/çözülen talep (SQL `JOIN` + `GROUP BY`). |
| **Listeler** | `Pageable` ile sunucu taraflı sayfalama, arama, süzme; sayfa boyutu en çok 100. |

## Mimari

```
tarayıcı ──> nginx (React) ──/api──> Spring Boot ──> PostgreSQL
```

```
backend/src/main/java/tr/gov/kurum/tasinir
├── web             REST denetleyicileri, hata yönetimi (RFC 7807)
├── application     kullanım senaryoları, DTO'lar, işlem (transaction) sınırı
├── domain          varlıklar ve iş kuralları (durum geçişleri burada)
└── infrastructure  repository, SQL sorguları, güvenlik, denetim dinleyicisi
```

### Kararlar ve gerekçeleri

- **İş kuralları varlıkların içinde.** `Assignment.accept()` gibi metotlar geçersiz geçişi engeller; servisler yalnızca akışı kurar.
- **Katmanlar pragmatik.** Varlıklar JPA anotasyonu taşır ve servisler Spring Data arayüzlerini doğrudan kullanır. Tam port/adaptör ayrımı bu ölçekte kod miktarını artırırdı.
- **Denetim izi Hibernate olay dinleyicisinde.** Servis yazan kişinin kayıt eklemeyi unutması mümkün değil. Kayıt aynı veritabanı işleminde yazılır; parola özeti kayda girmez. Sınır: toplu JPQL ve elle SQL güncellemeleri dinleyiciyi tetiklemez, projede kullanılmamıştır.
- **Denetim izi değiştirilemez.** `audit_logs` üzerinde `UPDATE`/`DELETE` veritabanı tetikleyicisiyle reddedilir. Tablo sahibi tetikleyiciyi kaldırabilir; gerçek ortamda uygulama ayrı, yetkisi kısıtlı bir rolle bağlanmalıdır.
- **Yarış durumları veritabanında da engellenir.** Bir demirbaşın tek etkin zimmeti ve bir birimin tek açık sayımı kısmi benzersiz indeksle korunur; ayrıca iyimser kilit (`@Version`).
- **JWT + her istekte kullanıcı kontrolü.** Pasife alınan kullanıcının elindeki token hemen geçersiz olur.
- **Kaba kuvvet koruması.** 15 dakikada 5 hatalı giriş → 429. Bellekte tutulur, tek sunucu içindir.
- **IP adresi.** nginx `X-Forwarded-For` başlığını ezer, API dışarı açılmaz. Docker Desktop'ta görünen adres Docker ağ geçididir.
- **Şema.** `schema.sql` tekrar çalıştırılabilir ve Hibernate yalnızca doğrular. Şema değişecekse Flyway'e geçilmelidir.

## Veritabanı tasarımı

```mermaid
erDiagram
  units ||--o{ users : calisan
  units ||--o{ assets : sahip
  assets ||--o{ assignments : zimmet
  users ||--o{ assignments : teslim_alan
  users ||--o{ requests : acan
  assets |o--o{ requests : ilgili
  units ||--o{ stock_counts : sayim
  stock_counts ||--o{ stock_count_items : kalem
  assets ||--o{ stock_count_items : sayilan
  users |o--o{ audit_logs : yapan
```

| Tablo | Öne çıkan kısıt / indeks |
|---|---|
| `assets` | `tag` benzersiz; `(unit_id, status)` kısmi indeks |
| `assignments` | `asset_id` için etkin durumda benzersiz (kısmi indeks) |
| `requests` | `(status, created_at)` kısmi indeks; `requester_id`, `asset_id` |
| `stock_count_items` | `(count_id, asset_id)` benzersiz |
| `audit_logs` | yalnızca ekleme (tetikleyici); `(entity_type, entity_id)`, `occurred_at` |

## Testler

Gerçek PostgreSQL üzerinde 8 uçtan uca test: 401/403, başkasının zimmetine erişim, soft delete, denetim izinin değiştirilemezliği, parola özetinin sızmaması, talep akışı, sayım farkları, sayfalama sınırı ve giriş kilidi.

```bash
cd backend
mvn verify   # Java 21 ve boş bir PostgreSQL gerekir (DB_URL, DB_USER, DB_PASSWORD)
```

## Bilinen sınırlar

LDAP/e-Devlet girişi, parola değiştirme, e-imza, dosya eki ve karekod etiketi basımı yoktur. HTTPS, önüne konacak ters vekil sunucuda sonlandırılmalıdır.

## Lisans

MIT
