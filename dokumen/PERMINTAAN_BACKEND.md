# Permintaan Backend: Kontrak Controller untuk Halaman Front End

Dokumen ini dibuat oleh tim front end sebagai **kontrak** antara halaman (`kos.view`) dan backend
(`kos.controller` + `kos.dao`). Halaman akan memanggil method dengan **nama, parameter, dan tipe
kembalian persis seperti di dokumen ini**. Kalau ada yang perlu diubah, bicarakan dulu di grup;
jangan ganti nama sendiri.

- Tanggal pemeriksaan: 12 Desember 2026, branch `fabregas` (sama dengan isi `dev`).
- Yang diperiksa: semua file di `source/src/kos/view`, controller, DAO, model, dan `database/schema.sql`.
- Pembagian: **Danny** = Penghuni, Sewa, Keluhan & Perbaikan, Dashboard, Pengguna.
  **Yoga** = Kamar & Tipe Kamar, Tagihan, Pembayaran, Laporan.

---

## 1. Hasil pemeriksaan halaman

Di `source/src/kos/view` hanya ada 4 file: `LoginForm`, `MainMenu`, `KamarPanel`, dan `Pesan` (helper
dialog, bukan halaman). Delapan menu lain di sidebar masih memakai `MainMenu.halamanSegera(...)`, yaitu
panel bertuliskan *"Halaman ini akan dibuat pada tahap berikutnya."*

Tidak ada method yang berisi `UnsupportedOperationException` atau `TODO`. Method yang belum dibuat
memang **belum ada sama sekali**. DAO selain `PenggunaDao` dan `KamarDao` baru berupa interface kosong
(`extends Dao<T, Integer>`) tanpa kelas implementasi.

Untuk halaman yang masih placeholder, kolom dan isi form di bawah adalah **rancangan front end**
(diturunkan dari skema database). Halaman itu akan dibuat memanggil method di bagian 3 dan 4.

| Halaman (menu) | Status tampilan | Method controller yang dipanggil | Status method | PJ |
|---|---|---|---|---|
| Login (`LoginForm`) | **Sudah jadi** | `AuthController.login(String, char[])` | Sudah berfungsi | Danny (Pengguna) |
| Menu utama (`MainMenu`) | **Sudah jadi** (sidebar, CardLayout, menu admin, logout) | tidak ada | n/a | n/a |
| Dashboard (`DashboardPanel`) | **Sudah jadi**, sementara memakai **data contoh** (`SumberDataContoh`) | `DashboardController.*` (6 method + 5 tambahan, lihat 3.4) | Belum ada | Danny |
| Data Kamar (`KamarPanel`) | **Sebagian jadi**: tabel + filter sudah; form tambah/ubah belum | `KamarController.cari(String, String)` | Sudah berfungsi | Yoga |
| | | `KamarController.tambah(Kamar)`, `ubah(Kamar)` | Sudah ada, belum dipanggil view | Yoga |
| | | `TipeKamarController.semuaTipe()` (combo tipe di form) | Belum ada | Yoga |
| Tipe Kamar (admin) | Placeholder | `TipeKamarController.*` | Belum ada | Yoga |
| Penghuni | Placeholder | `PenghuniController.*` | Belum ada | Danny |
| Sewa (Check-in/out) | Placeholder | `SewaController.*` | Belum ada | Danny |
| Tagihan | Placeholder | `TagihanController.*` | Belum ada | Yoga |
| Pembayaran | Placeholder | `PembayaranController.*` | Belum ada | Yoga |
| Keluhan & Perbaikan | Placeholder | `KeluhanController.*`, `PerbaikanController.*` | Belum ada | Danny |
| Laporan | Placeholder | `LaporanController.*` | Belum ada | Yoga |
| Pengguna (admin) | Placeholder | `PenggunaController.*` | Belum ada (DAO-nya sudah ada) | Danny |

### Detail halaman yang sudah ada

**LoginForm**
- Form: `Username` (JTextField), `Password` (JPasswordField), tombol `Masuk` (Enter juga bisa).
- Memanggil `AuthController.login(username, password)` di SwingWorker. Hasilnya `Pengguna`, lalu
  dikirim ke `new MainMenu(pengguna)`.
- Aturan yang sudah dijamin: input wajib diisi, password di-hash SHA-256, pesan salah login dibuat
  umum, akun `aktif = 0` ditolak, dan array password dikosongkan di `finally`.

**MainMenu**
- Sidebar: Dashboard, Data Kamar, Tipe Kamar (admin), Penghuni, Sewa (Check-in/out), Tagihan,
  Pembayaran, Keluhan & Perbaikan, Laporan, Pengguna (admin), Logout.
- Objek `Pengguna` yang sedang login ada di `MainMenu`. Front end akan meneruskannya ke halaman
  yang mencatat petugas (Sewa, Pembayaran, Perbaikan, Pengguna). Karena itu method backend menerima
  `int idPengguna` atau `Pengguna pelaku` dan **tidak perlu** mencari sendiri siapa yang login.

**KamarPanel**
- Filter: `Nomor` (JTextField), `Status` (combo: `Semua`, `kosong`, `terisi`, `perbaikan`), tombol `Cari`.
- Tabel: `No`, `Nomor Kamar`, `Tipe`, `Lantai`, `Status`.
- Memanggil `KamarController.cari(kataKunci, status)`. String `"Semua"` atau null berarti semua status.
  **Konvensi ini dipakai juga untuk semua method `cari` lain di dokumen ini.**
- Yang akan ditambahkan front end: form Tambah/Ubah dengan field `Nomor Kamar`, combo `Tipe`
  (dari `TipeKamarController.semuaTipe()`), `Lantai` (spinner ≥ 1), dan combo `Status`
  (`kosong`/`perbaikan` saja; `terisi` tidak boleh dipilih manual).

---

## 2. Aturan umum untuk semua backend

1. **View → Controller → DAO.** SQL hanya di `kos.dao.impl`. Controller tidak boleh berisi SQL.
   View hanya memanggil controller.
2. **Pola konstruktor** sama seperti `KamarController`: konstruktor tanpa parameter memakai
   `...DaoImpl`, dan konstruktor kedua menerima interface DAO.
3. **Exception**
   - Pelanggaran aturan → `throw new ValidasiException("pesan untuk pengguna")`. Pesan ini langsung
     tampil di dialog "Periksa Input" (lihat `Pesan.kesalahan`), jadi tulis dalam bahasa Indonesia
     yang jelas.
   - Masalah database → biarkan `SQLException` naik.
   - Error UNIQUE dari MySQL (`SQLIntegrityConstraintViolationException`) sebaiknya **dicek lebih dulu**
     di controller (misalnya `isNikDipakai`). Jadi pengguna melihat pesan yang ramah, bukan pesan SQL.
4. **PreparedStatement** untuk semua query, dan try-with-resources untuk Connection/Statement/ResultSet.
5. **Transaksi**: proses yang mengubah lebih dari satu tabel wajib memakai **satu Connection**
   dengan `setAutoCommit(false)` → `commit()`, atau `rollback()` di `catch`. Proses ini **tidak bisa**
   memanggil method DAO lain yang membuka koneksi sendiri. SQL untuk tabel lain ditulis di DAO yang
   menjalankan transaksi itu.
6. **Uang** memakai `BigDecimal`, tanggal memakai `LocalDate` (`java.sql.Date.valueOf` / `rs.getDate(...).toLocalDate()`).
7. **Tidak ada method hapus.** Semua FK memakai `ON DELETE RESTRICT` dan data dipakai untuk riwayat.
   Pengguna dinonaktifkan dengan `aktif = 0`, bukan dihapus.
8. **Field tampilan (hasil JOIN)**: tabel di halaman butuh nama penghuni, nomor kamar, dan sebagainya.
   Tambahkan field non-kolom di model seperti `Kamar.namaTipe` (getter/setter biasa, tanpa validasi
   wajib). Daftar field yang diminta ada di bagian per orang.

---

## 3. Tugas Danny

Area: Penghuni, Sewa, Keluhan & Perbaikan, Dashboard, Pengguna.

### 3.1 Penghuni (halaman: **Penghuni**; juga combo di halaman **Sewa**)

**Rancangan tampilan**
- Filter: kata kunci (nama / NIK / no HP), tombol Cari.
- Tabel: `No`, `NIK`, `Nama`, `No HP`, `Email`, `Alamat Asal`, `Tanggal Daftar`.
- Form: `NIK`, `Nama`, `No HP`, `Email` (opsional), `Alamat Asal` (opsional), `Tanggal Daftar`.

**Kelas baru:** `kos.controller.PenghuniController`, `kos.dao.impl.PenghuniDaoImpl`
**Tabel:** `penghuni` (baca `sewa` untuk cek sewa aktif)

| Method (PenghuniController) | Dipanggil dari | Keterangan |
|---|---|---|
| `public List<Penghuni> semuaPenghuni() throws SQLException` | Penghuni | Urut nama. |
| `public List<Penghuni> cari(String kataKunci) throws SQLException` | Penghuni | `LIKE` pada `nama`, `nik`, `no_hp`. Kosong/null = semua. |
| `public List<Penghuni> penghuniTanpaSewaAktif() throws SQLException` | Sewa (combo check-in) | Penghuni yang **tidak** punya sewa `aktif`. |
| `public Penghuni tambah(Penghuni penghuni) throws ValidasiException, SQLException` | Penghuni | Mengembalikan objek dengan `idPenghuni` terisi. |
| `public void ubah(Penghuni penghuni) throws ValidasiException, SQLException` | Penghuni | |

**Tambahan di `PenghuniDao`** (selain `findAll`, `findById`, `insert`, `update` dari `Dao`):
```java
List<Penghuni> cari(String kataKunci) throws SQLException;
List<Penghuni> findTanpaSewaAktif() throws SQLException;
boolean isNikDipakai(String nik, int kecualiIdPenghuni) throws SQLException;
boolean isEmailDipakai(String email, int kecualiIdPenghuni) throws SQLException;
```

**Validasi & aturan bisnis**
- NIK 16 digit, nama wajib diisi, no HP 8–15 digit, format email: sudah dicek setter model. Controller
  tetap memeriksa objek tidak null.
- **NIK tidak boleh dobel** → `isNikDipakai(nik, 0)` saat tambah, `isNikDipakai(nik, id)` saat ubah.
- **Email tidak boleh dobel jika diisi**. Email kosong disimpan `NULL`, bukan string kosong.
- `tanggalDaftar` wajib diisi dan tidak boleh di masa depan. Kalau null saat tambah, isi `LocalDate.now()`.
- `ubah`: penghuni harus ada (`findById`), kalau tidak ada lempar "Penghuni tidak ditemukan".

### 3.2 Sewa / Check-in & Check-out (halaman: **Sewa**; juga combo di **Keluhan** dan **Tagihan**)

**Rancangan tampilan**
- Filter: kata kunci (nama penghuni / nomor kamar), combo status (`Semua`, `aktif`, `selesai`).
- Tabel: `No`, `Penghuni`, `Kamar`, `Tanggal Mulai`, `Tanggal Selesai`, `Harga Sewa`, `Status`.
- Form Check-in: combo `Penghuni` (`PenghuniController.penghuniTanpaSewaAktif()`), combo `Kamar`
  (`KamarController.cari(null, "kosong")`, sudah ada), `Tanggal Mulai`. Harga diambil otomatis.
- Form Check-out: pilih baris sewa aktif, isi `Tanggal Selesai`.

**Kelas baru:** `kos.controller.SewaController`, `kos.dao.impl.SewaDaoImpl`
**Tabel:** `sewa`, `kamar`, `tipe_kamar`, `penghuni`, `perbaikan`, `keluhan`
**Field tampilan baru di model `Sewa`:** `namaPenghuni` (String), `nomorKamar` (String)

| Method (SewaController) | Dipanggil dari | Keterangan |
|---|---|---|
| `public List<Sewa> cari(String kataKunci, String status) throws ValidasiException, SQLException` | Sewa | Status `"Semua"`/null = semua; selain `aktif`/`selesai` → ValidasiException. |
| `public List<Sewa> sewaAktif() throws SQLException` | Keluhan (combo pelapor), Tagihan (combo sewa) | **Dipakai halaman Yoga juga.** Wajib berisi `namaPenghuni` + `nomorKamar`. |
| `public Sewa checkIn(int idPenghuni, int idKamar, LocalDate tanggalMulai, int idPengguna) throws ValidasiException, SQLException` | Sewa | Mengembalikan sewa baru (id terisi). |
| `public void checkOut(int idSewa, LocalDate tanggalSelesai) throws ValidasiException, SQLException` | Sewa | |

**Tambahan di `SewaDao`:**
```java
List<Sewa> cari(String kataKunci, String status) throws SQLException;
List<Sewa> findAktif() throws SQLException;
boolean penghuniPunyaSewaAktif(int idPenghuni) throws SQLException;
/** Transaksi: cek kamar FOR UPDATE, salin harga, INSERT sewa, UPDATE kamar -> 'terisi'. */
Sewa checkIn(Sewa sewa) throws SQLException;
/** Transaksi: UPDATE sewa -> 'selesai' + tanggal_selesai, UPDATE kamar -> 'kosong' (kecuali ada perbaikan berjalan). */
void checkOut(int idSewa, LocalDate tanggalSelesai) throws SQLException;
```

**Validasi & aturan bisnis**
- Check-in
  - Penghuni dan kamar wajib dipilih (id > 0) dan harus ada di database.
  - **Kamar harus berstatus `kosong`**. Kamar `terisi`/`perbaikan` ditolak dengan pesan jelas.
  - **Penghuni tidak boleh punya sewa `aktif` lain** (satu orang satu kamar).
  - `tanggalMulai` wajib diisi dan tidak boleh di masa depan.
  - `harga_sewa` **disalin dari `tipe_kamar.harga_bulanan`** saat itu dan tidak diinput pengguna.
  - `status = 'aktif'`, `tanggal_selesai = NULL`, `id_pengguna` = petugas yang login.
  - **Transaksi** (tabel `sewa` + `kamar`): di dalam transaksi `SELECT status FROM kamar WHERE id_kamar = ? FOR UPDATE`
    dan periksa ulang `kosong`, supaya dua petugas tidak menyewakan kamar yang sama bersamaan.
    Lalu `INSERT sewa` dan `UPDATE kamar SET status = 'terisi'`.
- Check-out
  - Sewa harus ada dan berstatus `aktif`. Sewa `selesai` tidak bisa di-check-out lagi.
  - `tanggalSelesai` ≥ `tanggal_mulai` dan tidak boleh di masa depan.
  - **Transaksi** (tabel `sewa` + `kamar`): `UPDATE sewa SET status='selesai', tanggal_selesai=?`, lalu
    `UPDATE kamar SET status='kosong'`. **Kecuali** kamar itu masih punya perbaikan berjalan
    (`perbaikan.tanggal_selesai IS NULL` lewat `keluhan` → `sewa` → kamar yang sama). Dalam hal itu
    status kamar tetap `perbaikan`, seperti kasus kamar 204 di data uji.
  - Tagihan yang belum lunas **tidak memblokir** check-out (lihat bagian 5, poin yang perlu disepakati).

### 3.3 Keluhan & Perbaikan (halaman: **Keluhan & Perbaikan**)

**Rancangan tampilan**
- Atas: filter status keluhan (`Semua`, `baru`, `diproses`, `selesai`).
- Tabel keluhan: `No`, `Tanggal Lapor`, `Penghuni`, `Kamar`, `Deskripsi`, `Prioritas`, `Status`.
- Form keluhan: combo `Sewa/Pelapor` (`SewaController.sewaAktif()`), `Tanggal Lapor`, `Deskripsi`,
  combo `Prioritas` (`rendah`/`sedang`/`tinggi`).
- Bawah: tabel perbaikan untuk keluhan terpilih: `Tanggal Mulai`, `Tanggal Selesai`, `Petugas`,
  `Tindakan`, `Biaya`. Tombol `Mulai Perbaikan` dan `Selesaikan`.

**Kelas baru:** `kos.controller.KeluhanController`, `kos.controller.PerbaikanController`,
`kos.dao.impl.KeluhanDaoImpl`, `kos.dao.impl.PerbaikanDaoImpl`
**Tabel:** `keluhan`, `perbaikan`, `sewa`, `kamar`, `penghuni`, `pengguna`
**Field tampilan baru:** di `Keluhan`: `namaPenghuni`, `nomorKamar`. Di `Perbaikan`: `namaPetugas`.

| Method | Dipanggil dari | Keterangan |
|---|---|---|
| `KeluhanController`: `public List<Keluhan> cari(String status) throws ValidasiException, SQLException` | Keluhan & Perbaikan | Urut `tanggal_lapor` terbaru. `"Semua"`/null = semua. |
| `KeluhanController`: `public Keluhan tambah(Keluhan keluhan) throws ValidasiException, SQLException` | Keluhan & Perbaikan | Status selalu `baru`. |
| `KeluhanController`: `public void ubah(Keluhan keluhan) throws ValidasiException, SQLException` | Keluhan & Perbaikan | Hanya deskripsi & prioritas; hanya jika status `baru`. |
| `PerbaikanController`: `public List<Perbaikan> perbaikanUntukKeluhan(int idKeluhan) throws SQLException` | Keluhan & Perbaikan | |
| `PerbaikanController`: `public Perbaikan mulai(int idKeluhan, LocalDate tanggalMulai, String tindakan, int idPengguna) throws ValidasiException, SQLException` | Keluhan & Perbaikan | |
| `PerbaikanController`: `public void selesaikan(int idPerbaikan, LocalDate tanggalSelesai, String tindakan, BigDecimal biaya) throws ValidasiException, SQLException` | Keluhan & Perbaikan | |

**Tambahan DAO:**
```java
// KeluhanDao
List<Keluhan> cariByStatus(String status) throws SQLException;

// PerbaikanDao
List<Perbaikan> findByKeluhan(int idKeluhan) throws SQLException;
boolean adaPerbaikanBerjalan(int idKeluhan) throws SQLException;
/** Transaksi: INSERT perbaikan, keluhan -> 'diproses', kamar -> 'perbaikan'. */
Perbaikan mulai(Perbaikan perbaikan) throws SQLException;
/** Transaksi: UPDATE perbaikan (tanggal_selesai, tindakan, biaya), keluhan -> 'selesai', kamar -> 'terisi'/'kosong'. */
void selesaikan(Perbaikan perbaikan) throws SQLException;
```

**Validasi & aturan bisnis**
- Tambah keluhan
  - Sewa wajib dipilih dan **harus berstatus `aktif`**.
  - `tanggalLapor` tidak boleh di masa depan dan tidak boleh sebelum `sewa.tanggal_mulai`.
  - Deskripsi wajib diisi. Prioritas default `sedang`. Status dipaksa `baru`.
- Ubah keluhan: hanya untuk keluhan berstatus `baru`. Status tidak boleh diubah manual karena
  status ikut proses perbaikan.
- Mulai perbaikan
  - Keluhan harus ada dan **belum `selesai`**.
  - Tidak boleh ada perbaikan lain yang masih berjalan untuk keluhan yang sama.
  - `tanggalMulai` ≥ `keluhan.tanggal_lapor` dan tidak di masa depan.
  - Boleh dilakukan walaupun sewanya sudah `selesai` (contoh kamar 204 di data uji).
  - **Transaksi** (3 tabel): `INSERT perbaikan` (`tanggal_selesai = NULL`, `biaya = 0`),
    `UPDATE keluhan SET status='diproses'`, `UPDATE kamar SET status='perbaikan'`.
- Selesaikan perbaikan
  - Perbaikan harus ada dan **belum selesai**.
  - `tanggalSelesai` ≥ `tanggal_mulai` dan tidak di masa depan. `biaya` ≥ 0 dan wajib diisi.
  - **Transaksi** (3 tabel): update perbaikan, `UPDATE keluhan SET status='selesai'`, lalu status kamar:
    **`terisi` jika kamar masih punya sewa `aktif`, `kosong` jika tidak**. Kalau di kamar yang sama
    masih ada perbaikan lain yang berjalan, kamar tetap `perbaikan`.

### 3.4 Dashboard (halaman: **Dashboard**)

**Tampilan (sudah dibuat front end, `kos.view.DashboardPanel`):** dashboard bertema terang berisi
kartu-kartu putih. Baris atas: jam digital dan kartu angka **Jumlah Kamar**, **Kamar Terisi**, **Tingkat
Hunian** (%), **Tagihan Belum Lunas**, **Tagihan Lunas Bulan Ini** (%), dan **Keluhan Terbuka**. Baris tengah: grafik area pendapatan
6 bulan, batang kamar per status, donat komposisi kamar, batang keluhan per status. Baris bawah: batang
bertumpuk tagihan bulan ini, daftar aktivitas terbaru, kartu **Total Tunggakan** dan **Pendapatan Bulan
Ini**. Data dimuat lewat SwingWorker, tombol Muat Ulang, dan auto-refresh 60 detik.

Selama `DashboardController` belum ada, halaman memakai `kos.view.grafik.SumberDataContoh` (angka
dihitung manual dari data uji). Halaman memanggil interface `kos.view.grafik.SumberDataDashboard`
yang method-nya **sama persis** dengan tabel di bawah, jadi setelah controller selesai front end
cukup mengaktifkan `SumberDataController`.

**Kelas baru:** `kos.controller.DashboardController`, `kos.dao.DashboardDao` + `kos.dao.impl.DashboardDaoImpl`
(tidak memakai `Dao<T, ID>` karena hanya baca).
**Tabel (baca saja):** `kamar`, `sewa`, `tagihan`, `pembayaran`, `keluhan`

| Method (DashboardController) | Isi |
|---|---|
| `public Map<String, Integer> jumlahKamarPerStatus() throws SQLException` | Kunci **selalu lengkap**: `kosong`, `terisi`, `perbaikan` (0 jika tidak ada). |
| `public int jumlahPenghuniAktif() throws SQLException` | Jumlah sewa `aktif`. |
| `public int jumlahTagihanBelumLunas() throws SQLException` | Status `belum_lunas` + `cicil`. |
| `public BigDecimal totalTunggakan() throws SQLException` | Σ(total − dibayar) tagihan yang belum lunas. |
| `public BigDecimal pendapatanBulanIni() throws SQLException` | Σ `pembayaran.jumlah_bayar` dengan `tanggal_bayar` di bulan berjalan. |
| `public int jumlahKeluhanTerbuka() throws SQLException` | Status `baru` + `diproses`. |

Catatan: query tagihan/pembayaran di sini hanya **membaca** tabel milik Yoga, jadi tidak bentrok.
Rumus tunggakan harus sama dengan laporan tunggakan Yoga (bagian 4.5).

#### Tambahan untuk grafik Dashboard (permintaan baru, 22 Desember 2026)

Grafik di Dashboard butuh 5 method lagi di `DashboardController` (dan query-nya di `DashboardDao` /
`DashboardDaoImpl`). Semua **hanya membaca**, tanpa transaksi. Tipe `YearMonth` = `java.time.YearMonth`.

| Method (DashboardController) | Isi & rumus | Tabel |
|---|---|---|
| `public Map<YearMonth, BigDecimal> pendapatanPerBulan(int jumlahBulan) throws SQLException` | Σ `pembayaran.jumlah_bayar` per bulan `tanggal_bayar`, untuk `jumlahBulan` bulan terakhir **termasuk bulan berjalan**. `LinkedHashMap` urut dari bulan **terlama** ke terbaru, dan **selalu berisi `jumlahBulan` kunci**: bulan tanpa pembayaran diisi `BigDecimal.ZERO`. Jika `jumlahBulan` < 1, kembalikan map kosong. | `pembayaran` |
| `public Map<String, Integer> jumlahKeluhanPerStatus() throws SQLException` | `COUNT(*)` keluhan per `status`. Kunci **selalu lengkap** dan berurutan: `baru`, `diproses`, `selesai` (0 jika tidak ada). | `keluhan` |
| `public Map<String, Integer> jumlahTagihanPerStatus(YearMonth periode) throws SQLException` | `COUNT(*)` tagihan dengan `periode = periode.atDay(1)` per `status`. Kunci **selalu lengkap** dan berurutan: `lunas`, `cicil`, `belum_lunas`. | `tagihan` |
| `public double persenTagihanLunas(YearMonth periode) throws SQLException` | `jumlah tagihan lunas ÷ jumlah semua tagihan pada periode itu × 100`. Hitungan berdasarkan **jumlah tagihan**, bukan nominal rupiah. **0** jika periode itu belum ada tagihan (jangan bagi nol). | `tagihan` |
| `public List<Aktivitas> aktivitasTerbaru(int batas) throws SQLException` | Gabungan pembayaran dan keluhan, urut `tanggal` **terbaru dulu** (kalau tanggal sama, urutan bebas), maksimal `batas` baris. | `pembayaran`, `tagihan`, `sewa`, `penghuni`, `kamar`, `keluhan` |

**Model `kos.model.Aktivitas` sudah dibuat front end** (supaya halaman bisa dikompilasi). Field:
`tanggal` (LocalDate), `jenis` (`Aktivitas.JENIS_PEMBAYARAN` / `JENIS_KELUHAN`), `keterangan`
(pembayaran: `pembayaran.keterangan`; keluhan: `keluhan.deskripsi`), `jumlah` (BigDecimal; pembayaran:
`jumlah_bayar`, keluhan: `null`), `namaPenghuni`, `nomorKamar`. Kalau perlu field lain, bilang dulu.

Contoh query (boleh diubah asal hasilnya sama):

```sql
-- pendapatanPerBulan: ? = tanggal 1 bulan paling awal, ? = tanggal 1 bulan SETELAH bulan berjalan.
-- Bulan yang tidak muncul di hasil diisi 0 di Java.
SELECT DATE_FORMAT(tanggal_bayar, '%Y-%m') AS bulan, SUM(jumlah_bayar) AS total
FROM pembayaran
WHERE tanggal_bayar >= ? AND tanggal_bayar < ?
GROUP BY bulan;

-- aktivitasTerbaru
SELECT * FROM (
    SELECT 'pembayaran' AS jenis, b.tanggal_bayar AS tanggal, b.keterangan, b.jumlah_bayar AS jumlah,
           p.nama, k.nomor_kamar
    FROM pembayaran b
    JOIN tagihan t  ON t.id_tagihan  = b.id_tagihan
    JOIN sewa s     ON s.id_sewa     = t.id_sewa
    JOIN penghuni p ON p.id_penghuni = s.id_penghuni
    JOIN kamar k    ON k.id_kamar    = s.id_kamar
    UNION ALL
    SELECT 'keluhan', kl.tanggal_lapor, kl.deskripsi, NULL, p.nama, k.nomor_kamar
    FROM keluhan kl
    JOIN sewa s     ON s.id_sewa     = kl.id_sewa
    JOIN penghuni p ON p.id_penghuni = s.id_penghuni
    JOIN kamar k    ON k.id_kamar    = s.id_kamar
) x
ORDER BY tanggal DESC
LIMIT ?;
```

**Hasil yang diharapkan dengan data uji** (periode Desember 2026). Angka ini juga dipakai
`SumberDataContoh`, jadi Dashboard tidak berubah saat beralih ke data asli:

| Method | Hasil |
|---|---|
| `jumlahKamarPerStatus()` | kosong 4, terisi 7, perbaikan 1 |
| `jumlahPenghuniAktif()` | 7 |
| `jumlahTagihanBelumLunas()` | 8 (Nov: 2 cicil + 1 belum; Des: 1 cicil + 4 belum) |
| `totalTunggakan()` | 8.871.000 |
| `pendapatanBulanIni()` | 3.493.000 |
| `jumlahKeluhanTerbuka()` | 2 |
| `pendapatanPerBulan(6)` | Jul 0, Agu 0, Sep 0, Okt 10.975.000, Nov 8.435.000, Des 3.493.000 |
| `jumlahKeluhanPerStatus()` | baru 1, diproses 1, selesai 2 |
| `jumlahTagihanPerStatus(2026-12)` | lunas 2, cicil 1, belum_lunas 4 |
| `persenTagihanLunas(2026-12)` | 28,57... (2 dari 7) |
| `aktivitasTerbaru(3)` | 4 Des pembayaran Rp600.000 Budi Santoso (201); 4 Des keluhan "Lampu kamar berkedip..." Siti Rahmawati (102); 3 Des pembayaran Rp888.000 Andi Pratama (101). Dua baris 4 Des boleh tertukar. |

### 3.5 Pengguna (halaman: **Pengguna**, admin saja)

**Rancangan tampilan**
- Tabel: `No`, `Username`, `Nama Lengkap`, `Role`, `Aktif`, `Dibuat`.
- Form: `Username`, `Nama Lengkap`, combo `Role` (`admin`/`pengelola`), `Password` (hanya saat tambah),
  tombol `Reset Password`, tombol `Aktifkan/Nonaktifkan`.

**Kelas baru:** `kos.controller.PenggunaController`. `PenggunaDaoImpl` **sudah ada**
(`findAll`, `findById`, `insert`, `update`, `findByUsernameAndPassword`).
**Tabel:** `pengguna`

| Method (PenggunaController) | Keterangan |
|---|---|
| `public List<Pengguna> semuaPengguna() throws SQLException` | Sudah bisa dari `findAll()`. |
| `public Pengguna tambah(Pengguna pengguna, char[] password) throws ValidasiException, SQLException` | Password di-hash di controller (`HashUtil.sha256`), lalu array dikosongkan di `finally`. |
| `public void ubah(Pengguna pengguna) throws ValidasiException, SQLException` | Username, nama, role. **Tidak** mengubah password. |
| `public void resetPassword(int idPengguna, char[] passwordBaru) throws ValidasiException, SQLException` | |
| `public void setAktif(int idPengguna, boolean aktif, Pengguna pelaku) throws ValidasiException, SQLException` | |

**Tambahan di `PenggunaDao`:**
```java
boolean isUsernameDipakai(String username, int kecualiIdPengguna) throws SQLException;
int jumlahAdminAktif() throws SQLException;
```

**Validasi & aturan bisnis**
- **Username tidak boleh dobel** (UNIQUE), maksimal 50 karakter.
- Password minimal 6 karakter (tambah dan reset).
- `ubah`: `SQL_UPDATE` di `PenggunaDaoImpl` ikut menulis `password_hash`. Jadi controller **wajib**
  mengambil data lama (`findById`) dan menyalin hash lama ke objek sebelum `update`, supaya password
  tidak hilang.
- `setAktif`: pelaku **tidak boleh menonaktifkan akunnya sendiri**, dan **admin aktif terakhir tidak
  boleh dinonaktifkan atau diturunkan ke `pengelola`** (cek `jumlahAdminAktif()`; berlaku juga di `ubah`).
- Semua method yang mengubah data hanya untuk admin. Menu sudah disembunyikan di `MainMenu`, tapi
  controller sebaiknya tetap mengecek `pelaku.isAdmin()` di `setAktif`.

---

## 4. Tugas Yoga

Area: Kamar & Tipe Kamar, Tagihan, Pembayaran, Laporan.

### 4.1 Kamar (halaman: **Data Kamar**)

`KamarController` dan `KamarDaoImpl` **sudah ada dan berfungsi**:
`semuaKamar()`, `cari(String, String)`, `tambah(Kamar)`, `ubah(Kamar)`. **Jangan ganti nama method ini**
karena `KamarPanel` sudah memanggil `cari`, dan form tambah/ubah akan memanggil `tambah`/`ubah`.
`cari(null, "kosong")` juga akan dipakai sebagai combo kamar di halaman Sewa.

Aturan yang sudah dijamin: nomor kamar tidak dobel, kamar baru selalu `kosong`, status `terisi` tidak
bisa diatur manual, dan status kamar dengan sewa aktif tidak bisa diubah.

**Yang perlu ditambahkan:**
- `KamarDao`: `boolean punyaPerbaikanBerjalan(int idKamar) throws SQLException`
  (join `perbaikan` → `keluhan` → `sewa`, `tanggal_selesai IS NULL`).
- Di `KamarController.ubah`: tolak perubahan status dari `perbaikan` ke `kosong` jika masih ada
  perbaikan berjalan. Pesan: *"Kamar masih dalam perbaikan; selesaikan perbaikannya dulu."*
  Tanpa aturan ini, status kamar bisa tidak sesuai dengan data perbaikan milik Danny.

### 4.2 Tipe Kamar (halaman: **Tipe Kamar**, admin; juga combo di form **Data Kamar**)

**Rancangan tampilan**
- Tabel: `No`, `Nama Tipe`, `Harga Bulanan`, `Fasilitas`.
- Form: `Nama Tipe`, `Harga Bulanan`, `Fasilitas` (textarea).

**Kelas baru:** `kos.controller.TipeKamarController`, `kos.dao.impl.TipeKamarDaoImpl`
**Tabel:** `tipe_kamar`

| Method (TipeKamarController) | Dipanggil dari |
|---|---|
| `public List<TipeKamar> semuaTipe() throws SQLException` | Tipe Kamar, combo Tipe di form Data Kamar |
| `public TipeKamar tambah(TipeKamar tipe) throws ValidasiException, SQLException` | Tipe Kamar |
| `public void ubah(TipeKamar tipe) throws ValidasiException, SQLException` | Tipe Kamar |

**Tambahan di `TipeKamarDao`:**
```java
boolean isNamaDipakai(String namaTipe, int kecualiIdTipe) throws SQLException;
```

**Validasi & aturan bisnis**
- Nama wajib diisi, maksimal 50 karakter, dan **tidak boleh dobel** (UNIQUE `nama_tipe`).
- Harga bulanan wajib diisi dan **> 0** (database hanya menolak < 0; harga 0 tidak masuk akal).
- Mengubah harga **tidak** mengubah `sewa.harga_sewa` yang sudah ada. Ini memang disengaja karena
  harga disalin saat check-in. Jangan buat query yang mengubah tabel sewa.
- `semuaTipe()` urut nama. `TipeKamar.toString()` dipakai sebagai teks combo, jadi pastikan isinya nama tipe.

### 4.3 Tagihan (halaman: **Tagihan**)

**Rancangan tampilan**
- Filter: combo `Bulan`, spinner `Tahun`, combo status (`Semua`, `belum_lunas`, `cicil`, `lunas`).
- Tabel: `No`, `No Tagihan`, `Penghuni`, `Kamar`, `Periode`, `Jatuh Tempo`, `Total`, `Dibayar`, `Sisa`, `Status`.
- Tabel detail (tagihan terpilih): `Jenis`, `Keterangan`, `Jumlah`.
- Form terbitkan: combo `Sewa` (`SewaController.sewaAktif()`, **method milik Danny**), `Periode`
  (bulan + tahun), `Jatuh Tempo` (default tanggal 10 bulan periode), lalu daftar biaya tambahan
  (jenis `listrik`/`air`/`laundry`/`lainnya`, keterangan, banyak, tarif).
- Tombol `Terbitkan Semua` (untuk satu periode) dan `Terapkan Denda`.

**Kelas baru:** `kos.controller.TagihanController`, `kos.dao.impl.TagihanDaoImpl`, `kos.dao.impl.DetailTagihanDaoImpl`
**Tabel:** `tagihan`, `detail_tagihan`, `sewa`, `penghuni`, `kamar`, `pembayaran`
**Field tampilan baru di model `Tagihan`:** `namaPenghuni` (String), `nomorKamar` (String),
`totalDibayar` (BigDecimal, default 0), dan method `public BigDecimal getSisa()` (= total − totalDibayar).

| Method (TagihanController) | Dipanggil dari | Keterangan |
|---|---|---|
| `public List<Tagihan> cari(int tahun, int bulan, String status) throws ValidasiException, SQLException` | Tagihan | `bulan` 1–12; `bulan = 0` = semua bulan di tahun itu. Status `"Semua"`/null = semua. Isi `totalDibayar`. |
| `public List<Tagihan> tagihanBelumLunas() throws SQLException` | Pembayaran (combo tagihan) | Status `belum_lunas`/`cicil`, berisi nama, kamar, dan sisa. |
| `public List<DetailTagihan> detailTagihan(int idTagihan) throws SQLException` | Tagihan | |
| `public Tagihan terbitkan(int idSewa, LocalDate periode, LocalDate jatuhTempo, List<BiayaTambahan> biayaTambahan) throws ValidasiException, SQLException` | Tagihan | `biayaTambahan` boleh list kosong. |
| `public int terbitkanSemua(LocalDate periode, LocalDate jatuhTempo) throws ValidasiException, SQLException` | Tagihan | Untuk semua sewa aktif yang belum punya tagihan periode itu; hanya baris sewa. Mengembalikan jumlah tagihan yang dibuat. |
| `public int terapkanDenda(LocalDate tanggalAcuan) throws SQLException` | Tagihan | Mengembalikan jumlah tagihan yang kena denda. |

**Tambahan DAO:**
```java
// TagihanDao
List<Tagihan> cari(int tahun, int bulan, String status) throws SQLException;
List<Tagihan> findBelumLunas() throws SQLException;
boolean adaTagihan(int idSewa, LocalDate periode) throws SQLException;
/** Transaksi: buat no_tagihan, INSERT header (total 0), INSERT semua detail, UPDATE total = SUM(detail). */
Tagihan insertDenganDetail(Tagihan tagihan, List<DetailTagihan> detail) throws SQLException;
/** Transaksi per tagihan: INSERT detail 'denda', hitung ulang total & status. */
int tambahDendaJatuhTempo(LocalDate tanggalAcuan, BigDecimal nominalDenda) throws SQLException;

// DetailTagihanDao
List<DetailTagihan> findByTagihan(int idTagihan) throws SQLException;
```

**Validasi & aturan bisnis**
- Sewa harus ada dan **berstatus `aktif`**.
- `periode` dinormalkan ke **tanggal 1** (`periode.withDayOfMonth(1)`). Ada CHECK di DB.
- Periode tidak boleh sebelum bulan `sewa.tanggal_mulai`.
- **Satu sewa satu tagihan per periode** → cek `adaTagihan(idSewa, periode)` dulu. UNIQUE
  `(id_sewa, periode)` hanya jadi pengaman terakhir.
- `tanggal_terbit` = hari ini; `jatuhTempo` ≥ `tanggal_terbit`.
- `no_tagihan` format `TGH-YYYYMM-0001`, nomor urut mulai lagi tiap bulan periode. Ambil nomor
  terbesar untuk prefix itu **di dalam transaksi yang sama** lalu tambah 1.
- Isi detail **memakai polimorfisme model yang sudah ada**:
  `new BiayaSewa("Sewa kamar " + nomorKamar, sewa.getHargaSewa(), jatuhTempo)` ditambah setiap `BiayaTambahan`,
  lalu `toDetailTagihan()` untuk setiap item dan `Biaya.totalDari(list)` untuk total.
  Baris `sewa` **harus sama** dengan `sewa.harga_sewa`, bukan harga tipe kamar saat ini.
- `tagihan.total` **wajib = SUM(detail_tagihan.jumlah)** setiap kali detail berubah.
- **Transaksi** untuk header + detail. Kalau satu detail gagal, header juga batal.
- Denda: untuk tagihan dengan `jatuh_tempo < tanggalAcuan`, status ≠ `lunas`, dan **belum punya baris
  `denda`**. Tambahkan satu baris `jenis='denda'` sebesar `Dendaable.DENDA_TETAP` (Rp50.000), hitung ulang
  `total`, lalu hitung ulang status dengan `Tagihan.tentukanStatus(totalDibayar)`. Jangan sampai denda
  dobel kalau tombol diklik dua kali.

### 4.4 Pembayaran (halaman: **Pembayaran**)

**Rancangan tampilan**
- Filter: tanggal dari – sampai.
- Tabel: `No`, `No Pembayaran`, `No Tagihan`, `Tanggal`, `Jumlah`, `Metode`, `Petugas`, `Keterangan`.
- Form: combo `Tagihan` (`TagihanController.tagihanBelumLunas()`), label `Sisa` (`sisaTagihan`),
  `Tanggal Bayar`, `Jumlah`, combo `Metode` (`tunai`/`transfer`), `Keterangan`.

**Kelas baru:** `kos.controller.PembayaranController`, `kos.dao.impl.PembayaranDaoImpl`
**Tabel:** `pembayaran`, `tagihan`, `pengguna`
**Field tampilan baru di model `Pembayaran`:** `noTagihan` (String), `namaPetugas` (String)

| Method (PembayaranController) | Dipanggil dari | Keterangan |
|---|---|---|
| `public List<Pembayaran> cari(LocalDate dari, LocalDate sampai) throws ValidasiException, SQLException` | Pembayaran | null = tanpa batas; `dari` > `sampai` → ValidasiException. |
| `public List<Pembayaran> riwayatTagihan(int idTagihan) throws SQLException` | Pembayaran, Tagihan | |
| `public BigDecimal sisaTagihan(int idTagihan) throws ValidasiException, SQLException` | Pembayaran | total − SUM(jumlah_bayar). |
| `public Pembayaran bayar(Pembayaran pembayaran) throws ValidasiException, SQLException` | Pembayaran | View mengisi `idTagihan`, `idPengguna`, `tanggalBayar`, `jumlahBayar`, `metode`, `keterangan`. `noPembayaran` dibuat backend. |

**Tambahan di `PembayaranDao`:**
```java
List<Pembayaran> cari(LocalDate dari, LocalDate sampai) throws SQLException;
List<Pembayaran> findByTagihan(int idTagihan) throws SQLException;
BigDecimal totalDibayar(int idTagihan) throws SQLException;
/** Transaksi: lock tagihan FOR UPDATE, cek sisa, buat no_pembayaran, INSERT, UPDATE tagihan.status. */
Pembayaran insertDanPerbaruiStatus(Pembayaran pembayaran) throws SQLException;
```

**Validasi & aturan bisnis**
- Tagihan harus ada dan **belum `lunas`**.
- `jumlahBayar` > 0 (sudah dicek setter) dan **tidak boleh melebihi sisa tagihan**.
- `tanggalBayar` tidak di masa depan dan tidak sebelum `tagihan.tanggal_terbit`.
- Metode hanya `tunai`/`transfer`. Keterangan maksimal 255 karakter.
- `no_pembayaran` format `BYR-YYYYMMDD-0001` sesuai `tanggal_bayar`, nomor urut mulai lagi tiap hari.
  Dibuat di dalam transaksi.
- **Transaksi** (tabel `pembayaran` + `tagihan`): `SELECT ... FROM tagihan WHERE id_tagihan = ? FOR UPDATE`,
  periksa ulang sisa, `INSERT pembayaran`, hitung `SUM(jumlah_bayar)`, lalu
  `UPDATE tagihan SET status = ?` dengan nilai dari **`Tagihan.tentukanStatus(totalDibayar)`** (sudah ada di model).
- Pembayaran tidak bisa diubah atau dihapus karena ini catatan kas.

### 4.5 Laporan (halaman: **Laporan**)

**Rancangan tampilan:** dua tab.
- *Tunggakan*: pilih bulan + tahun. Tabel: `No Tagihan`, `Penghuni`, `Kamar`, `Jatuh Tempo`, `Total`,
  `Dibayar`, `Sisa`, `Status`, dan total sisa di bawah.
- *Pendapatan*: tanggal dari – sampai. Tabel: `Tipe Kamar`, `Jumlah Transaksi`, `Pendapatan`, dan total di bawah.

**Kelas baru:** `kos.controller.LaporanController`, `kos.dao.LaporanDao` + `kos.dao.impl.LaporanDaoImpl`,
dan dua kelas baris di paket **`kos.report`** (paketnya sudah ada, masih kosong):
- `kos.report.BarisTunggakan`: `noTagihan` (String), `namaPenghuni` (String), `nomorKamar` (String),
  `jatuhTempo` (LocalDate), `total`, `dibayar`, `sisa` (BigDecimal), `status` (String).
- `kos.report.BarisPendapatan`: `namaTipe` (String), `jumlahTransaksi` (int), `pendapatan` (BigDecimal).

**Tabel:** `tagihan`, `sewa`, `penghuni`, `kamar`, `pembayaran`, `tipe_kamar`

| Method (LaporanController) | Keterangan |
|---|---|
| `public List<BarisTunggakan> laporanTunggakan(int tahun, int bulan) throws ValidasiException, SQLException` | Query 5.1 di `PENJELASAN_DB.md`. Urut sisa terbesar. |
| `public List<BarisPendapatan> laporanPendapatan(LocalDate dari, LocalDate sampai) throws ValidasiException, SQLException` | Query 5.2 di `PENJELASAN_DB.md`. Tipe tanpa pendapatan tetap tampil 0. |

**Validasi & aturan bisnis**
- `bulan` 1–12, `tahun` masuk akal (misalnya 2000–2100).
- `dari` dan `sampai` wajib diisi dan `dari` ≤ `sampai`.
- Pendapatan dihitung dari **uang diterima** (`pembayaran.tanggal_bayar`), bukan dari tagihan terbit.
- Tunggakan memakai `LEFT JOIN pembayaran` supaya tagihan tanpa pembayaran tetap muncul.
- Hasil uji yang harus sama: tunggakan Nov 2026 → 3 baris (0004, 0007, 0002); pendapatan
  1–30 Nov 2026 → Deluxe 4.035.000, VIP 3.010.000, Standar 1.390.000.

---

## 5. Ketergantungan antar orang & hal yang perlu disepakati

**Ketergantungan**
- Halaman **Tagihan** (Yoga) memakai `SewaController.sewaAktif()` milik **Danny**.
- Halaman **Sewa** (Danny) memakai `KamarController.cari(null, "kosong")` milik **Yoga**; method ini sudah ada.
- Check-out dan perbaikan (Danny) mengubah `kamar.status` lewat SQL di DAO Danny sendiri, di dalam transaksi.
  Aturan status kamar harus sama dengan `KamarController` (Yoga): `terisi` hanya karena sewa aktif,
  `perbaikan` hanya karena perbaikan berjalan.
- Dashboard (Danny) dan Laporan (Yoga) sama-sama menghitung tunggakan, jadi rumusnya harus sama.

**Perlu disepakati di grup (sementara dipakai pilihan yang ditulis)**
1. Check-out saat tagihan belum lunas: **diizinkan**; front end akan menampilkan peringatan dari
   `TagihanController.cari(...)`. Kalau tim mau memblokir, Danny perlu akses tunggakan per sewa.
2. Jatuh tempo default tanggal 10 setiap bulan, sesuai data uji.
3. Denda tetap Rp50.000 sekali per tagihan (`Dendaable.DENDA_TETAP`).

---

## 6. Pesan WhatsApp siap kirim

### Untuk Danny

```
Halo Danny! Aku udah cek semua halaman front end. Ini tugas backend kamu sekarang ya. Detail lengkapnya (signature, validasi, tabel) ada di dokumen/PERMINTAAN_BACKEND.md bagian 3.

1. Penghuni: PenghuniController + PenghuniDaoImpl
   semuaPenghuni, cari, penghuniTanpaSewaAktif, tambah, ubah
   (NIK & email gak boleh dobel)
2. Sewa: SewaController + SewaDaoImpl
   cari, sewaAktif, checkIn, checkOut
   (checkIn & checkOut WAJIB transaksi, ubah status kamar juga; kamar dicek FOR UPDATE)
   Catatan: sewaAktif() juga dipakai halaman Tagihan punya Yoga, jadi tolong duluin ya
3. Keluhan & Perbaikan: KeluhanController (cari, tambah, ubah) + PerbaikanController (perbaikanUntukKeluhan, mulai, selesaikan)
   (mulai/selesaikan = transaksi 3 tabel: perbaikan, keluhan, kamar)
4. Dashboard: DashboardController + DashboardDao/Impl (6 method angka ringkasan)
   + 5 method tambahan buat grafik: pendapatanPerBulan, jumlahKeluhanPerStatus,
   jumlahTagihanPerStatus, persenTagihanLunas, aktivitasTerbaru
   (halaman Dashboard udah jadi pakai data contoh; model Aktivitas udah aku buat.
   Angka hasil yang diharapkan dari data uji ada di dokumen bagian 3.4)
5. Pengguna: PenggunaController (semuaPengguna, tambah, ubah, resetPassword, setAktif)
   DAO-nya udah ada, tinggal tambah isUsernameDipakai & jumlahAdminAktif
   Hati-hati: update() ikut nulis password_hash, jadi salin hash lama dulu sebelum ubah

Tambahan field di model: Sewa (namaPenghuni, nomorKamar), Keluhan (namaPenghuni, nomorKamar), Perbaikan (namaPetugas)

Pengingat:
- Kerja di branch kamu sendiri (danny), nanti merge ke dev. Jangan langsung ke main
- Minimal 10 commit dari akun GitHub kamu sendiri
- Nama method, parameter, dan tipe kembalian HARUS sama persis kayak di dokumen, soalnya halamanku langsung manggil itu. Kalau mau ganti, bilang dulu di grup
Makasih ya!
```

### Untuk Yoga

```
Halo Yoga! Aku udah cek semua halaman front end. Ini tugas backend kamu sekarang ya. Detail lengkapnya (signature, validasi, tabel) ada di dokumen/PERMINTAAN_BACKEND.md bagian 4.

1. Kamar: KamarController udah jalan, JANGAN ganti nama method (cari, tambah, ubah).
   Tambah punyaPerbaikanBerjalan di KamarDao, terus di ubah() tolak status perbaikan -> kosong kalau perbaikannya belum selesai
2. Tipe Kamar: TipeKamarController + TipeKamarDaoImpl
   semuaTipe, tambah, ubah (nama gak boleh dobel, harga > 0)
   semuaTipe() dipakai combo di form kamar, jadi tolong duluin ya
3. Tagihan: TagihanController + TagihanDaoImpl + DetailTagihanDaoImpl
   cari, tagihanBelumLunas, detailTagihan, terbitkan, terbitkanSemua, terapkanDenda
   (header+detail WAJIB transaksi, total = SUM detail, 1 sewa 1 tagihan per periode, pakai BiayaSewa/BiayaTambahan yang udah ada)
   Combo sewa ambil dari SewaController.sewaAktif() punya Danny
4. Pembayaran: PembayaranController + PembayaranDaoImpl
   cari, riwayatTagihan, sisaTagihan, bayar
   (bayar = transaksi + FOR UPDATE, gak boleh lebih dari sisa, status pakai Tagihan.tentukanStatus)
5. Laporan: LaporanController + LaporanDao/Impl
   laporanTunggakan, laporanPendapatan + kelas BarisTunggakan & BarisPendapatan di paket kos.report
   (query udah ada di database/PENJELASAN_DB.md bagian 5)

Tambahan field di model: Tagihan (namaPenghuni, nomorKamar, totalDibayar, getSisa()), Pembayaran (noTagihan, namaPetugas)

Pengingat:
- Kerja di branch kamu sendiri, nanti merge ke dev. Jangan langsung ke main
- Minimal 10 commit dari akun GitHub kamu sendiri
- Nama method, parameter, dan tipe kembalian HARUS sama persis kayak di dokumen, soalnya halamanku langsung manggil itu. Kalau mau ganti, bilang dulu di grup
Makasih ya!
```

---

## 7. Perbedaan kode backend dengan dokumen ini (29 Desember 2026)

Dicatat saat halaman Data Kamar, Tipe Kamar, Penghuni, Sewa, Tagihan, Pembayaran, dan Laporan
disambungkan ke controller di branch `dev`. Yang dibandingkan hanya controller untuk halaman itu. **Kode backend tidak diubah**; view yang menyesuaikan.

### Sewa (Danny)

| No | Di dokumen (3.2) | Di kode sekarang | Penyesuaian di view |
|---|---|---|---|
| 1 | `checkIn` mengembalikan `Sewa` | `void` | Tabel dimuat ulang setelah berhasil; objek sewa baru tidak dipakai. |
| 2 | `cari`: status `"Semua"`/null = semua, status lain ditolak dengan `ValidasiException` | Hanya null/kosong yang berarti semua. `"Semua"` dicari apa adanya sehingga hasilnya kosong. Status tidak divalidasi. | `SewaPanel` mengubah `"Semua"` menjadi `null`. |
| 3 | Pelanggaran aturan → `ValidasiException` | `IllegalArgumentException` (controller) dan `IllegalStateException` (DAO), misalnya "Kamar tidak kosong" | `SewaPanel.aturanSewa` mengubah `IllegalStateException` menjadi `ValidasiException` dengan pesan yang sama. |
| 4 | `tanggalMulai` dan `tanggalSelesai` tidak boleh di masa depan | **Belum dicek** | Dicek di form (`SewaPanel.ambilTanggal`). Sebaiknya tetap ditambahkan di controller. |
| 5 | `SewaDao.checkIn(Sewa)` | `checkIn(int, int, LocalDate, int)` | Tidak berpengaruh ke view. |
| 6 | Konstruktor kedua menerima interface DAO | Tidak ada | Tidak berpengaruh ke view. |

### Penghuni (Danny)

| No | Di dokumen (3.1) | Di kode sekarang | Penyesuaian di view |
|---|---|---|---|
| 1 | `cari` pada nama, NIK, no HP | Juga mencari di `email` | Tidak ada; hasil bisa sedikit lebih banyak. |
| 2 | (tidak disebut) | Panjang `nama` (100), `email` (100), `alamat_asal` (255) tidak dicek, sehingga yang muncul pesan SQL | Dicek di form (`PenghuniPanel.batasi`). |

### Kamar dan Tipe Kamar (Yoga)

| No | Di dokumen (4.1, 4.2) | Di kode sekarang | Penyesuaian di view |
|---|---|---|---|
| 1 | Tolak perubahan `perbaikan` → `kosong` jika perbaikan masih berjalan | Semua perubahan status ditolak selama ada perbaikan berjalan | Tidak ada; pesan controller ditampilkan apa adanya. |
| 2 | Kamar baru selalu `kosong` | Sesuai: `tambah` mengabaikan status yang dikirim | Combo Status di form **Tambah** dikunci di `kosong`. |
| 3 | (tidak disebut) | Batas atas harga `DECIMAL(12,2)` tidak dicek | Dicek di form (`TipeKamarPanel.bacaHarga`). |

### Tagihan, Pembayaran, dan Laporan (Yoga)

Signature semua method **sesuai dokumen** (4.3 sampai 4.5), dan hasil uji laporan di 4.5 cocok. Catatan perilaku:

| No | Di dokumen | Di kode sekarang | Penyesuaian di view |
|---|---|---|---|
| 1 | `jatuhTempo` ≥ tanggal terbit (hari ini), default tanggal 10 | Sesuai. Akibatnya, setelah tanggal 10, jatuh tempo default bulan berjalan pasti ditolak. | Form Terbitkan memilih **bulan depan** sebagai periode awal jika tanggal 10 sudah lewat. Periode bulan ini tetap bisa dipilih asal jatuh temponya diubah. |
| 2 | Biaya tambahan: banyak × tarif | `BiayaTambahan` juga punya konstruktor nominal tetap | Form hanya meminta **Jumlah** (nominal), sesuai permintaan front end terbaru. |
| 3 | `terbitkanSemua` mengembalikan jumlah tagihan yang dibuat | Sesuai, tetapi sewa yang gagal validasi dilewati tanpa keterangan | Jika hasilnya 0, pesan menjelaskan kemungkinan penyebabnya. |
| 4 | (tidak disebut) | `cari` juga menerima `tahun = 0` (semua tahun) | Tidak dipakai; filter tahun selalu terisi. |
| 5 | (tidak disebut) | Ada `LaporanController.totalSisa` dan `totalPendapatan` | Dipakai untuk baris total di layar dan di hasil cetak. |
