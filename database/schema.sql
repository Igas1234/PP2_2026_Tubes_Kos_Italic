-- =====================================================================
--  schema.sql
--  Struktur database Manajemen Kos "Griya Asri"
--  Proyek Akhir Praktikum Pemrograman II (Java Swing + MySQL / Laragon)
--
--  Target  : MySQL 8.0.16+ (CHECK constraint aktif), engine InnoDB
--  Isi     : CREATE DATABASE, DROP/CREATE TABLE, index, CHECK, FOREIGN KEY.
--  Urutan import:
--    1. schema.sql     (file ini)  -> membuat/mengosongkan struktur
--    2. data_uji.sql               -> mengisi data uji
--  Hasil 1+2 sama persis dengan kos_db.sql (versi gabungan lama).
--
--  PERHATIAN: file ini men-DROP semua tabel kos_db (data hilang).
--
--  CATATAN: Tidak ada trigger / stored procedure. Semua aturan bisnis
--  (ubah status kamar, hitung total tagihan, status lunas/cicil, dll.)
--  dikerjakan di Java. Skema ini hanya menyediakan struktur + constraint.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `kos_db` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `kos_db`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `perbaikan`;
DROP TABLE IF EXISTS `keluhan`;
DROP TABLE IF EXISTS `pembayaran`;
DROP TABLE IF EXISTS `detail_tagihan`;
DROP TABLE IF EXISTS `tagihan`;
DROP TABLE IF EXISTS `sewa`;
DROP TABLE IF EXISTS `penghuni`;
DROP TABLE IF EXISTS `kamar`;
DROP TABLE IF EXISTS `tipe_kamar`;
DROP TABLE IF EXISTS `pengguna`;

-- ---------------------------------------------------------------------
-- pengguna : akun yang bisa login ke aplikasi (admin / pengelola).
-- Dipakai oleh: Login, serta dicatat sebagai petugas yang membuat sewa,
-- menerima pembayaran, dan menangani perbaikan (jejak audit).
-- ---------------------------------------------------------------------
CREATE TABLE `pengguna` (
  `id_pengguna`   INT          NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(50)  NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `nama_lengkap`  VARCHAR(100) NOT NULL,
  `role`          ENUM('admin','pengelola') NOT NULL,
  `aktif`         TINYINT(1)   NOT NULL DEFAULT 1,
  `created_at`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_pengguna`),
  UNIQUE KEY `uq_pengguna_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- tipe_kamar : master tipe kamar beserta harga bulanan & fasilitas.
-- Dipakai oleh: CRUD master kamar, proses Sewa (harga disalin ke
-- sewa.harga_sewa), dan Laporan pendapatan per tipe kamar.
-- ---------------------------------------------------------------------
CREATE TABLE `tipe_kamar` (
  `id_tipe`       INT           NOT NULL AUTO_INCREMENT,
  `nama_tipe`     VARCHAR(50)   NOT NULL,
  `harga_bulanan` DECIMAL(12,2) NOT NULL,
  `fasilitas`     TEXT,
  PRIMARY KEY (`id_tipe`),
  UNIQUE KEY `uq_tipe_kamar_nama` (`nama_tipe`),
  CONSTRAINT `chk_tipe_kamar_harga` CHECK (`harga_bulanan` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- kamar : data fisik tiap kamar dan statusnya saat ini.
-- Dipakai oleh: proses Sewa (hanya kamar 'kosong' boleh disewa, lalu
-- jadi 'terisi'; kembali 'kosong' saat sewa selesai) dan proses
-- Keluhan/Perbaikan (status 'perbaikan' selama perbaikan berjalan).
-- ---------------------------------------------------------------------
CREATE TABLE `kamar` (
  `id_kamar`    INT         NOT NULL AUTO_INCREMENT,
  `nomor_kamar` VARCHAR(10) NOT NULL,
  `id_tipe`     INT         NOT NULL,
  `lantai`      INT         NOT NULL,
  `status`      ENUM('kosong','terisi','perbaikan') NOT NULL DEFAULT 'kosong',
  PRIMARY KEY (`id_kamar`),
  UNIQUE KEY `uq_kamar_nomor` (`nomor_kamar`),
  KEY `idx_kamar_status` (`status`),
  KEY `idx_kamar_tipe` (`id_tipe`),
  CONSTRAINT `chk_kamar_lantai` CHECK (`lantai` >= 1),
  CONSTRAINT `fk_kamar_tipe` FOREIGN KEY (`id_tipe`)
    REFERENCES `tipe_kamar` (`id_tipe`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- penghuni : master data orang yang (pernah) tinggal di kos.
-- Dipakai oleh: CRUD penghuni, proses Sewa, dan pencarian nama
-- di laporan tunggakan.
-- ---------------------------------------------------------------------
CREATE TABLE `penghuni` (
  `id_penghuni`    INT          NOT NULL AUTO_INCREMENT,
  `nik`            CHAR(16)     NOT NULL,
  `nama`           VARCHAR(100) NOT NULL,
  `no_hp`          VARCHAR(15)  NOT NULL,
  `email`          VARCHAR(100) NULL,
  `alamat_asal`    VARCHAR(255),
  `tanggal_daftar` DATE         NOT NULL,
  PRIMARY KEY (`id_penghuni`),
  UNIQUE KEY `uq_penghuni_nik` (`nik`),
  UNIQUE KEY `uq_penghuni_email` (`email`),
  KEY `idx_penghuni_nama` (`nama`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- sewa : kontrak sewa (penghuni menempati kamar tertentu).
-- Proses bisnis 1 (Sewa / Check-in & Check-out). harga_sewa adalah
-- SALINAN harga tipe kamar saat sewa dibuat, supaya perubahan harga
-- di tipe_kamar tidak mengubah kontrak lama.
-- ---------------------------------------------------------------------
CREATE TABLE `sewa` (
  `id_sewa`         INT           NOT NULL AUTO_INCREMENT,
  `id_penghuni`     INT           NOT NULL,
  `id_kamar`        INT           NOT NULL,
  `id_pengguna`     INT           NOT NULL,
  `tanggal_mulai`   DATE          NOT NULL,
  `tanggal_selesai` DATE          NULL,
  `harga_sewa`      DECIMAL(12,2) NOT NULL,
  `status`          ENUM('aktif','selesai') NOT NULL DEFAULT 'aktif',
  PRIMARY KEY (`id_sewa`),
  KEY `idx_sewa_penghuni` (`id_penghuni`),
  KEY `idx_sewa_kamar` (`id_kamar`),
  KEY `idx_sewa_pengguna` (`id_pengguna`),
  KEY `idx_sewa_status` (`status`),
  CONSTRAINT `chk_sewa_harga` CHECK (`harga_sewa` >= 0),
  CONSTRAINT `chk_sewa_tanggal` CHECK (`tanggal_selesai` IS NULL OR `tanggal_selesai` >= `tanggal_mulai`),
  CONSTRAINT `fk_sewa_penghuni` FOREIGN KEY (`id_penghuni`)
    REFERENCES `penghuni` (`id_penghuni`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sewa_kamar` FOREIGN KEY (`id_kamar`)
    REFERENCES `kamar` (`id_kamar`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_sewa_pengguna` FOREIGN KEY (`id_pengguna`)
    REFERENCES `pengguna` (`id_pengguna`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- tagihan : HEADER transaksi tagihan bulanan per sewa.
-- Proses bisnis 2 (Penerbitan Tagihan). Hanya untuk sewa 'aktif';
-- satu sewa maksimal satu tagihan per periode (UNIQUE id_sewa+periode).
-- total = SUM(detail_tagihan.jumlah); status diperbarui oleh proses
-- Pembayaran (belum_lunas -> cicil -> lunas).
-- ---------------------------------------------------------------------
CREATE TABLE `tagihan` (
  `id_tagihan`     INT           NOT NULL AUTO_INCREMENT,
  `no_tagihan`     VARCHAR(20)   NOT NULL COMMENT 'Format TGH-YYYYMM-0001',
  `id_sewa`        INT           NOT NULL,
  `periode`        DATE          NOT NULL COMMENT 'Selalu tanggal 1 pada bulan tagihan',
  `tanggal_terbit` DATE          NOT NULL,
  `jatuh_tempo`    DATE          NOT NULL,
  `total`          DECIMAL(12,2) NOT NULL DEFAULT 0,
  `status`         ENUM('belum_lunas','cicil','lunas') NOT NULL DEFAULT 'belum_lunas',
  PRIMARY KEY (`id_tagihan`),
  UNIQUE KEY `uq_tagihan_no` (`no_tagihan`),
  UNIQUE KEY `uq_tagihan_sewa_periode` (`id_sewa`, `periode`),
  KEY `idx_tagihan_periode` (`periode`),
  KEY `idx_tagihan_status` (`status`),
  CONSTRAINT `chk_tagihan_total` CHECK (`total` >= 0),
  CONSTRAINT `chk_tagihan_periode_tgl1` CHECK (DAYOFMONTH(`periode`) = 1),
  CONSTRAINT `chk_tagihan_jatuh_tempo` CHECK (`jatuh_tempo` >= `tanggal_terbit`),
  CONSTRAINT `fk_tagihan_sewa` FOREIGN KEY (`id_sewa`)
    REFERENCES `sewa` (`id_sewa`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- detail_tagihan : DETAIL transaksi (rincian item per tagihan).
-- Proses bisnis 2 (Penerbitan Tagihan): baris 'sewa', 'listrik',
-- 'air', 'laundry', 'lainnya'. Denda keterlambatan ditambahkan sebagai
-- baris berjenis 'denda', lalu tagihan.total dihitung ulang di Java.
-- ---------------------------------------------------------------------
CREATE TABLE `detail_tagihan` (
  `id_detail`  INT           NOT NULL AUTO_INCREMENT,
  `id_tagihan` INT           NOT NULL,
  `jenis`      ENUM('sewa','listrik','air','laundry','denda','lainnya') NOT NULL,
  `keterangan` VARCHAR(100),
  `jumlah`     DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (`id_detail`),
  KEY `idx_detail_tagihan` (`id_tagihan`),
  CONSTRAINT `chk_detail_jumlah` CHECK (`jumlah` >= 0),
  CONSTRAINT `fk_detail_tagihan` FOREIGN KEY (`id_tagihan`)
    REFERENCES `tagihan` (`id_tagihan`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- pembayaran : setiap transaksi uang masuk untuk sebuah tagihan.
-- Proses bisnis 3 (Pembayaran). Boleh dicicil (banyak baris per
-- tagihan). Setelah insert, Java menghitung SUM(jumlah_bayar) dan
-- mengubah tagihan.status menjadi 'cicil' atau 'lunas'.
-- ---------------------------------------------------------------------
CREATE TABLE `pembayaran` (
  `id_pembayaran` INT           NOT NULL AUTO_INCREMENT,
  `no_pembayaran` VARCHAR(20)   NOT NULL COMMENT 'Format BYR-YYYYMMDD-0001',
  `id_tagihan`    INT           NOT NULL,
  `id_pengguna`   INT           NOT NULL,
  `tanggal_bayar` DATE          NOT NULL,
  `jumlah_bayar`  DECIMAL(12,2) NOT NULL,
  `metode`        ENUM('tunai','transfer') NOT NULL,
  `keterangan`    VARCHAR(255),
  PRIMARY KEY (`id_pembayaran`),
  UNIQUE KEY `uq_pembayaran_no` (`no_pembayaran`),
  KEY `idx_pembayaran_tagihan` (`id_tagihan`),
  KEY `idx_pembayaran_pengguna` (`id_pengguna`),
  KEY `idx_pembayaran_tanggal` (`tanggal_bayar`),
  CONSTRAINT `chk_pembayaran_jumlah` CHECK (`jumlah_bayar` > 0),
  CONSTRAINT `fk_pembayaran_tagihan` FOREIGN KEY (`id_tagihan`)
    REFERENCES `tagihan` (`id_tagihan`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_pembayaran_pengguna` FOREIGN KEY (`id_pengguna`)
    REFERENCES `pengguna` (`id_pengguna`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- keluhan : laporan kerusakan/masalah dari penghuni, terikat ke sewa
-- (sehingga diketahui siapa pelapor DAN kamar mana).
-- Proses bisnis 4 (Keluhan & Perbaikan): baru -> diproses -> selesai.
-- ---------------------------------------------------------------------
CREATE TABLE `keluhan` (
  `id_keluhan`    INT  NOT NULL AUTO_INCREMENT,
  `id_sewa`       INT  NOT NULL,
  `tanggal_lapor` DATE NOT NULL,
  `deskripsi`     TEXT NOT NULL,
  `prioritas`     ENUM('rendah','sedang','tinggi') NOT NULL DEFAULT 'sedang',
  `status`        ENUM('baru','diproses','selesai') NOT NULL DEFAULT 'baru',
  PRIMARY KEY (`id_keluhan`),
  KEY `idx_keluhan_sewa` (`id_sewa`),
  KEY `idx_keluhan_status` (`status`),
  CONSTRAINT `fk_keluhan_sewa` FOREIGN KEY (`id_sewa`)
    REFERENCES `sewa` (`id_sewa`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- perbaikan : tindakan perbaikan atas sebuah keluhan.
-- Proses bisnis 4 (Keluhan & Perbaikan). Saat perbaikan dimulai,
-- kamar -> 'perbaikan' & keluhan -> 'diproses'; saat tanggal_selesai
-- diisi, kamar kembali 'terisi'/'kosong' & keluhan -> 'selesai'.
-- ---------------------------------------------------------------------
CREATE TABLE `perbaikan` (
  `id_perbaikan`    INT           NOT NULL AUTO_INCREMENT,
  `id_keluhan`      INT           NOT NULL,
  `id_pengguna`     INT           NOT NULL,
  `tanggal_mulai`   DATE          NOT NULL,
  `tanggal_selesai` DATE          NULL,
  `tindakan`        TEXT,
  `biaya`           DECIMAL(12,2) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id_perbaikan`),
  KEY `idx_perbaikan_keluhan` (`id_keluhan`),
  KEY `idx_perbaikan_pengguna` (`id_pengguna`),
  CONSTRAINT `chk_perbaikan_biaya` CHECK (`biaya` >= 0),
  CONSTRAINT `chk_perbaikan_tanggal` CHECK (`tanggal_selesai` IS NULL OR `tanggal_selesai` >= `tanggal_mulai`),
  CONSTRAINT `fk_perbaikan_keluhan` FOREIGN KEY (`id_keluhan`)
    REFERENCES `keluhan` (`id_keluhan`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_perbaikan_pengguna` FOREIGN KEY (`id_pengguna`)
    REFERENCES `pengguna` (`id_pengguna`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
