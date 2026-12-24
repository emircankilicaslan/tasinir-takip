-- DEMO verisi. Tüm demo kullanıcıların parolası: Demo1234!  (gerçek ortamda kullanmayın)
INSERT INTO units (id, code, name) VALUES
 (1,'BIDB','Bilgi İşlem Daire Başkanlığı'),
 (2,'PDB','Personel Daire Başkanlığı'),
 (3,'SGDB','Strateji Geliştirme Daire Başkanlığı')
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, username, password_hash, full_name, role, unit_id)
SELECT v.id, v.username, crypt('Demo1234!', gen_salt('bf', 10)), v.full_name, v.role, v.unit_id
FROM (VALUES
 (1,'admin','Demo Yönetici','ADMIN',1),
 (2,'teknisyen','Demo Teknisyen','TEKNISYEN',1),
 (3,'personel','Demo Personel','PERSONEL',2),
 (4,'personel2','Demo Uzman','PERSONEL',3)
) AS v(id, username, full_name, role, unit_id)
ON CONFLICT (id) DO NOTHING;

INSERT INTO assets (id, tag, name, category, serial_no, unit_id, status, acquired_on, warranty_until) VALUES
 (1,'BIL-0001','Dizüstü Bilgisayar 14"','Bilgisayar','SN-DEMO-001',2,'ZIMMETLI','2025-03-10','2028-03-10'),
 (2,'BIL-0002','Masaüstü Bilgisayar','Bilgisayar','SN-DEMO-002',2,'DEPODA','2024-01-15','2027-01-15'),
 (3,'MON-0001','24" Monitör','Monitör','SN-DEMO-003',2,'DEPODA','2025-06-01','2028-06-01'),
 (4,'YAZ-0001','Lazer Yazıcı','Yazıcı','SN-DEMO-004',3,'DEPODA','2023-09-20','2025-09-20'),
 (5,'AG-0001','48 Port Ağ Anahtarı','Ağ Cihazı','SN-DEMO-005',1,'DEPODA','2025-11-05','2030-11-05')
ON CONFLICT (id) DO NOTHING;

INSERT INTO assignments (id, asset_id, user_id, assigned_by, status, assigned_at, responded_at)
VALUES (1,1,3,2,'ONAYLANDI','2026-02-02 09:00+03','2026-02-02 09:30+03')
ON CONFLICT (id) DO NOTHING;

INSERT INTO requests (id, type, priority, status, title, description, requester_id, asset_id, created_at)
VALUES (1,'ARIZA','NORMAL','ACIK','Dizüstü şarj olmuyor','Adaptör takılıyken pil dolmuyor.',3,1,'2026-12-01 10:00+03')
ON CONFLICT (id) DO NOTHING;

-- Elle verilen kimliklerden sonra sayaçları ileri al
SELECT setval(pg_get_serial_sequence('units','id'),       (SELECT max(id) FROM units));
SELECT setval(pg_get_serial_sequence('users','id'),       (SELECT max(id) FROM users));
SELECT setval(pg_get_serial_sequence('assets','id'),      (SELECT max(id) FROM assets));
SELECT setval(pg_get_serial_sequence('assignments','id'), (SELECT max(id) FROM assignments));
SELECT setval(pg_get_serial_sequence('requests','id'),    (SELECT max(id) FROM requests));
