# Hak Akses Role — Kosan Italic

Dokumen ini menjelaskan **role (peran) pengguna** di aplikasi Manajemen Kos "Kosan Italic":
siapa saja yang bisa login, apa yang mereka kerjakan, dan **apa saja yang bisa dilakukan setiap
role di setiap halaman**.

Daftar isi:
1. Ringkasan role
2. Matriks hak akses (menu dan aksi)
3. Penjelasan per halaman: apa yang dilakukan admin dan pengelola
4. Contoh alur kerja sehari-hari
5. Aturan yang berlaku untuk kedua role
6. Cara kerja pembatasan akses di kode
7. Status implementasi saat ini

---

## 1. Ringkasan role

Aplikasi punya **dua role**. Keduanya disimpan di kolom `pengguna.role`
(`ENUM('admin','pengelola')`).

| Role | Siapa | Gambaran tugas |
|---|---|---|
| **admin** | Pemilik kos / administrator sistem | Mengerjakan semua tugas pengelola, **ditambah** mengatur data master: **tipe kamar beserta harganya** dan **akun pengguna**. |
| **pengelola** | Penjaga / pengurus kos sehari-hari | Mengurus operasional harian: kamar, penghuni, check-in/check-out, tagihan, pembayaran, keluhan dan perbaikan, serta melihat laporan. |

Singkatnya: **admin = pengelola + halaman Tipe Kamar + halaman Pengguna**.

Kenapa dibagi seperti ini?
- **Harga kamar** menentukan pendapatan kos, jadi hanya pemilik (admin) yang boleh menetapkannya.
- **Akun login** menentukan siapa yang boleh masuk ke sistem, jadi hanya admin yang boleh membuat,
  mengubah, atau menonaktifkannya.
- Pekerjaan lain bersifat operasional harian dan bisa dikerjakan pengelola tanpa menunggu admin.

Akun uji (dari `database/data_uji.sql`):

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | admin |
| `pengelola` | `pengelola123` | pengelola |

---

## 2. Matriks hak akses

### 2.1 Akses menu

✅ = menu tampil di sidebar, ❌ = menu **tidak tampil sama sekali**.

| No | Menu | Admin | Pengelola |
|---|---|:---:|:---:|
| 1 | Dashboard | ✅ | ✅ |
| 2 | Data Kamar | ✅ | ✅ |
| 3 | **Tipe Kamar** | ✅ | ❌ |
| 4 | Penghuni | ✅ | ✅ |
| 5 | Sewa (Check-in/out) | ✅ | ✅ |
| 6 | Tagihan | ✅ | ✅ |
| 7 | Pembayaran | ✅ | ✅ |
| 8 | Keluhan & Perbaikan | ✅ | ✅ |
| 9 | Laporan | ✅ | ✅ |
| 10 | **Pengguna** | ✅ | ❌ |
| 11 | Logout | ✅ | ✅ |

### 2.2 Akses per aksi

Tabel ini merinci **aksi** di setiap halaman. Kolom "Hapus" tidak ada karena aplikasi memang
**tidak punya fitur hapus** (lihat bagian 5).

| Halaman | Aksi | Admin | Pengelola |
|---|---|:---:|:---:|
| Dashboard | Melihat kartu ringkasan | ✅ | ✅ |
| Data Kamar | Melihat & mencari kamar | ✅ | ✅ |
| | Menambah kamar | ✅ | ✅ |
| | Mengubah kamar (nomor, tipe, lantai, status kosong/perbaikan) | ✅ | ✅ |
| Tipe Kamar | Melihat daftar tipe & harga | ✅ | ❌ * |
| | Menambah tipe kamar | ✅ | ❌ |
| | Mengubah nama, harga, fasilitas | ✅ | ❌ |
| Penghuni | Melihat & mencari penghuni | ✅ | ✅ |
| | Mendaftarkan penghuni baru | ✅ | ✅ |
| | Mengubah data penghuni | ✅ | ✅ |
| Sewa | Melihat & mencari sewa | ✅ | ✅ |
| | Check-in | ✅ | ✅ |
| | Check-out | ✅ | ✅ |
| Tagihan | Melihat tagihan & rinciannya | ✅ | ✅ |
| | Menerbitkan tagihan satu sewa | ✅ | ✅ |
| | Menerbitkan tagihan semua sewa (satu periode) | ✅ | ✅ |
| | Menerapkan denda | ✅ | ✅ |
| Pembayaran | Melihat riwayat pembayaran | ✅ | ✅ |
| | Mencatat pembayaran | ✅ | ✅ |
| | Mengubah / membatalkan pembayaran | ❌ | ❌ |
| Keluhan & Perbaikan | Melihat keluhan & perbaikan | ✅ | ✅ |
| | Mencatat keluhan | ✅ | ✅ |
| | Mengubah keluhan (selama status `baru`) | ✅ | ✅ |
| | Memulai perbaikan | ✅ | ✅ |
| | Menyelesaikan perbaikan | ✅ | ✅ |
| Laporan | Laporan tunggakan | ✅ | ✅ |
| | Laporan pendapatan | ✅ | ✅ |
| Pengguna | Melihat daftar akun | ✅ | ❌ |
| | Menambah akun | ✅ | ❌ |
| | Mengubah username, nama, role | ✅ | ❌ |
| | Reset password | ✅ | ❌ |
| | Aktifkan / nonaktifkan akun | ✅ | ❌ |

\* Pengelola tidak bisa membuka halaman Tipe Kamar, tetapi tetap **melihat nama tipe** saat memilih
tipe di form Data Kamar, dan melihat **harga sewa** yang tersalin di halaman Sewa.

---

## 3. Penjelasan per halaman

Setiap halaman di bawah dijelaskan dengan format yang sama:
- **Tujuan**: untuk apa halaman ini.
- **Yang tampil**: isi halaman (tabel, filter, form).
- **Admin**: apa yang dilakukan admin di halaman ini.
- **Pengelola**: apa yang dilakukan pengelola di halaman ini.
- **Aturan**: batasan yang dicek sistem.

Untuk halaman yang bisa diakses kedua role, **hak aksesnya sama persis**. Bedanya hanya pada
kebiasaan pemakaian: pengelola memakainya untuk kerja harian, sedangkan admin biasanya memakainya
untuk memantau atau membantu saat pengelola berhalangan.

---

### 3.1 Login

**Tujuan:** pintu masuk aplikasi. Role ditentukan dari akun yang dipakai login.

**Yang tampil:** kolom `Username`, kolom `Password`, tombol `Masuk` (bisa juga tekan Enter).

**Admin dan pengelola:**
1. Mengisi username dan password, lalu klik `Masuk`.
2. Jika benar, jendela utama terbuka dan sidebar disusun sesuai role.
3. Jika salah, muncul pesan "Username atau password salah".
4. Jika akun sudah dinonaktifkan admin, muncul pesan
   "Akun ini sudah dinonaktifkan. Hubungi admin."

**Aturan:**
- Username dan password wajib diisi.
- Password dicocokkan dalam bentuk hash SHA-256, tidak pernah dibandingkan apa adanya.
- Pesan salah login sengaja dibuat umum supaya tidak membocorkan username mana yang terdaftar.

---

### 3.2 Dashboard

**Tujuan:** halaman pertama setelah login. Memberi gambaran cepat kondisi kos hari ini tanpa harus
membuka halaman lain.

**Yang tampil:**
- Sapaan "Selamat datang, *nama*" dan role yang sedang login.
- Kartu angka (rancangan):

| Kartu | Arti |
|---|---|
| Kamar kosong / terisi / perbaikan | Jumlah kamar per status. |
| Penghuni aktif | Jumlah sewa yang masih berjalan. |
| Tagihan belum lunas | Jumlah tagihan berstatus `belum_lunas` atau `cicil`. |
| Total tunggakan | Total sisa uang yang belum dibayar dari semua tagihan belum lunas. |
| Pendapatan bulan ini | Total uang yang diterima (pembayaran) bulan berjalan. |
| Keluhan terbuka | Jumlah keluhan berstatus `baru` atau `diproses`. |

**Admin:**
- Memantau kesehatan usaha kos: tingkat hunian (berapa kamar kosong), uang masuk bulan ini, dan
  besarnya tunggakan.
- Memakai angka ini untuk keputusan pemilik, misalnya: banyak kamar kosong → pertimbangkan
  menyesuaikan harga di halaman Tipe Kamar; tunggakan besar → minta pengelola menagih.

**Pengelola:**
- Melihat pekerjaan yang menunggu hari ini: ada berapa keluhan terbuka yang harus ditangani,
  berapa tagihan yang belum lunas, dan kamar mana yang bisa ditawarkan ke calon penghuni.
- Dari sini lanjut ke halaman terkait (Keluhan & Perbaikan, Tagihan, Data Kamar).

**Aturan:** Dashboard **hanya membaca** data. Tidak ada tombol yang mengubah data, sehingga
aman dibuka oleh kedua role.

---

### 3.3 Data Kamar

**Tujuan:** mengelola daftar kamar fisik di kos.

**Yang tampil:**
- Filter: `Nomor` kamar dan `Status` (`Semua`, `kosong`, `terisi`, `perbaikan`), tombol `Cari`.
- Tabel: `No`, `Nomor Kamar`, `Tipe`, `Lantai`, `Status`.
- Form tambah/ubah (rancangan): `Nomor Kamar`, combo `Tipe`, `Lantai`, combo `Status`.

**Admin:**
- Sama dengan pengelola. Admin biasanya menambah kamar baru saat kos menambah bangunan/lantai.
- Jika butuh tipe kamar baru (misalnya "Suite"), admin membuatnya dulu di halaman **Tipe Kamar**,
  lalu memilihnya di form kamar.

**Pengelola:**
- Mencari kamar kosong untuk calon penghuni (filter status `kosong`).
- Menambah kamar baru: isi nomor kamar, pilih tipe dari daftar yang dibuat admin, isi lantai.
- Mengubah data kamar, misalnya memperbaiki nomor atau lantai yang salah ketik.
- Menandai kamar `perbaikan` secara manual (misalnya untuk renovasi) atau mengembalikannya ke `kosong`.
- **Tidak bisa** membuat tipe kamar baru atau mengubah harga; pengelola hanya **memilih** tipe
  yang sudah ada.

**Aturan:**
- Nomor kamar tidak boleh sama dengan kamar lain.
- Kamar baru selalu berstatus `kosong`.
- Status `terisi` **tidak bisa dipilih manual**; status ini diatur otomatis lewat check-in.
- Status kamar yang sedang punya sewa aktif tidak bisa diubah.
- Kamar yang masih punya perbaikan berjalan tidak bisa dikembalikan ke `kosong` sebelum
  perbaikannya diselesaikan.

---

### 3.4 Tipe Kamar (khusus admin)

**Tujuan:** mengatur jenis kamar dan **harga bulanannya**. Harga dari sini dipakai saat check-in.

**Yang tampil:**
- Tabel: `No`, `Nama Tipe`, `Harga Bulanan`, `Fasilitas`.
- Form: `Nama Tipe`, `Harga Bulanan`, `Fasilitas`.

**Admin:**
1. Menambah tipe baru, misalnya "Deluxe – Rp1.500.000 – AC, kamar mandi dalam, Wi-Fi".
2. Mengubah harga, misalnya menaikkan harga tipe Standar mulai tahun depan.
3. Memperbarui daftar fasilitas jika ada fasilitas baru.

**Pengelola:**
- **Tidak punya akses.** Menu Tipe Kamar tidak muncul di sidebar pengelola, jadi pengelola tidak
  bisa membuka halaman ini sama sekali.
- Yang masih bisa dilihat pengelola dari tipe kamar:
  - **nama tipe** di combo `Tipe` saat menambah/mengubah kamar di halaman Data Kamar;
  - **harga sewa** di tabel halaman Sewa (harga yang tersalin saat check-in).
- Jika harga perlu diubah, pengelola meminta admin.

**Aturan:**
- Nama tipe wajib diisi, maksimal 50 karakter, dan tidak boleh sama dengan tipe lain.
- Harga bulanan wajib diisi dan harus lebih dari 0.
- **Mengubah harga tidak mengubah sewa yang sudah berjalan.** Harga disalin ke sewa saat check-in,
  sehingga harga baru hanya berlaku untuk penghuni yang check-in setelah perubahan. Penghuni lama
  tetap membayar harga lama sampai check-out.

---

### 3.5 Penghuni

**Tujuan:** menyimpan data identitas orang yang tinggal (atau pernah tinggal) di kos.

**Yang tampil:**
- Filter: kata kunci (nama / NIK / no HP), tombol `Cari`.
- Tabel: `No`, `NIK`, `Nama`, `No HP`, `Email`, `Alamat Asal`, `Tanggal Daftar`.
- Form: `NIK`, `Nama`, `No HP`, `Email` (opsional), `Alamat Asal` (opsional), `Tanggal Daftar`.

**Admin:** sama dengan pengelola; biasanya dipakai untuk mengecek data penghuni bila diperlukan
(misalnya mencari kontak penghuni yang menunggak).

**Pengelola:**
1. Mendaftarkan calon penghuni baru sebelum check-in: isi NIK dari KTP, nama, no HP, dan
   data lain.
2. Memperbarui data penghuni, misalnya no HP berganti.
3. Mencari penghuni berdasarkan nama, NIK, atau no HP.

**Aturan:**
- NIK harus 16 digit dan tidak boleh sama dengan penghuni lain.
- Nama wajib diisi; no HP 8–15 digit.
- Email boleh kosong, tetapi jika diisi harus berformat benar dan tidak boleh dipakai penghuni lain.
- Tanggal daftar tidak boleh di masa depan.
- Data penghuni **tidak dihapus** walaupun sudah keluar, karena dipakai di riwayat sewa dan tagihan.

---

### 3.6 Sewa (Check-in / Check-out)

**Tujuan:** mencatat siapa menempati kamar mana, sejak kapan, dan dengan harga berapa.

**Yang tampil:**
- Filter: kata kunci (nama penghuni / nomor kamar), status (`Semua`, `aktif`, `selesai`).
- Tabel: `No`, `Penghuni`, `Kamar`, `Tanggal Mulai`, `Tanggal Selesai`, `Harga Sewa`, `Status`.
- Form check-in: pilih `Penghuni`, pilih `Kamar`, isi `Tanggal Mulai`.
- Form check-out: pilih sewa aktif, isi `Tanggal Selesai`.

**Admin:** sama dengan pengelola. Admin bisa melihat riwayat sewa untuk mengetahui lama tinggal
penghuni atau mengecek harga sewa yang berlaku untuk tiap penghuni.

**Pengelola:**
- **Check-in** (penghuni mulai tinggal):
  1. Pilih penghuni (yang muncul hanya penghuni yang **belum** punya sewa aktif).
  2. Pilih kamar (yang muncul hanya kamar berstatus `kosong`).
  3. Isi tanggal mulai, lalu simpan.
  4. Sistem otomatis menyalin harga dari tipe kamar, mengubah kamar menjadi `terisi`, dan mencatat
     pengelola yang login sebagai petugas.
- **Check-out** (penghuni keluar):
  1. Pilih sewa yang masih aktif.
  2. Isi tanggal selesai, lalu simpan.
  3. Sistem otomatis mengubah sewa menjadi `selesai` dan kamar kembali `kosong` (kecuali kamar
     masih dalam perbaikan; kamar tetap `perbaikan`).

**Aturan:**
- Satu penghuni hanya boleh punya **satu** sewa aktif.
- Kamar harus `kosong`; kamar `terisi` atau `perbaikan` ditolak.
- Harga sewa **tidak diketik manual**; selalu diambil dari harga tipe kamar saat check-in.
- Tanggal mulai tidak boleh di masa depan; tanggal selesai tidak boleh sebelum tanggal mulai.
- Sewa yang sudah `selesai` tidak bisa di-check-out lagi.
- Tagihan yang belum lunas **tidak menghalangi** check-out (sisa tagihan tetap tercatat dan
  muncul di laporan tunggakan).

---

### 3.7 Tagihan

**Tujuan:** membuat tagihan bulanan untuk setiap penghuni dan memantau status pelunasannya.

**Yang tampil:**
- Filter: `Bulan`, `Tahun`, status (`Semua`, `belum_lunas`, `cicil`, `lunas`).
- Tabel: `No`, `No Tagihan`, `Penghuni`, `Kamar`, `Periode`, `Jatuh Tempo`, `Total`, `Dibayar`,
  `Sisa`, `Status`.
- Tabel rincian (untuk tagihan yang dipilih): `Jenis`, `Keterangan`, `Jumlah`.
- Form terbitkan: pilih `Sewa`, `Periode`, `Jatuh Tempo` (default tanggal 10), dan daftar biaya
  tambahan (listrik, air, laundry, lainnya).
- Tombol `Terbitkan Semua` dan `Terapkan Denda`.

**Admin:** sama dengan pengelola. Admin biasanya memakai halaman ini untuk memeriksa tagihan mana
yang belum dibayar dan berapa sisanya.

**Pengelola:**
- **Awal bulan:** klik `Terbitkan Semua` untuk membuat tagihan sewa bagi semua penghuni aktif
  pada periode itu sekaligus.
- **Tagihan dengan biaya tambahan:** terbitkan tagihan satu per satu untuk penghuni yang memakai
  listrik/air/laundry, lalu isi jenis, keterangan, banyak, dan tarifnya.
- **Lewat jatuh tempo:** klik `Terapkan Denda` agar tagihan yang terlambat mendapat denda tetap
  Rp50.000.
- Memeriksa rincian tagihan saat penghuni bertanya "tagihan saya isinya apa saja".

**Aturan:**
- Tagihan hanya untuk sewa berstatus `aktif`.
- **Satu sewa hanya satu tagihan per bulan.** Menerbitkan dua kali untuk bulan yang sama ditolak.
- Periode tidak boleh sebelum bulan penghuni mulai menyewa.
- Jatuh tempo tidak boleh sebelum tanggal terbit.
- Nomor tagihan dibuat otomatis dengan format `TGH-YYYYMM-0001`.
- Total tagihan selalu sama dengan jumlah semua rinciannya.
- Denda hanya dikenakan **sekali** per tagihan, walaupun tombol `Terapkan Denda` diklik berkali-kali.
- Status (`belum_lunas` → `cicil` → `lunas`) berubah otomatis mengikuti pembayaran; tidak diubah manual.

---

### 3.8 Pembayaran

**Tujuan:** mencatat uang yang diterima dari penghuni.

**Yang tampil:**
- Filter: tanggal dari – sampai.
- Tabel: `No`, `No Pembayaran`, `No Tagihan`, `Tanggal`, `Jumlah`, `Metode`, `Petugas`, `Keterangan`.
- Form: pilih `Tagihan` (hanya yang belum lunas), label `Sisa`, `Tanggal Bayar`, `Jumlah`,
  `Metode` (`tunai`/`transfer`), `Keterangan`.

**Admin:** sama dengan pengelola. Admin memakai halaman ini untuk **memeriksa kas**: siapa petugas
yang menerima uang, kapan, dan berapa, misalnya untuk mencocokkan setoran pengelola.

**Pengelola:**
1. Saat penghuni membayar, pilih tagihannya. Sistem menampilkan sisa yang harus dibayar.
2. Isi tanggal bayar, jumlah, dan metode (tunai/transfer), lalu simpan.
3. Penghuni boleh **mencicil**: bayar sebagian dulu, status tagihan menjadi `cicil`; setelah sisa
   nol, status menjadi `lunas`.
4. Pengelola yang login otomatis tercatat sebagai petugas penerima uang.

**Aturan:**
- Tagihan yang sudah `lunas` tidak bisa dibayar lagi.
- Jumlah bayar harus lebih dari 0 dan **tidak boleh melebihi sisa tagihan**.
- Tanggal bayar tidak boleh di masa depan dan tidak boleh sebelum tanggal terbit tagihan.
- Nomor pembayaran dibuat otomatis dengan format `BYR-YYYYMMDD-0001`.
- **Pembayaran tidak bisa diubah atau dihapus oleh siapa pun, termasuk admin**, karena merupakan
  catatan kas. Jika salah input, kesalahan perlu dicatat lewat keterangan atau dibicarakan dengan
  admin.

---

### 3.9 Keluhan & Perbaikan

**Tujuan:** mencatat keluhan penghuni (misalnya AC rusak, keran bocor) dan proses perbaikannya.

**Yang tampil:**
- Bagian atas: filter status keluhan (`Semua`, `baru`, `diproses`, `selesai`) dan tabel keluhan:
  `No`, `Tanggal Lapor`, `Penghuni`, `Kamar`, `Deskripsi`, `Prioritas`, `Status`.
- Form keluhan: pilih `Pelapor` (penghuni dengan sewa aktif), `Tanggal Lapor`, `Deskripsi`,
  `Prioritas` (`rendah`/`sedang`/`tinggi`).
- Bagian bawah: tabel perbaikan untuk keluhan yang dipilih: `Tanggal Mulai`, `Tanggal Selesai`,
  `Petugas`, `Tindakan`, `Biaya`. Tombol `Mulai Perbaikan` dan `Selesaikan`.

**Admin:** sama dengan pengelola. Admin biasanya memantau keluhan prioritas tinggi dan melihat
**biaya perbaikan** yang sudah dikeluarkan.

**Pengelola:**
1. **Mencatat keluhan** saat penghuni melapor: pilih penghuni, isi deskripsi, pilih prioritas.
   Status keluhan otomatis `baru`.
2. **Mengubah keluhan** (deskripsi/prioritas) selama statusnya masih `baru`.
3. **Mulai perbaikan:** pilih keluhan, isi tanggal mulai dan tindakan. Otomatis keluhan menjadi
   `diproses` dan kamar menjadi `perbaikan`; pengelola yang login tercatat sebagai petugas.
4. **Selesaikan perbaikan:** isi tanggal selesai, tindakan akhir, dan biaya. Otomatis keluhan
   menjadi `selesai` dan kamar kembali `terisi` (jika masih ada penghuni) atau `kosong`.

**Aturan:**
- Keluhan hanya bisa dicatat untuk penghuni yang sewanya masih aktif.
- Tanggal lapor tidak boleh di masa depan dan tidak boleh sebelum penghuni mulai menyewa.
- Status keluhan **tidak diubah manual**; mengikuti proses perbaikan.
- Satu keluhan tidak boleh punya dua perbaikan yang berjalan bersamaan.
- Biaya perbaikan wajib diisi saat selesai (boleh 0) dan tidak boleh negatif.

---

### 3.10 Laporan

**Tujuan:** menyajikan rekap untuk evaluasi usaha kos.

**Yang tampil:** dua tab.
- **Tunggakan:** pilih bulan + tahun. Tabel: `No Tagihan`, `Penghuni`, `Kamar`, `Jatuh Tempo`,
  `Total`, `Dibayar`, `Sisa`, `Status`, dan total sisa di bawah.
- **Pendapatan:** pilih tanggal dari – sampai. Tabel: `Tipe Kamar`, `Jumlah Transaksi`,
  `Pendapatan`, dan total di bawah.

**Admin:**
- Mengevaluasi pendapatan per tipe kamar, misalnya tipe mana yang paling menguntungkan, sebagai
  dasar keputusan harga di halaman Tipe Kamar.
- Melihat siapa saja yang menunggak dan berapa besarnya.

**Pengelola:**
- Membuat **daftar penagihan**: laporan tunggakan diurutkan dari sisa terbesar, jadi pengelola tahu
  siapa yang harus ditagih lebih dulu.
- Menyiapkan rekap pendapatan untuk dilaporkan ke pemilik (admin).

**Aturan:**
- Laporan **hanya membaca** data, tidak mengubah apa pun.
- Bulan 1–12; tanggal "dari" tidak boleh setelah "sampai".
- Pendapatan dihitung dari **uang yang benar-benar diterima** (tanggal bayar), bukan dari tagihan
  yang diterbitkan.
- Tipe kamar tanpa pendapatan tetap ditampilkan dengan nilai 0.

---

### 3.11 Pengguna (khusus admin)

**Tujuan:** mengatur siapa saja yang boleh login ke aplikasi dan dengan role apa.

**Yang tampil:**
- Tabel: `No`, `Username`, `Nama Lengkap`, `Role`, `Aktif`, `Dibuat`.
- Form: `Username`, `Nama Lengkap`, `Role` (`admin`/`pengelola`), `Password` (hanya saat tambah).
- Tombol `Reset Password` dan `Aktifkan/Nonaktifkan`.

**Admin:**
1. **Menambah akun** untuk pengelola baru: isi username, nama, pilih role, dan beri password awal.
2. **Mengubah akun**: memperbaiki nama, mengganti username, atau mengubah role (misalnya menaikkan
   pengelola menjadi admin).
3. **Reset password** jika ada pengguna yang lupa password.
4. **Menonaktifkan akun** pengelola yang berhenti bekerja. Akun itu tidak bisa login lagi, tetapi
   riwayat transaksi yang pernah dicatatnya tetap tersimpan.
5. **Mengaktifkan kembali** akun yang pernah dinonaktifkan.

**Pengelola:**
- **Tidak punya akses.** Menu Pengguna tidak muncul di sidebar pengelola.
- Pengelola tidak bisa membuat akun, mengubah role, atau me-reset password, **termasuk password
  miliknya sendiri**. Jika lupa password, pengelola meminta admin untuk me-reset-nya.

**Aturan:**
- Username tidak boleh sama dengan akun lain, maksimal 50 karakter.
- Password minimal 6 karakter, disimpan sebagai hash SHA-256.
- Mengubah data akun tidak mengubah password; password hanya berubah lewat `Reset Password`.
- Admin **tidak bisa menonaktifkan akunnya sendiri**.
- **Admin aktif terakhir** tidak boleh dinonaktifkan atau diturunkan menjadi pengelola, supaya
  sistem selalu punya minimal satu admin.
- Akun **tidak dihapus**, hanya dinonaktifkan (`aktif = 0`).

---

### 3.12 Logout

**Admin dan pengelola:** klik `Logout` di bagian bawah sidebar, konfirmasi "Ya", lalu aplikasi
kembali ke form login. Dipakai saat berganti petugas jaga, supaya transaksi berikutnya tercatat
atas nama petugas yang benar.

---

## 4. Contoh alur kerja sehari-hari

### 4.1 Penghuni baru masuk (pengelola)
1. **Data Kamar** → filter status `kosong` → tunjukkan kamar ke calon penghuni.
2. **Penghuni** → daftarkan data KTP calon penghuni.
3. **Sewa** → check-in: pilih penghuni dan kamar → kamar otomatis menjadi `terisi`.

### 4.2 Awal bulan (pengelola)
1. **Tagihan** → `Terbitkan Semua` untuk periode bulan ini.
2. Terbitkan tagihan tambahan untuk penghuni yang memakai laundry/listrik tambahan.
3. Lewat tanggal jatuh tempo → `Terapkan Denda`.
4. **Laporan → Tunggakan** → daftar penghuni yang perlu ditagih.

### 4.3 Penghuni membayar (pengelola)
1. **Pembayaran** → pilih tagihan → lihat sisa → isi jumlah dan metode → simpan.
2. Status tagihan otomatis menjadi `cicil` atau `lunas`.

### 4.4 AC kamar rusak (pengelola)
1. **Keluhan & Perbaikan** → catat keluhan dengan prioritas `tinggi`.
2. Teknisi mulai bekerja → `Mulai Perbaikan` → kamar menjadi `perbaikan`.
3. Selesai → `Selesaikan` dengan biaya → kamar kembali `terisi`.

### 4.5 Kenaikan harga sewa (admin)
1. **Laporan → Pendapatan** dan **Dashboard** → evaluasi hunian dan pendapatan.
2. **Tipe Kamar** → ubah harga bulanan.
3. Harga baru berlaku untuk check-in berikutnya; penghuni lama tetap harga lama.

### 4.6 Pengelola baru mulai bekerja / pengelola lama berhenti (admin)
1. **Pengguna** → tambah akun role `pengelola` dengan password awal.
2. Untuk pengelola yang berhenti → `Nonaktifkan` akunnya.

---

## 5. Aturan yang berlaku untuk kedua role

- **Akun nonaktif** (`aktif = 0`) tidak bisa login.
- **Petugas tercatat otomatis.** Akun yang sedang login disimpan sebagai petugas (`id_pengguna`)
  pada transaksi **Sewa** (check-in), **Pembayaran**, dan **Perbaikan**. Jadi selalu bisa dilacak
  siapa yang memasukkan penghuni, siapa yang menerima uang, dan siapa yang menangani perbaikan.
- **Tidak ada fitur hapus** untuk role mana pun. Semua data disimpan sebagai riwayat (foreign key
  memakai `ON DELETE RESTRICT`). Akun dinonaktifkan, bukan dihapus.
- **Status dihitung otomatis.** Status kamar (`terisi`), keluhan, dan tagihan berubah sendiri
  mengikuti proses, bukan dipilih manual, supaya data selalu konsisten.
- **Pesan kesalahan** ditampilkan dalam bahasa Indonesia yang jelas di dialog "Periksa Input".

---

## 6. Cara kerja pembatasan akses di kode

| Bagian | Lokasi | Peran |
|---|---|---|
| Konstanta role | `kos.model.Pengguna` (`ROLE_ADMIN`, `ROLE_PENGELOLA`) | Setter `setRole` menolak nilai selain `admin`/`pengelola`. |
| Cek admin | `Pengguna.isAdmin()` | Mengembalikan `true` jika role = `admin`. |
| Kolom database | `pengguna.role ENUM('admin','pengelola')` di `database/schema.sql` | Database juga menolak role yang tidak dikenal. |
| Login | `kos.controller.AuthController.login(...)` | Memeriksa username, password (hash), dan status aktif. |
| Penyusunan menu | `kos.view.MainMenu.bangunTampilan()` | Menu **Tipe Kamar** dan **Pengguna** hanya ditambahkan jika `pengguna.isAdmin()`. |

Contoh potongan kode di `MainMenu`:

```java
menu.put("Dashboard", this::halamanDashboard);
menu.put("Data Kamar", KamarPanel::new);
if (pengguna.isAdmin()) {
    menu.put("Tipe Kamar", ...);   // khusus admin
}
// ... Penghuni, Sewa, Tagihan, Pembayaran, Keluhan & Perbaikan, Laporan ...
if (pengguna.isAdmin()) {
    menu.put("Pengguna", ...);     // khusus admin
}
```

---

## 7. Status implementasi saat ini

Perlu diketahui supaya isi dokumen ini tidak disalahpahami:

- **Pembagian menu per role sudah berjalan.** Login sebagai `pengelola` tidak memunculkan menu
  Tipe Kamar dan Pengguna; login sebagai `admin` memunculkan semuanya.
- **Login sudah berfungsi penuh** (validasi, hash password, penolakan akun nonaktif).
- **Data Kamar sebagian jadi:** tabel dan filter sudah berfungsi; form tambah/ubah belum ada di
  tampilan (method controller-nya sudah ada).
- **Halaman lain masih placeholder** (Dashboard hanya berisi sapaan; Tipe Kamar, Penghuni, Sewa,
  Tagihan, Pembayaran, Keluhan & Perbaikan, Laporan, dan Pengguna masih bertuliskan "akan dibuat
  pada tahap berikutnya"). Isi halaman dan aturan di bagian 3 adalah **rancangan** yang mengacu
  pada `dokumen/PERMINTAAN_BACKEND.md`.
- **Pembatasan baru dilakukan di tampilan (menu disembunyikan).** Disarankan controller juga
  memeriksa `pelaku.isAdmin()` pada method khusus admin (misalnya `PenggunaController.setAktif`,
  serta tambah/ubah di `TipeKamarController`). Dengan begitu, aturan akses tetap aman walaupun
  suatu saat method itu dipanggil dari tempat lain.
