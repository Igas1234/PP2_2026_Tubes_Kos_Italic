# PP2_2026_Tubes_Italic

Aplikasi desktop **Manajemen Kos "Griya Asri"** — Proyek Akhir Praktikum Pemrograman II.
Java Swing + MySQL (Laragon) + MySQL Connector/J, arsitektur **MVC + DAO**, tanpa Maven/Gradle.

## Struktur folder

```
database/   schema.sql (struktur), data_uji.sql (data uji), kos_db.sql (versi gabungan lama)
config/     db.properties.example  -> salin menjadi db.properties (tidak di-commit)
source/     proyek Java VS Code "No build tools"
  src/        kode sumber (package kos.*)
  lib/        mysql-connector-j-9.5.0.jar
  bin/        hasil compile (di-ignore)
  build.bat   compile + buat dist/KosGriyaAsri.jar
dokumen/    dokumen proyek (PENJELASAN_ARSITEKTUR.md, laporan, dll.)
dist/       hasil build: KosGriyaAsri.jar + lib/
```

## Persiapan (sekali saja)

1. **JDK 17 atau lebih baru** (diuji dengan JDK 21). Cek: `javac -version`.
2. **Laragon** → klik *Start All* supaya MySQL berjalan.
3. **Import database** lewat phpMyAdmin (atau HeidiSQL) dengan urutan:
   1. `database/schema.sql`
   2. `database/data_uji.sql`

   > `schema.sql` men-DROP tabel di `kos_db`; semua data lama di database itu hilang.
4. **Konfigurasi koneksi**: salin `config/db.properties.example` menjadi `config/db.properties`.
   Default Laragon (user `root`, password kosong) tidak perlu diubah.

Akun uji: `admin` / `admin123` (role admin) dan `pengelola` / `pengelola123` (role pengelola).

## Menjalankan dari VS Code

1. Pasang **Extension Pack for Java**.
2. *File → Open Folder…* → pilih folder **`source/`** (bukan folder root repo), supaya
   `source/.vscode/settings.json` terbaca (sumber `src`, output `bin`, library `lib/**/*.jar`).
3. Buka `src/kos/Main.java` → klik **Run** di atas method `main`.

## Build jar dengan build.bat

```
cd source
build.bat
```

Hasilnya `dist/KosGriyaAsri.jar`, dan driver ikut disalin ke `dist/lib/`. Untuk menjalankan:

```
java -jar dist\KosGriyaAsri.jar
```

atau klik dua kali file jar-nya. Aplikasi mencari `config/db.properties` di folder kerja,
di folder induknya, dan di sekitar lokasi jar. Jadi aplikasi bisa dijalankan dari root repo,
dari `source/`, maupun dari `dist/`.

Penjelasan arsitektur lengkap ada di [dokumen/PENJELASAN_ARSITEKTUR.md](dokumen/PENJELASAN_ARSITEKTUR.md).
