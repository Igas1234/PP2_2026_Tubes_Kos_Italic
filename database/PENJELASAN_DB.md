# Penjelasan Desain Database `kos_db` — Manajemen Kos "Kosan Italic"

Dokumen ini menjelaskan isi `schema.sql` (struktur) dan `data_uji.sql` (data uji) supaya desainnya bisa dipahami dan dipresentasikan.

- **DBMS:** MySQL 8.0 (Laragon). Semua tabel memakai **InnoDB** karena hanya InnoDB yang mendukung *foreign key* dan transaksi.
- **Cara import:** phpMyAdmin → Import → pilih `schema.sql` → Go, lalu ulangi dengan `data_uji.sql`. Database `kos_db` dibuat otomatis oleh `schema.sql`. Keduanya boleh di-import ulang kapan saja dengan urutan yang sama; `schema.sql` men-*drop* semua tabel lalu membuatnya lagi.
- **Tanggal acuan data uji:** 5 Desember 2026.
- **Akun login dummy:** `admin` / `admin123` (role admin) dan `pengelola` / `pengelola123` (role pengelola).

---

## 1. Gambaran umum

Ada 10 tabel yang terbagi menjadi tiga kelompok:

| Kelompok | Tabel | Sifat |
|---|---|---|
| **Master** | `pengguna`, `tipe_kamar`, `kamar`, `penghuni` | Data yang jarang berubah dan dirujuk tabel lain |
| **Transaksi** | `sewa`, `tagihan` + `detail_tagihan`, `pembayaran` | Kejadian bisnis yang terus bertambah |
| **Layanan** | `keluhan`, `perbaikan` | Pemeliharaan kamar |

```
tipe_kamar 1──N kamar 1──N sewa N──1 penghuni
                            │  │
               pengguna 1──N┘  ├──1──N tagihan 1──N detail_tagihan
                  │            │         │
                  │            │         └──1──N pembayaran N──1 pengguna
                  │            └──1──N keluhan 1──N perbaikan N──1 pengguna
```

### ERD (Entity Relationship Diagram)

Diagram di bawah ditulis dengan **Mermaid**. Diagram ini tampil sebagai gambar di GitHub, di VS Code (dengan ekstensi *Markdown Preview Mermaid Support*), atau bisa ditempel ke [mermaid.live](https://mermaid.live) untuk diekspor ke PNG/SVG.

Cara membaca garis relasi: `||` = tepat satu, `o{` = nol atau banyak. Contohnya `tipe_kamar ||--o{ kamar` berarti satu tipe kamar dimiliki nol atau banyak kamar, dan setiap kamar punya tepat satu tipe.

```mermaid
erDiagram
    tipe_kamar ||--o{ kamar          : "memiliki"
    kamar      ||--o{ sewa           : "disewa dalam"
    penghuni   ||--o{ sewa           : "menyewa"
    pengguna   ||--o{ sewa           : "memproses"
    sewa       ||--o{ tagihan        : "ditagih lewat"
    tagihan    ||--o{ detail_tagihan : "berisi"
    tagihan    ||--o{ pembayaran     : "dibayar lewat"
    pengguna   ||--o{ pembayaran     : "menerima"
    sewa       ||--o{ keluhan        : "melaporkan"
    keluhan    ||--o{ perbaikan      : "ditangani lewat"
    pengguna   ||--o{ perbaikan      : "mengerjakan"

    pengguna {
        int       id_pengguna   PK
        varchar   username      UK
        varchar   password_hash
        varchar   nama_lengkap
        enum      role          "admin | pengelola"
        tinyint   aktif
        timestamp created_at
    }

    tipe_kamar {
        int     id_tipe       PK
        varchar nama_tipe     UK
        decimal harga_bulanan
        text    fasilitas
    }

    kamar {
        int     id_kamar    PK
        varchar nomor_kamar UK
        int     id_tipe     FK
        int     lantai
        enum    status      "kosong | terisi | perbaikan"
    }

    penghuni {
        int     id_penghuni    PK
        char    nik            UK
        varchar nama
        varchar no_hp
        varchar email          UK "boleh NULL"
        varchar alamat_asal
        date    tanggal_daftar
    }

    sewa {
        int     id_sewa         PK
        int     id_penghuni     FK
        int     id_kamar        FK
        int     id_pengguna     FK
        date    tanggal_mulai
        date    tanggal_selesai "NULL = masih aktif"
        decimal harga_sewa      "salinan harga tipe"
        enum    status          "aktif | selesai"
    }

    tagihan {
        int     id_tagihan     PK
        varchar no_tagihan     UK "TGH-YYYYMM-0001"
        int     id_sewa        FK "UK bersama periode"
        date    periode        "selalu tanggal 1"
        date    tanggal_terbit
        date    jatuh_tempo
        decimal total          "SUM detail_tagihan"
        enum    status         "belum_lunas | cicil | lunas"
    }

    detail_tagihan {
        int     id_detail  PK
        int     id_tagihan FK
        enum    jenis      "sewa | listrik | air | laundry | denda | lainnya"
        varchar keterangan
        decimal jumlah
    }

    pembayaran {
        int     id_pembayaran PK
        varchar no_pembayaran UK "BYR-YYYYMMDD-0001"
        int     id_tagihan    FK
        int     id_pengguna   FK
        date    tanggal_bayar
        decimal jumlah_bayar  "> 0"
        enum    metode        "tunai | transfer"
        varchar keterangan
    }

    keluhan {
        int  id_keluhan    PK
        int  id_sewa       FK
        date tanggal_lapor
        text deskripsi
        enum prioritas     "rendah | sedang | tinggi"
        enum status        "baru | diproses | selesai"
    }

    perbaikan {
        int     id_perbaikan    PK
        int     id_keluhan      FK
        int     id_pengguna     FK
        date    tanggal_mulai
        date    tanggal_selesai "NULL = masih berjalan"
        text    tindakan
        decimal biaya
    }
```

Keterangan: **PK** = *primary key*, **FK** = *foreign key*, **UK** = *unique key*. Semua kolom uang bertipe `DECIMAL(12,2)`; detail tipe data, CHECK, dan index lengkap ada di `schema.sql`.

---

## 2. Penjelasan tiap tabel

### 2.1 `pengguna`
Berisi akun yang bisa **login** ke aplikasi.
- `password_hash` menyimpan **hash SHA-256** (64 karakter hex huruf kecil), bukan password asli. Di Java, password yang diketik diubah dengan `MessageDigest.getInstance("SHA-256")`, dikonversi ke hex lowercase, lalu dibandingkan dengan isi kolom ini.
- `role` (`admin` / `pengelola`) dipakai untuk hak akses menu. Contohnya, hanya admin yang boleh mengelola master pengguna dan tipe kamar.
- `aktif` dipakai untuk menonaktifkan akun tanpa menghapusnya, karena akun itu masih dirujuk oleh data sewa dan pembayaran lama.

### 2.2 `tipe_kamar`
Master tipe kamar: **Standar** (Rp800.000), **Deluxe** (Rp1.200.000), dan **VIP** (Rp1.750.000), beserta fasilitasnya. Harga di tabel ini adalah **harga berlaku saat ini**.

### 2.3 `kamar`
Data fisik setiap kamar: nomor, lantai, tipe, dan `status` saat ini.
- `kosong`: boleh disewa.
- `terisi`: ada sewa aktif.
- `perbaikan`: sedang diperbaiki dan **tidak boleh disewa**.

Ada 12 kamar: lantai 1 (101–104, Standar), lantai 2 (201–204, Deluxe), dan lantai 3 (301–304, VIP).

### 2.4 `penghuni`
Master data orang yang menyewa. `nik` bertipe `CHAR(16)` karena panjang NIK selalu 16 digit, dan kolom ini `UNIQUE` supaya satu orang tidak terdaftar dua kali. `email` boleh `NULL`, tetapi kalau diisi harus unik. MySQL mengizinkan banyak baris `NULL` pada kolom `UNIQUE`. Kolom `nama` diberi index karena sering dicari.

### 2.5 `sewa`
**Kontrak sewa**, yaitu penghubung antara penghuni dan kamar dalam rentang waktu tertentu.
- `harga_sewa` adalah **salinan** `tipe_kamar.harga_bulanan` saat sewa dibuat. Jadi kalau harga tipe naik, kontrak lama tidak ikut berubah dan tagihan lama tetap benar (prinsip *historical data*).
- `tanggal_selesai` bernilai `NULL` selama sewa masih aktif. Kolom ini diisi saat penghuni *check-out*.
- `id_pengguna` mencatat petugas yang membuat sewa (jejak audit).

### 2.6 `tagihan` (header transaksi)
Tagihan bulanan untuk satu sewa.
- `no_tagihan` memakai format `TGH-YYYYMM-0001`, dengan nomor urut yang mulai dari 0001 lagi setiap bulan.
- `periode` **selalu tanggal 1**, misalnya `2026-11-01` untuk November. Aturan ini dijaga oleh CHECK `DAYOFMONTH(periode) = 1` supaya filter "per bulan" cukup memakai `periode = ?`.
- `UNIQUE (id_sewa, periode)` mencegah satu sewa ditagih dua kali di bulan yang sama.
- `total` = jumlah semua `detail_tagihan.jumlah` milik tagihan itu. Nilainya disimpan (bukan dihitung saat dibaca) supaya laporan cepat. Konsekuensinya, Java **wajib menghitung ulang** `total` setiap kali detail berubah.
- `status`: `belum_lunas` → `cicil` → `lunas`.

### 2.7 `detail_tagihan` (detail transaksi)
Rincian item tagihan. Jenisnya: `sewa`, `listrik`, `air`, `laundry`, `denda`, dan `lainnya`. Pola **header–detail** ini sama seperti nota belanja: satu nota punya banyak baris barang. Denda keterlambatan dicatat sebagai **baris baru** berjenis `denda`, bukan kolom terpisah, supaya tagihan bisa punya nol atau lebih denda dan mudah dijumlahkan.

### 2.8 `pembayaran`
Setiap transaksi uang masuk. **Satu tagihan bisa punya banyak pembayaran** (cicilan).
- `no_pembayaran` memakai format `BYR-YYYYMMDD-0001`, dengan nomor urut yang mulai lagi setiap hari.
- CHECK `jumlah_bayar > 0`: pembayaran nol atau negatif ditolak database.
- `tanggal_bayar` diberi index karena laporan pendapatan difilter berdasarkan rentang tanggal.

### 2.9 `keluhan`
Laporan masalah dari penghuni. Tabel ini merujuk ke **`sewa`**, bukan langsung ke penghuni atau kamar, karena satu baris sewa sudah menjawab **siapa** yang melapor dan **kamar mana** yang bermasalah. Kedua informasi itu didapat lewat join. Status keluhan: `baru` → `diproses` → `selesai`.

### 2.10 `perbaikan`
Tindakan teknis atas sebuah keluhan: petugas, tanggal mulai dan selesai, tindakan, serta biaya. Nilai `tanggal_selesai = NULL` berarti **perbaikan masih berjalan**.

---

## 3. Relasi (semuanya 1–N)

Semua foreign key memakai **`ON DELETE RESTRICT ON UPDATE CASCADE`**:
- **RESTRICT:** data induk tidak bisa dihapus selama masih dipakai. Contohnya, kamar 101 tidak bisa dihapus karena punya riwayat sewa. Ini melindungi data keuangan dan riwayat.
- **CASCADE (update):** kalau primary key induk berubah, nilai FK di tabel anak ikut berubah. Dalam praktiknya hal ini jarang terjadi karena PK bersifat `AUTO_INCREMENT`.

| # | Relasi (1 → N) | Constraint | Alasan |
|---|---|---|---|
| 1 | `tipe_kamar` → `kamar` | `fk_kamar_tipe` | Satu tipe dimiliki banyak kamar; harga dan fasilitas cukup ditulis sekali (normalisasi). |
| 2 | `kamar` → `sewa` | `fk_sewa_kamar` | Satu kamar disewa bergantian oleh banyak orang dari waktu ke waktu (riwayat). Pada satu waktu hanya ada satu sewa aktif, dan aturan ini dijaga oleh Java. |
| 3 | `penghuni` → `sewa` | `fk_sewa_penghuni` | Satu orang bisa menyewa lagi di kemudian hari atau pindah kamar. Relasi N–N antara penghuni dan kamar dipecah menjadi tabel `sewa`. |
| 4 | `pengguna` → `sewa` | `fk_sewa_pengguna` | Mencatat petugas yang memproses sewa (audit). |
| 5 | `sewa` → `tagihan` | `fk_tagihan_sewa` | Satu sewa ditagih setiap bulan, jadi punya banyak tagihan (maksimal satu per periode). |
| 6 | `tagihan` → `detail_tagihan` | `fk_detail_tagihan` | Pola header–detail: satu tagihan memiliki banyak item biaya. |
| 7 | `tagihan` → `pembayaran` | `fk_pembayaran_tagihan` | Mendukung **cicilan**: satu tagihan bisa dibayar beberapa kali. |
| 8 | `pengguna` → `pembayaran` | `fk_pembayaran_pengguna` | Mencatat petugas yang menerima uang (penting untuk pertanggungjawaban kas). |
| 9 | `sewa` → `keluhan` | `fk_keluhan_sewa` | Selama tinggal, penghuni bisa melapor berkali-kali; dari sewa diketahui pelapor dan kamarnya. |
| 10 | `keluhan` → `perbaikan` | `fk_perbaikan_keluhan` | Satu keluhan bisa butuh beberapa kali perbaikan, misalnya perbaikan pertama gagal. |
| 11 | `pengguna` → `perbaikan` | `fk_perbaikan_pengguna` | Mencatat petugas yang menangani perbaikan. |

### Constraint lain yang menjaga kualitas data
- **UNIQUE:** `username`, `nama_tipe`, `nomor_kamar`, `nik`, `email`, `no_tagihan`, `no_pembayaran`, serta `(id_sewa, periode)`.
- **CHECK** (MySQL 8.0.16+):
  - Uang: harga, total, jumlah, dan biaya `>= 0`; `jumlah_bayar > 0`.
  - `periode` selalu tanggal 1.
  - `jatuh_tempo >= tanggal_terbit`.
  - `tanggal_selesai >= tanggal_mulai` di tabel sewa dan perbaikan.
  - `lantai >= 1`.
- **INDEX** pada kolom yang sering dicari atau difilter: `penghuni.nama`, `kamar.status`, `tagihan.periode`, `tagihan.status`, dan `pembayaran.tanggal_bayar`, ditambah index di setiap kolom FK.
- **DECIMAL(12,2)** untuk uang, bukan `FLOAT`/`DOUBLE`, karena tipe desimal menyimpan angka secara **tepat** tanpa galat pembulatan. Di Java, padanannya adalah `BigDecimal` (`rs.getBigDecimal(...)`).

---

## 4. Empat proses bisnis dan pengaruhnya terhadap data

> Tidak ada trigger atau stored procedure. Semua langkah di bawah dikerjakan di **DAO Java** dalam satu **transaksi JDBC** (`conn.setAutoCommit(false)` → beberapa query → `commit()`, atau `rollback()` jika ada error). Dengan begitu data tidak setengah tersimpan.

### Proses 1 — Sewa (check-in dan check-out)
**Check-in:**
1. Pastikan `kamar.status = 'kosong'`. Kamar `terisi` atau `perbaikan` ditolak. Gunakan `SELECT ... FOR UPDATE` supaya dua petugas tidak menyewakan kamar yang sama bersamaan.
2. Ambil `tipe_kamar.harga_bulanan`, lalu `INSERT INTO sewa (...)` dengan `harga_sewa` = harga tersebut dan `status = 'aktif'`.
3. `UPDATE kamar SET status = 'terisi'`.

**Check-out:**
1. `UPDATE sewa SET status = 'selesai', tanggal_selesai = ?`.
2. `UPDATE kamar SET status = 'kosong'`, kecuali kamar langsung masuk perbaikan (lihat Proses 4).

**Dampak ke proses lain:** hanya sewa `aktif` yang boleh ditagih (Proses 2), dan keluhan diajukan atas nama sewa (Proses 4).

### Proses 2 — Penerbitan tagihan (header + detail)
1. Pastikan `sewa.status = 'aktif'` dan belum ada tagihan untuk periode itu. `UNIQUE(id_sewa, periode)` menjadi pengaman terakhir di level database.
2. Buat nomor `TGH-YYYYMM-xxxx`, lalu `INSERT INTO tagihan` dengan `total = 0`.
3. `INSERT` baris detail: `sewa` (dari `sewa.harga_sewa`), `listrik`, `laundry`, dan seterusnya.
4. `UPDATE tagihan SET total = (SELECT SUM(jumlah) FROM detail_tagihan WHERE id_tagihan = ?)`.
5. **Denda:** jika lewat `jatuh_tempo` dan belum lunas, tambahkan baris `jenis = 'denda'`, hitung ulang `total` (langkah 4), lalu sesuaikan `status` (lihat Proses 3).

**Dampak:** tagihan menjadi sasaran Proses 3 dan sumber laporan tunggakan.

### Proses 3 — Pembayaran (boleh cicil)
1. Buat nomor `BYR-YYYYMMDD-xxxx`, lalu `INSERT INTO pembayaran`. Sebaiknya Java juga menolak jumlah yang melebihi sisa tagihan.
2. Hitung `dibayar = SUM(jumlah_bayar)` untuk tagihan itu.
3. Tentukan status tagihan:
   - `dibayar >= total` → `lunas`
   - `0 < dibayar < total` → `cicil`
   - `dibayar = 0` → `belum_lunas`
4. `UPDATE tagihan SET status = ?`.

**Dampak:** status ini dipakai laporan tunggakan. Pendapatan dihitung dari `pembayaran.tanggal_bayar`, yaitu uang yang benar-benar diterima.

### Proses 4 — Keluhan dan perbaikan
1. Penghuni melapor: `INSERT INTO keluhan` dengan `status = 'baru'`.
2. Perbaikan dimulai: `INSERT INTO perbaikan` dengan `tanggal_selesai = NULL`, lalu `UPDATE keluhan SET status = 'diproses'` dan `UPDATE kamar SET status = 'perbaikan'`. Kamar dengan status ini **tidak bisa disewakan** (Proses 1 langkah 1).
3. Perbaikan selesai: isi `tanggal_selesai` dan `biaya`, ubah keluhan menjadi `selesai`, lalu kembalikan status kamar: **`terisi` jika masih ada sewa aktif di kamar itu, `kosong` jika tidak ada**.

### Contoh alur di data uji
- **Kamar 204:** penghuni Putri (sewa 8) melapor plafon bocor pada 25 Nov (keluhan 3), lalu check-out pada 30 Nov. Perbaikan dimulai 1 Des dan masih berjalan, sehingga kamar 204 berstatus **`perbaikan`**, sewa 8 berstatus `selesai`, dan keluhan 3 berstatus `diproses`.
- **Tagihan November** menunjukkan semua status:
  - TGH-202611-0005 dicicil dua kali sampai **lunas**.
  - TGH-202611-0002 dan 0007 berstatus **cicil**.
  - TGH-202611-0004 **belum dibayar sama sekali** dan sudah kena denda.

### Ringkasan data uji

| Tabel | Isi |
|---|---|
| kamar | 7 terisi, 1 perbaikan (204), 4 kosong (103, 104, 303, 304) |
| sewa | 7 aktif + 1 selesai |
| tagihan | 23 (Okt 8, Nov 8, Des 7): 15 lunas, 3 cicil, 5 belum_lunas |
| detail_tagihan | 57 baris, 5 di antaranya denda |
| pembayaran | 19 transaksi |
| keluhan / perbaikan | 4 keluhan (2 selesai, 1 diproses, 1 baru) / 3 perbaikan (1 berjalan) |

---

## 5. Contoh query laporan berparameter

Tanda `?` adalah parameter untuk `PreparedStatement` di Java. Selalu pakai `PreparedStatement`, bukan menyambung string, supaya aman dari SQL injection.

### 5.1 Laporan tunggakan per bulan
Parameter: `periode` (tanggal 1 bulan yang dipilih, misalnya `2026-11-01`).

```sql
SELECT t.no_tagihan,
       p.nama,
       k.nomor_kamar,
       t.jatuh_tempo,
       t.total,
       COALESCE(SUM(b.jumlah_bayar), 0)           AS dibayar,
       t.total - COALESCE(SUM(b.jumlah_bayar), 0) AS sisa,
       t.status
FROM tagihan t
JOIN sewa s      ON s.id_sewa     = t.id_sewa
JOIN penghuni p  ON p.id_penghuni = s.id_penghuni
JOIN kamar k     ON k.id_kamar    = s.id_kamar
LEFT JOIN pembayaran b ON b.id_tagihan = t.id_tagihan   -- LEFT: tagihan tanpa pembayaran tetap muncul
WHERE t.periode = ?
  AND t.status <> 'lunas'
GROUP BY t.id_tagihan, t.no_tagihan, p.nama, k.nomor_kamar,
         t.jatuh_tempo, t.total, t.status
ORDER BY sisa DESC;
```

```java
ps.setDate(1, java.sql.Date.valueOf(LocalDate.of(tahun, bulan, 1)));
```

Hasil untuk `2026-11-01`, yang sudah diuji di MySQL lokal:

| no_tagihan | nama | kamar | total | dibayar | sisa | status |
|---|---|---|---:|---:|---:|---|
| TGH-202611-0004 | Dewi Lestari | 202 | 1.350.000 | 0 | 1.350.000 | belum_lunas |
| TGH-202611-0007 | Fajar Nugroho | 302 | 1.940.000 | 1.000.000 | 940.000 | cicil |
| TGH-202611-0002 | Siti Rahmawati | 102 | 925.000 | 500.000 | 425.000 | cicil |

### 5.2 Laporan pendapatan per tipe kamar dalam rentang tanggal
Parameter: `tanggal_dari` dan `tanggal_sampai`. Pendapatan dihitung dari **uang yang diterima** (`pembayaran.tanggal_bayar`), bukan dari tagihan yang diterbitkan.

```sql
SELECT tk.nama_tipe,
       COUNT(x.id_pembayaran)          AS jumlah_transaksi,
       COALESCE(SUM(x.jumlah_bayar), 0) AS pendapatan
FROM tipe_kamar tk
LEFT JOIN (
    SELECT k.id_tipe, b.id_pembayaran, b.jumlah_bayar
    FROM pembayaran b
    JOIN tagihan t ON t.id_tagihan = b.id_tagihan
    JOIN sewa s    ON s.id_sewa    = t.id_sewa
    JOIN kamar k   ON k.id_kamar   = s.id_kamar
    WHERE b.tanggal_bayar BETWEEN ? AND ?
) x ON x.id_tipe = tk.id_tipe          -- LEFT: tipe tanpa pendapatan tetap tampil (0)
GROUP BY tk.id_tipe, tk.nama_tipe
ORDER BY pendapatan DESC;
```

Hasil untuk `2026-11-01` s.d. `2026-11-30`:

| nama_tipe | jumlah_transaksi | pendapatan |
|---|---:|---:|
| Deluxe | 4 | 4.035.000 |
| VIP | 2 | 3.010.000 |
| Standar | 2 | 1.390.000 |

Jalur join `pembayaran → tagihan → sewa → kamar → tipe_kamar` menunjukkan gunanya relasi berantai: setiap rupiah bisa ditelusuri asalnya sampai ke tipe kamar.

---

## 6. Hasil uji konsistensi

File diuji dengan meng-import ke MySQL 8.0.30 (Laragon) sebanyak dua kali (impor ulang aman). Semua pengecekan menghasilkan **0 pelanggaran**:

- Semua FK valid; 11 FK seluruhnya `RESTRICT` / `CASCADE`, dan semua tabel ber-engine InnoDB.
- `tagihan.total` sama dengan `SUM(detail_tagihan.jumlah)` untuk ke-23 tagihan.
- Status setiap tagihan sesuai dengan total pembayarannya.
- Status kamar sesuai dengan data sewa aktif dan perbaikan yang berjalan.
- Tidak ada kamar atau penghuni dengan lebih dari satu sewa aktif.
- Tidak ada tagihan di luar masa sewa; baris detail `sewa` sama dengan `sewa.harga_sewa`.
- Nomor `TGH-`/`BYR-` sesuai dengan periode atau tanggal bayarnya.
- Status keluhan sesuai dengan data perbaikannya.
- Hash `SHA2('admin123', 256)` = `240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9`, sama dengan hasil `MessageDigest` SHA-256 di Java.
- Constraint terbukti menolak data salah:
  - pembayaran Rp0 ditolak oleh `chk_pembayaran_jumlah`;
  - periode tanggal 15 ditolak oleh `chk_tagihan_periode_tgl1`;
  - tagihan ganda untuk periode yang sama ditolak oleh `uq_tagihan_sewa_periode`;
  - menghapus kamar yang punya riwayat sewa ditolak oleh `fk_sewa_kamar`.
