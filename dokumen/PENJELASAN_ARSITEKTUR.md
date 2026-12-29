# Penjelasan Arsitektur Aplikasi Kos "Kosan Italic"

Dokumen ini menjelaskan kerangka aplikasi supaya bisa dipresentasikan sendiri:
bagaimana kode disusun (MVC + DAO), fungsi tiap paket dan kelas, letak konsep OOP,
dan alur login dari klik tombol sampai query ke database.

Teknologi: **Java Swing** (tampilan), **MySQL** di Laragon (database), dan **MySQL Connector/J**
(driver JDBC). Tidak ada library lain dan tidak memakai Maven/Gradle.

---

## 1. Gambaran besar: MVC + DAO

Kode dipisah menjadi lapisan. Setiap lapisan punya satu tugas dan hanya berbicara
dengan lapisan di sebelahnya.

```
   ┌──────────────┐  1. aksi pengguna (klik / Enter)
   │     VIEW     │  LoginForm, MainMenu, KamarPanel
   │ (kos.view)   │  - hanya tampilan & event, TANPA SQL
   └──────┬───────┘
          │ 2. panggil method controller (di SwingWorker, bukan di EDT)
          ▼
   ┌──────────────┐
   │  CONTROLLER  │  AuthController, KamarController
   │(kos.controller)│ - aturan bisnis & validasi, TANPA SQL
   └──────┬───────┘
          │ 3. panggil interface DAO
          ▼
   ┌──────────────┐
   │     DAO      │  PenggunaDao → PenggunaDaoImpl, KamarDao → KamarDaoImpl
   │  (kos.dao)   │  - SATU-SATUNYA tempat SQL (PreparedStatement)
   └──────┬───────┘
          │ 4. JDBC lewat Koneksi.getConnection()
          ▼
   ┌──────────────┐
   │   DATABASE   │  MySQL kos_db (Laragon)
   └──────┬───────┘
          │ 5. ResultSet diubah DAO menjadi objek
          ▼
   ┌──────────────┐
   │    MODEL     │  Pengguna, Kamar, Tagihan, ...
   │ (kos.model)  │  - data + validasi di setter
   └──────┬───────┘
          │ 6. objek model dikembalikan: DAO → Controller → View
          ▼
   ┌──────────────┐
   │     VIEW     │  done() di EDT: tampilkan hasil / pesan error
   └──────────────┘
```

Singkatnya: **View → Controller → DAO → DB → Model → View**.

**Alasan dipisah seperti ini:**
- *View* bisa diganti (misalnya desain ulang form) tanpa menyentuh SQL.
- Aturan bisnis cukup ditulis sekali di *Controller* dan dipakai semua form.
- SQL terkumpul di *DAO*. Kalau nama tabel/kolom berubah, cukup DAO yang diubah.
- *Model* menjamin data yang beredar di aplikasi selalu valid.

**Mengapa memakai SwingWorker?** Swing hanya punya satu thread untuk menggambar
tampilan, yaitu **EDT** (*Event Dispatch Thread*). Kalau query database dijalankan
di EDT, jendela akan "hang" selama query berjalan. Karena itu akses data dijalankan di
`doInBackground()` (thread latar), lalu hasilnya ditampilkan di `done()`, yang otomatis
berjalan kembali di EDT.

---

## 2. Struktur folder

```
PP2_2026_Tubes_Kos_Italic/
├── config/
│   ├── db.properties.example   contoh konfigurasi (di-commit)
│   └── db.properties           konfigurasi lokal (TIDAK di-commit, ada di .gitignore)
├── database/
│   ├── schema.sql              CREATE DATABASE + CREATE TABLE + constraint
│   ├── data_uji.sql            INSERT data uji saja
│   └── PENJELASAN_DB.md        penjelasan desain database + ERD
├── dist/                       hasil build: KosanItalic.jar + lib/
├── dokumen/                    dokumen ini
└── source/                     proyek VS Code "No build tools"
    ├── .vscode/settings.json   sourcePaths=src, outputPath=bin, referencedLibraries=lib/**/*.jar
    ├── build.bat               compile + buat jar
    ├── lib/                    mysql-connector-j-9.5.0.jar
    ├── bin/                    hasil compile (di-ignore)
    └── src/kos/...             kode sumber
```

---

## 3. Fungsi tiap paket dan kelas

### `kos` (paket dasar)
| Kelas | Fungsi |
|---|---|
| `Main` | Titik masuk aplikasi. Memasang tema Nimbus, lalu membuka `LoginForm` di EDT lewat `SwingUtilities.invokeLater`. |

### `kos.model`: data (entitas)
Satu kelas mewakili satu tabel. Semua field `private` dan hanya bisa diubah lewat setter
yang memvalidasi nilainya.

| Kelas | Tabel / peran |
|---|---|
| `Pengguna` | Tabel `pengguna`. Konstanta role, `isAdmin()`, setter memeriksa hash 64 karakter hex. |
| `TipeKamar` | Tabel `tipe_kamar`. Harga tidak boleh negatif. |
| `Kamar` | Tabel `kamar`. Status hanya `kosong`/`terisi`/`perbaikan`, lantai ≥ 1. Field `namaTipe` diisi dari JOIN. |
| `Penghuni` | Tabel `penghuni`. NIK harus 16 digit, format email dan no HP dicek. |
| `Sewa` | Tabel `sewa`. Tanggal selesai tidak boleh sebelum tanggal mulai. |
| `Tagihan` | Tabel `tagihan` (header). Periode harus tanggal 1, format `TGH-YYYYMM-0001`, `tentukanStatus()` menghasilkan lunas/cicil/belum_lunas. |
| `DetailTagihan` | Tabel `detail_tagihan`. Jenis harus salah satu dari enum di database. |
| `Pembayaran` | Tabel `pembayaran`. Jumlah harus > 0, format `BYR-YYYYMMDD-0001`. |
| `Keluhan` | Tabel `keluhan`. Prioritas & status divalidasi. |
| `Perbaikan` | Tabel `perbaikan`. `isSelesai()` bernilai true jika tanggal selesai terisi. |
| `Biaya` | **Abstract class**: konsep umum biaya dalam tagihan; method abstrak `hitungJumlah()` dan `getJenis()`. |
| `BiayaSewa` | Turunan `Biaya` untuk sewa kamar; juga meng-implement `Dendaable`. |
| `BiayaTambahan` | Turunan `Biaya` untuk listrik/air/laundry/lainnya: banyak × tarif. |
| `Dendaable` | **Interface** untuk sesuatu yang bisa kena denda: `hitungDenda(tanggal)`. |

### `kos.dao`: kontrak akses data
| Kelas | Fungsi |
|---|---|
| `Dao<T, ID>` | Interface generik: `findAll`, `findById`, `insert`, `update`. |
| `PenggunaDao` | + `findByUsernameAndPassword(username, hash)`. |
| `KamarDao` | + `cariByNomorAtauStatus`, `isNomorDipakai`, `punyaSewaAktif`. |
| `TipeKamarDao`, `PenghuniDao`, `SewaDao`, `TagihanDao`, `DetailTagihanDao`, `PembayaranDao`, `KeluhanDao`, `PerbaikanDao` | Sudah ada interface-nya, implementasinya menyusul. |

### `kos.dao.impl`: implementasi JDBC
| Kelas | Fungsi |
|---|---|
| `PenggunaDaoImpl` | Query tabel `pengguna`, termasuk login. |
| `KamarDaoImpl` | Query tabel `kamar` (JOIN `tipe_kamar`), pencarian, cek nomor dobel, cek sewa aktif. |

Semua query memakai **PreparedStatement** dengan tanda `?`. Nilai dari pengguna tidak
pernah ditempel langsung ke string SQL, sehingga aman dari *SQL injection*. Koneksi,
statement, dan ResultSet ditutup otomatis dengan *try-with-resources*.

### `kos.controller`: aturan bisnis
| Kelas | Fungsi |
|---|---|
| `AuthController` | Login: cek input kosong, hash password (SHA-256), panggil DAO, tolak akun nonaktif, hapus password dari memori. |
| `KamarController` | Data kamar: pencarian, tambah (nomor tidak boleh dobel, kamar baru selalu `kosong`), ubah (status `terisi` hanya lewat proses Sewa, kamar dengan sewa aktif tidak boleh diubah statusnya). |
| `ValidasiException` | Exception untuk pelanggaran aturan; pesannya aman untuk langsung ditampilkan ke pengguna. |

Controller menerima DAO lewat konstruktor (`new KamarController(kamarDao)`). Konstruktor
tanpa parameter memakai implementasi JDBC. Karena itu controller bergantung pada
**interface**, bukan pada kelas implementasi.

### `kos.view`: tampilan Swing (ditulis manual, tanpa GUI builder)
| Kelas | Fungsi |
|---|---|
| `LoginForm` | JFrame login: username, password, tombol Masuk (Enter juga bisa). |
| `MainMenu` | JFrame utama: sidebar menu di kiri dan isi halaman di kanan (CardLayout). Menu **Tipe Kamar** dan **Pengguna** hanya tampil untuk admin. |
| `KamarPanel` | Halaman Data Kamar: tabel kamar + filter nomor/status. Ini contoh pola View → Controller → SwingWorker. |
| `Pesan` | Helper dialog: membuka `ExecutionException` dari SwingWorker lalu menampilkan pesan sesuai jenis error. |
| `DashboardPanel` | Halaman Dashboard bertema terang (kartu putih di latar abu-abu muda): jam, kartu angka, dan grafik. Data dimuat lewat SwingWorker saat dibuka, tombol **Muat Ulang**, dan otomatis setiap 60 detik (`javax.swing.Timer`, dihentikan saat logout). |

### `kos.view.grafik`: komponen grafik buatan sendiri (tanpa library chart)
Semua digambar manual dengan `Graphics2D` di `paintComponent` (antialiasing aktif), menerima data
lewat `setData(...)` lalu `repaint()`, menyesuaikan ukuran saat jendela di-resize, dan menampilkan
"Belum ada data" jika datanya kosong.

| Kelas | Fungsi |
|---|---|
| `KomponenGrafik` | Kelas induk abstrak (Template Method): mengurus antialiasing, ukuran area, dan pesan "Belum ada data". Anak cukup mengisi `isKosong()` dan `gambar(...)`. |
| `PanelKartu` | Wadah kartu putih bersudut membulat dengan border tipis, bayangan halus, dan judul (punya judul pendek untuk kartu sempit). |
| `KartuAngka`, `JamDigital` | Angka besar + keterangan; jam digital + tanggal bahasa Indonesia (Timer 1 detik). |
| `GaugeChart` | Speedometer 240° dengan jarum, zona merah/kuning/hijau, dan animasi jarum. Saat ini tidak dipakai Dashboard (diganti kartu angka), disimpan sebagai komponen siap pakai. |
| `AreaChart`, `BarChart`, `DonutChart`, `StackedBarChart` | Grafik garis-area (dengan tooltip), batang, donat + legenda persen, dan batang bertumpuk. |
| `DaftarAktivitas` | Daftar pembayaran dan keluhan terbaru. |
| `SumberDataDashboard` | Interface sumber angka Dashboard (method-nya sama dengan `DashboardController`). |
| `SumberDataContoh` | **Sementara**: angka contoh sesuai data uji, dipakai sampai `DashboardController` selesai. |
| `SumberDataController` | Meneruskan ke `DashboardController` (baris pemanggilnya masih dikomentari sampai controller ada). |

### `kos.util`: alat bantu
| Kelas | Fungsi |
|---|---|
| `Koneksi` | Membaca `config/db.properties`, memuat driver, dan membuka koneksi. File dicari di folder kerja, folder induknya, dan sekitar lokasi jar. Jika tidak ketemu, pesan error menyebutkan lokasi mana saja yang sudah dicari. |
| `HashUtil` | `sha256(teks)` menghasilkan hex huruf kecil 64 karakter, sama dengan `SHA2(teks, 256)` di MySQL. |
| `Tema` | Warna, font, Nimbus Look and Feel, serta helper gaya tombol, panel, dan judul. Konstanta `DASH_*` adalah palet Dashboard (latar, kartu, teks, dan warna arti: hijau, oranye, merah, biru; aksen = warna utama aplikasi). |
| `FormatAngka` | Format tampilan gaya Indonesia: `rupiah` (Rp1.500.000), `rupiahSingkat` (Rp8,4 jt), `persen` (58,3%). |

### `kos.report`
Masih kosong (`package-info.java`). Nanti diisi laporan tunggakan dan pendapatan.

---

## 4. Letak 5 konsep OOP

| Konsep | Letak di kode | Alasan / penjelasan |
|---|---|---|
| **Enkapsulasi** | Semua kelas `kos.model` (contoh: `Kamar.setLantai`, `Penghuni.setNik`). | Field `private`, akses lewat getter/setter. Setter menolak data salah (lantai 0, NIK bukan 16 digit) dengan `IllegalArgumentException`, jadi objek tidak pernah berisi data tidak valid. |
| **Pewarisan** (*inheritance*) | `BiayaSewa extends Biaya`, `BiayaTambahan extends Biaya`. Contoh lain: `LoginForm extends JFrame`, `KamarPanel extends JPanel`. | Field `keterangan`, validasinya, dan method `toDetailTagihan()` cukup ditulis sekali di `Biaya` lalu diwarisi kedua subclass. |
| **Abstraksi** | `abstract class Biaya` dengan method abstrak `hitungJumlah()` dan `getJenis()`. Interface `Dao<T, ID>` juga bentuk abstraksi. | `Biaya` hanya menyatakan *apa* yang harus ada (setiap biaya punya jumlah). *Cara* menghitungnya diserahkan ke subclass. `Biaya` tidak bisa di-`new` langsung. |
| **Interface** | `Dendaable` (di-implement `BiayaSewa`). Interface DAO: `Dao`, `PenggunaDao`, `KamarDao`, dst. | Interface adalah kontrak. `Dendaable` mewajibkan `hitungDenda()` tanpa memaksa satu induk kelas. Controller bergantung pada interface DAO, jadi implementasinya bisa diganti tanpa mengubah controller. |
| **Polimorfisme** | `Biaya.totalDari(List<Biaya>)` memanggil `hitungJumlah()` pada `BiayaSewa` dan `BiayaTambahan` dalam satu list. Override `toString()` di model. `PenggunaDao dao = new PenggunaDaoImpl()`. | Satu pemanggilan method yang sama menjalankan kode berbeda sesuai objek aslinya (*dynamic binding*). `BiayaSewa` mengembalikan harga sewa, sedangkan `BiayaTambahan` mengembalikan banyak × tarif. |

Contoh singkat polimorfisme (bisa diperagakan saat presentasi):

```java
List<Biaya> daftar = List.of(
    new BiayaSewa("Sewa kamar 101", new BigDecimal("800000"), LocalDate.of(2026, 12, 10)),
    new BiayaTambahan("listrik", "Token listrik", new BigDecimal("88000")),
    new BiayaTambahan("laundry", "Laundry 5 kg", new BigDecimal("5"), new BigDecimal("15000")));
Biaya.totalDari(daftar);   // 800000 + 88000 + 75000 = 963000.00
```

---

## 5. Alur lengkap login (dari klik tombol sampai PreparedStatement)

1. **`Main.main()`** memasang Nimbus (`Tema.pasangLookAndFeel()`), lalu
   `SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true))` membuka form di EDT.
2. Pengguna mengetik username/password lalu klik **Masuk** atau tekan Enter, karena tombol
   Masuk adalah *default button*. `ActionListener` memanggil `LoginForm.prosesLogin()` di EDT.
3. `prosesLogin()` mengambil `txtUsername.getText()` dan `txtPassword.getPassword()`.
   Password diambil sebagai `char[]`, bukan String. Lalu tombol dimatikan ("Memeriksa...")
   supaya tidak diklik dua kali.
4. Sebuah **`SwingWorker<Pengguna, Void>`** dijalankan. Di **`doInBackground()`** (thread latar)
   dipanggil `authController.login(username, password)`.
5. **`AuthController.login()`**:
   - Jika username/password kosong, melempar `ValidasiException("... wajib diisi.")`.
   - `HashUtil.sha256(password)` menghasilkan hash, misalnya `admin123` →
     `240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9`.
   - Memanggil `penggunaDao.findByUsernameAndPassword(username, hash)`.
6. **`PenggunaDaoImpl.findByUsernameAndPassword()`**:
   - `Koneksi.getConnection()` membaca `config/db.properties` lalu `DriverManager.getConnection(...)`.
   - `conn.prepareStatement("SELECT ... FROM pengguna WHERE username = ? AND password_hash = ?")`.
   - `ps.setString(1, username); ps.setString(2, hash); ps.executeQuery();`
   - Jika ada baris, `mapRow(rs)` mengubahnya menjadi objek `Pengguna` (lewat setter yang memvalidasi).
   - Hasilnya dikembalikan sebagai `Optional<Pengguna>`. Koneksi ditutup otomatis.
7. Kembali di **controller**: jika `Optional` kosong, lempar `"Username atau password salah."`
   (pesan umum, tidak membocorkan username mana yang terdaftar). Jika akun `aktif = 0`,
   lempar pesan akun nonaktif. Di blok `finally`, isi array password ditimpa `'\0'`.
8. **`done()`** berjalan di EDT:
   - Berhasil: `new MainMenu(pengguna).setVisible(true)` lalu `LoginForm` ditutup.
     `MainMenu` menyusun sidebar sesuai `pengguna.isAdmin()`.
   - Gagal: `get()` melempar `ExecutionException`, lalu `Pesan.kesalahan()` membuka penyebab
     aslinya dan menampilkan dialog yang sesuai: peringatan untuk `ValidasiException`, error
     untuk `SQLException` (misalnya Laragon belum dinyalakan).

**Mengapa aman dari SQL injection?** Jika seseorang mengetik `' OR '1'='1` sebagai username,
PreparedStatement mengirimnya sebagai *nilai teks biasa*, bukan bagian perintah SQL.
Akibatnya tidak ada baris yang cocok (sudah diuji: login ditolak).

---

## 6. Cara build dan menjalankan

### Persiapan
1. Nyalakan Laragon (MySQL).
2. Import `database/schema.sql` lalu `database/data_uji.sql` di phpMyAdmin.
3. Salin `config/db.properties.example` menjadi `config/db.properties` (default Laragon: `root`, password kosong).

### Dari VS Code
1. Pasang **Extension Pack for Java**.
2. *File → Open Folder* → pilih folder **`source/`**. VS Code membaca `source/.vscode/settings.json`:
   - `java.project.sourcePaths: ["src"]` menandakan kode ada di `src/`,
   - `java.project.outputPath: "bin"` menandakan hasil compile masuk `bin/`,
   - `java.project.referencedLibraries: ["lib/**/*.jar"]` menambahkan driver MySQL ke classpath.
3. Buka `src/kos/Main.java` → klik **Run** di atas `public static void main`.
   Folder kerjanya adalah `source/`, sehingga `Koneksi` menemukan `../config/db.properties`.

### Dengan build.bat
```
cd source
build.bat
```
Yang dikerjakan `build.bat`:
1. Menghapus dan membuat ulang `bin/`.
2. Mengumpulkan semua file `.java` di `src/`, lalu
   `javac -encoding UTF-8 -d bin -cp "lib/*" @daftar-file`.
3. Membuat manifest berisi `Main-Class: kos.Main` dan `Class-Path: lib/mysql-connector-j-9.5.0.jar`,
   lalu `jar --create --file ../dist/KosanItalic.jar --manifest ... -C bin .`
4. Menyalin driver ke `dist/lib/` (karena `Class-Path` di manifest menunjuk ke `lib/` di samping jar).

Jalankan hasilnya dengan `java -jar dist\KosanItalic.jar` atau klik dua kali jar-nya.
Untuk dikumpulkan, `dist/` harus berisi **KosanItalic.jar dan folder lib/**, ditambah
`config/db.properties` di folder induknya (atau di `dist/config/`).

---

## 7. Langkah berikutnya (belum dibuat)
- Implementasi DAO lain: `TipeKamarDaoImpl`, `PenghuniDaoImpl`, `SewaDaoImpl`, dan seterusnya.
- Controller dan halaman untuk Sewa (check-in/out), Tagihan (memakai `Biaya`/`BiayaSewa`/`BiayaTambahan`
  dan `Dendaable`), Pembayaran (memakai `Tagihan.tentukanStatus`), serta Keluhan & Perbaikan.
- Proses yang mengubah beberapa tabel sekaligus, misalnya sewa yang juga mengubah status kamar,
  sebaiknya memakai **transaksi** (`conn.setAutoCommit(false)` → `commit()`/`rollback()`) di lapisan DAO.
- Paket `kos.report` untuk laporan.
