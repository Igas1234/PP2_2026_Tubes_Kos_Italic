-- =====================================================================
--  data_uji.sql
--  Data uji (sintetis / fiktif) Manajemen Kos "Kosan Italic"
--
--  Import SETELAH schema.sql (tabel harus sudah ada dan masih kosong).
--  Hanya berisi INSERT. Urutan INSERT mengikuti urutan foreign key
--  (induk dulu, baru anak).
--
--  Semua data (nama, NIK, no HP, email) adalah DATA FIKTIF.
-- =====================================================================

USE `kos_db`;
SET NAMES utf8mb4;

-- =====================================================================
--  DATA UJI (sintetis / fiktif)
--  Kondisi data = per tanggal 5 Desember 2026.
-- =====================================================================

-- Akun dummy (HANYA UNTUK PENGUJIAN, ganti di produksi):
--   username: admin      password: admin123      role: admin
--   username: pengelola  password: pengelola123  role: pengelola
-- Hash = SHA-256 hex lowercase, sama dengan hasil MessageDigest SHA-256 di Java.
INSERT INTO `pengguna` (`id_pengguna`, `username`, `password_hash`, `nama_lengkap`, `role`, `aktif`) VALUES
(1, 'admin',     SHA2('admin123', 256),     'Administrator Kosan Italic', 'admin',     1),
(2, 'pengelola', SHA2('pengelola123', 256), 'Rina Pengelola',           'pengelola', 1);

INSERT INTO `tipe_kamar` (`id_tipe`, `nama_tipe`, `harga_bulanan`, `fasilitas`) VALUES
(1, 'Standar',  800000.00, 'Kasur single, lemari, meja belajar, kipas angin, kamar mandi luar'),
(2, 'Deluxe',  1200000.00, 'Kasur double, lemari, meja belajar, AC, kamar mandi dalam'),
(3, 'VIP',     1750000.00, 'Kasur queen, lemari besar, meja kerja, AC, TV, water heater, kamar mandi dalam, balkon');

-- 12 kamar, 3 lantai: lantai 1 Standar, lantai 2 Deluxe, lantai 3 VIP.
-- Status: 7 terisi (= 7 sewa aktif), 1 perbaikan (204, perbaikan berjalan), 4 kosong.
INSERT INTO `kamar` (`id_kamar`, `nomor_kamar`, `id_tipe`, `lantai`, `status`) VALUES
(1,  '101', 1, 1, 'terisi'),
(2,  '102', 1, 1, 'terisi'),
(3,  '103', 1, 1, 'kosong'),
(4,  '104', 1, 1, 'kosong'),
(5,  '201', 2, 2, 'terisi'),
(6,  '202', 2, 2, 'terisi'),
(7,  '203', 2, 2, 'terisi'),
(8,  '204', 2, 2, 'perbaikan'),
(9,  '301', 3, 3, 'terisi'),
(10, '302', 3, 3, 'terisi'),
(11, '303', 3, 3, 'kosong'),
(12, '304', 3, 3, 'kosong');

INSERT INTO `penghuni` (`id_penghuni`, `nik`, `nama`, `no_hp`, `email`, `alamat_asal`, `tanggal_daftar`) VALUES
(1, '3273010101000001', 'Andi Pratama',        '081200000001', 'andi.pratama@example.com',   'Jl. Merpati No. 1, Garut',         '2026-02-25'),
(2, '3273010101000002', 'Siti Rahmawati',      '081200000002', 'siti.rahmawati@example.com', 'Jl. Kenanga No. 7, Tasikmalaya',   '2026-04-28'),
(3, '3273010101000003', 'Budi Santoso',        '081200000003', 'budi.santoso@example.com',   'Jl. Diponegoro No. 12, Cirebon',   '2026-03-27'),
(4, '3273010101000004', 'Dewi Lestari',        '081200000004', NULL,                         'Jl. Melati No. 3, Sumedang',       '2026-06-28'),
(5, '3273010101000005', 'Rizky Maulana',       '081200000005', 'rizky.maulana@example.com',  'Jl. Anggrek No. 21, Bogor',        '2026-08-29'),
(6, '3273010101000006', 'Nur Aisyah',          '081200000006', 'nur.aisyah@example.com',     'Jl. Cempaka No. 5, Bekasi',        '2026-05-30'),
(7, '3273010101000007', 'Fajar Nugroho',       '081200000007', 'fajar.nugroho@example.com',  'Jl. Sudirman No. 45, Purwakarta',  '2026-09-28'),
(8, '3273010101000008', 'Putri Ayu Wulandari', '081200000008', 'putri.ayu@example.com',      'Jl. Flamboyan No. 9, Subang',      '2026-01-28');

-- 7 sewa aktif + 1 sewa selesai (id 8, kamar 204, check-out 30 Nov 2026).
-- harga_sewa = salinan tipe_kamar.harga_bulanan saat sewa dibuat.
INSERT INTO `sewa` (`id_sewa`, `id_penghuni`, `id_kamar`, `id_pengguna`, `tanggal_mulai`, `tanggal_selesai`, `harga_sewa`, `status`) VALUES
(1, 1, 1,  1, '2026-03-01', NULL,         800000.00, 'aktif'),
(2, 2, 2,  2, '2026-05-01', NULL,         800000.00, 'aktif'),
(3, 3, 5,  1, '2026-04-01', NULL,        1200000.00, 'aktif'),
(4, 4, 6,  2, '2026-07-01', NULL,        1200000.00, 'aktif'),
(5, 5, 7,  2, '2026-09-01', NULL,        1200000.00, 'aktif'),
(6, 6, 9,  1, '2026-06-01', NULL,        1750000.00, 'aktif'),
(7, 7, 10, 2, '2026-10-01', NULL,        1750000.00, 'aktif'),
(8, 8, 8,  1, '2026-02-01', '2026-11-30', 1200000.00, 'selesai');

-- Tagihan Okt, Nov, Des 2026. Sewa 8 hanya Okt & Nov (Des sudah selesai).
-- Jatuh tempo = tanggal 10. total = SUM(detail) (dicek di akhir file).
INSERT INTO `tagihan` (`id_tagihan`, `no_tagihan`, `id_sewa`, `periode`, `tanggal_terbit`, `jatuh_tempo`, `total`, `status`) VALUES
-- Oktober 2026 (semua lunas)
(1,  'TGH-202610-0001', 1, '2026-10-01', '2026-10-01', '2026-10-10',  885000.00, 'lunas'),
(2,  'TGH-202610-0002', 2, '2026-10-01', '2026-10-01', '2026-10-10',  870000.00, 'lunas'),
(3,  'TGH-202610-0003', 3, '2026-10-01', '2026-10-01', '2026-10-10', 1395000.00, 'lunas'),
(4,  'TGH-202610-0004', 4, '2026-10-01', '2026-10-01', '2026-10-10', 1345000.00, 'lunas'),
(5,  'TGH-202610-0005', 5, '2026-10-01', '2026-10-01', '2026-10-10', 1310000.00, 'lunas'),
(6,  'TGH-202610-0006', 6, '2026-10-01', '2026-10-01', '2026-10-10', 2000000.00, 'lunas'),
(7,  'TGH-202610-0007', 7, '2026-10-01', '2026-10-01', '2026-10-10', 1880000.00, 'lunas'),
(8,  'TGH-202610-0008', 8, '2026-10-01', '2026-10-01', '2026-10-10', 1290000.00, 'lunas'),
-- November 2026 (campuran: lunas, cicil, belum_lunas)
(9,  'TGH-202611-0001', 1, '2026-11-01', '2026-11-01', '2026-11-10',  890000.00, 'lunas'),
(10, 'TGH-202611-0002', 2, '2026-11-01', '2026-11-01', '2026-11-10',  925000.00, 'cicil'),
(11, 'TGH-202611-0003', 3, '2026-11-01', '2026-11-01', '2026-11-10', 1395000.00, 'lunas'),
(12, 'TGH-202611-0004', 4, '2026-11-01', '2026-11-01', '2026-11-10', 1350000.00, 'belum_lunas'),
(13, 'TGH-202611-0005', 5, '2026-11-01', '2026-11-01', '2026-11-10', 1305000.00, 'lunas'),
(14, 'TGH-202611-0006', 6, '2026-11-01', '2026-11-01', '2026-11-10', 2010000.00, 'lunas'),
(15, 'TGH-202611-0007', 7, '2026-11-01', '2026-11-01', '2026-11-10', 1940000.00, 'cicil'),
(16, 'TGH-202611-0008', 8, '2026-11-01', '2026-11-01', '2026-11-10', 1335000.00, 'lunas'),
-- Desember 2026 (belum jatuh tempo; campuran)
(17, 'TGH-202612-0001', 1, '2026-12-01', '2026-12-01', '2026-12-10',  888000.00, 'lunas'),
(18, 'TGH-202612-0002', 2, '2026-12-01', '2026-12-01', '2026-12-10',  872000.00, 'belum_lunas'),
(19, 'TGH-202612-0003', 3, '2026-12-01', '2026-12-01', '2026-12-10', 1393000.00, 'cicil'),
(20, 'TGH-202612-0004', 4, '2026-12-01', '2026-12-01', '2026-12-10', 1298000.00, 'belum_lunas'),
(21, 'TGH-202612-0005', 5, '2026-12-01', '2026-12-01', '2026-12-10', 1308000.00, 'belum_lunas'),
(22, 'TGH-202612-0006', 6, '2026-12-01', '2026-12-01', '2026-12-10', 2005000.00, 'lunas'),
(23, 'TGH-202612-0007', 7, '2026-12-01', '2026-12-01', '2026-12-10', 1885000.00, 'belum_lunas');

INSERT INTO `detail_tagihan` (`id_tagihan`, `jenis`, `keterangan`, `jumlah`) VALUES
-- Oktober
(1,  'sewa',    'Sewa kamar 101 Oktober 2026',          800000.00),
(1,  'listrik', 'Token listrik Oktober 2026',             85000.00),
(2,  'sewa',    'Sewa kamar 102 Oktober 2026',          800000.00),
(2,  'listrik', 'Token listrik Oktober 2026',             70000.00),
(3,  'sewa',    'Sewa kamar 201 Oktober 2026',         1200000.00),
(3,  'listrik', 'Token listrik Oktober 2026',            120000.00),
(3,  'laundry', 'Laundry kiloan Oktober 2026',            75000.00),
(4,  'sewa',    'Sewa kamar 202 Oktober 2026',         1200000.00),
(4,  'listrik', 'Token listrik Oktober 2026',             95000.00),
(4,  'denda',   'Denda keterlambatan (lewat 10 Okt)',     50000.00),
(5,  'sewa',    'Sewa kamar 203 Oktober 2026',         1200000.00),
(5,  'listrik', 'Token listrik Oktober 2026',            110000.00),
(6,  'sewa',    'Sewa kamar 301 Oktober 2026',         1750000.00),
(6,  'listrik', 'Token listrik Oktober 2026',            150000.00),
(6,  'laundry', 'Laundry kiloan Oktober 2026',           100000.00),
(7,  'sewa',    'Sewa kamar 302 Oktober 2026',         1750000.00),
(7,  'listrik', 'Token listrik Oktober 2026',            130000.00),
(8,  'sewa',    'Sewa kamar 204 Oktober 2026',         1200000.00),
(8,  'listrik', 'Token listrik Oktober 2026',             90000.00),
-- November
(9,  'sewa',    'Sewa kamar 101 November 2026',         800000.00),
(9,  'listrik', 'Token listrik November 2026',            90000.00),
(10, 'sewa',    'Sewa kamar 102 November 2026',         800000.00),
(10, 'listrik', 'Token listrik November 2026',            75000.00),
(10, 'denda',   'Denda keterlambatan (lewat 10 Nov)',     50000.00),
(11, 'sewa',    'Sewa kamar 201 November 2026',        1200000.00),
(11, 'listrik', 'Token listrik November 2026',           115000.00),
(11, 'laundry', 'Laundry kiloan November 2026',           80000.00),
(12, 'sewa',    'Sewa kamar 202 November 2026',        1200000.00),
(12, 'listrik', 'Token listrik November 2026',           100000.00),
(12, 'denda',   'Denda keterlambatan (lewat 10 Nov)',     50000.00),
(13, 'sewa',    'Sewa kamar 203 November 2026',        1200000.00),
(13, 'listrik', 'Token listrik November 2026',           105000.00),
(14, 'sewa',    'Sewa kamar 301 November 2026',        1750000.00),
(14, 'listrik', 'Token listrik November 2026',           160000.00),
(14, 'laundry', 'Laundry kiloan November 2026',          100000.00),
(15, 'sewa',    'Sewa kamar 302 November 2026',        1750000.00),
(15, 'listrik', 'Token listrik November 2026',           140000.00),
(15, 'denda',   'Denda keterlambatan sisa tagihan',       50000.00),
(16, 'sewa',    'Sewa kamar 204 November 2026',        1200000.00),
(16, 'listrik', 'Token listrik November 2026',            85000.00),
(16, 'denda',   'Denda keterlambatan (lewat 10 Nov)',     50000.00),
-- Desember
(17, 'sewa',    'Sewa kamar 101 Desember 2026',         800000.00),
(17, 'listrik', 'Token listrik Desember 2026',            88000.00),
(18, 'sewa',    'Sewa kamar 102 Desember 2026',         800000.00),
(18, 'listrik', 'Token listrik Desember 2026',            72000.00),
(19, 'sewa',    'Sewa kamar 201 Desember 2026',        1200000.00),
(19, 'listrik', 'Token listrik Desember 2026',           118000.00),
(19, 'laundry', 'Laundry kiloan Desember 2026',           75000.00),
(20, 'sewa',    'Sewa kamar 202 Desember 2026',        1200000.00),
(20, 'listrik', 'Token listrik Desember 2026',            98000.00),
(21, 'sewa',    'Sewa kamar 203 Desember 2026',        1200000.00),
(21, 'listrik', 'Token listrik Desember 2026',           108000.00),
(22, 'sewa',    'Sewa kamar 301 Desember 2026',        1750000.00),
(22, 'listrik', 'Token listrik Desember 2026',           155000.00),
(22, 'laundry', 'Laundry kiloan Desember 2026',          100000.00),
(23, 'sewa',    'Sewa kamar 302 Desember 2026',        1750000.00),
(23, 'listrik', 'Token listrik Desember 2026',           135000.00);

-- Pembayaran: lunas sekali bayar, cicilan sampai lunas (tagihan 13),
-- cicilan yang belum lunas (10, 15, 19), dan tagihan tanpa pembayaran
-- sama sekali (12, 18, 20, 21, 23) -> isi laporan tunggakan.
INSERT INTO `pembayaran` (`id_pembayaran`, `no_pembayaran`, `id_tagihan`, `id_pengguna`, `tanggal_bayar`, `jumlah_bayar`, `metode`, `keterangan`) VALUES
(1,  'BYR-20261002-0001', 6,  2, '2026-10-02', 2000000.00, 'transfer', 'Lunas'),
(2,  'BYR-20261003-0001', 3,  2, '2026-10-03', 1395000.00, 'transfer', 'Lunas'),
(3,  'BYR-20261004-0001', 7,  2, '2026-10-04', 1880000.00, 'transfer', 'Lunas'),
(4,  'BYR-20261005-0001', 1,  1, '2026-10-05',  885000.00, 'tunai',    'Lunas'),
(5,  'BYR-20261007-0001', 8,  2, '2026-10-07', 1290000.00, 'tunai',    'Lunas'),
(6,  'BYR-20261008-0001', 2,  2, '2026-10-08',  870000.00, 'transfer', 'Lunas'),
(7,  'BYR-20261009-0001', 5,  1, '2026-10-09', 1310000.00, 'tunai',    'Lunas'),
(8,  'BYR-20261015-0001', 4,  2, '2026-10-15', 1345000.00, 'transfer', 'Lunas termasuk denda keterlambatan'),
(9,  'BYR-20261103-0001', 14, 2, '2026-11-03', 2010000.00, 'transfer', 'Lunas'),
(10, 'BYR-20261105-0001', 11, 2, '2026-11-05', 1395000.00, 'transfer', 'Lunas'),
(11, 'BYR-20261106-0001', 9,  1, '2026-11-06',  890000.00, 'tunai',    'Lunas'),
(12, 'BYR-20261108-0001', 13, 2, '2026-11-08',  700000.00, 'tunai',    'Cicilan ke-1'),
(13, 'BYR-20261109-0001', 15, 2, '2026-11-09', 1000000.00, 'transfer', 'Cicilan ke-1'),
(14, 'BYR-20261110-0001', 13, 2, '2026-11-10',  605000.00, 'transfer', 'Pelunasan (cicilan ke-2)'),
(15, 'BYR-20261120-0001', 10, 1, '2026-11-20',  500000.00, 'tunai',    'Cicilan ke-1'),
(16, 'BYR-20261128-0001', 16, 1, '2026-11-28', 1335000.00, 'transfer', 'Lunas sebelum check-out, termasuk denda'),
(17, 'BYR-20261202-0001', 22, 2, '2026-12-02', 2005000.00, 'transfer', 'Lunas'),
(18, 'BYR-20261203-0001', 17, 1, '2026-12-03',  888000.00, 'tunai',    'Lunas'),
(19, 'BYR-20261204-0001', 19, 2, '2026-12-04',  600000.00, 'transfer', 'Cicilan ke-1');

-- Keluhan: 2 selesai, 1 diproses, 1 baru.
-- Keluhan 3 dilaporkan penghuni sewa 8 (kamar 204) sebelum check-out;
-- perbaikannya dimulai 1 Des 2026 setelah kamar kosong -> kamar 204 'perbaikan'.
INSERT INTO `keluhan` (`id_keluhan`, `id_sewa`, `tanggal_lapor`, `deskripsi`, `prioritas`, `status`) VALUES
(1, 3, '2026-10-12', 'Keran wastafel kamar mandi bocor terus-menerus.',             'sedang', 'selesai'),
(2, 6, '2026-11-02', 'AC tidak dingin, hanya mengeluarkan angin.',                   'tinggi', 'selesai'),
(3, 8, '2026-11-25', 'Plafon bocor saat hujan dan dinding dekat jendela lembap.',    'tinggi', 'diproses'),
(4, 2, '2026-12-04', 'Lampu kamar berkedip-kedip saat malam hari.',                  'rendah', 'baru');

-- Perbaikan: 2 selesai, 1 masih berjalan (tanggal_selesai NULL).
INSERT INTO `perbaikan` (`id_perbaikan`, `id_keluhan`, `id_pengguna`, `tanggal_mulai`, `tanggal_selesai`, `tindakan`, `biaya`) VALUES
(1, 1, 2, '2026-10-13', '2026-10-13', 'Mengganti keran wastafel dan seal pipa.',                       75000.00),
(2, 2, 2, '2026-11-03', '2026-11-04', 'Isi ulang freon dan cuci unit indoor/outdoor AC.',             250000.00),
(3, 3, 1, '2026-12-01', NULL,         'Bongkar plafon gypsum, tambal atap, cat ulang anti lembap.',        0.00);
