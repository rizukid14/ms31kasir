# Kasir RM. Mekar Sari (Android Native POS App)

Aplikasi kasir (Point of Sale) offline-first berbasis Android native yang dirancang khusus untuk pencatatan transaksi harian dan pencetakan struk belanja menggunakan printer thermal Bluetooth (ESC/POS) di Rumah Makan RM. Mekar Sari.

---

## 📦 Versi

| Versi | Kode | Tanggal | Catatan |
|-------|------|---------|---------|
| **1.6** | 7 | 07 Sep 2026 | Fitur Pembayaran DP & Kekurangan otomatis, Alur Pelunasan Transaksi (Edit Transaksi) dengan Pengingat DP, Multi-Select Nomor Meja, serta Perapian UI Kasir & Riwayat |
| 1.1 | 2 | 15 Jun 2026 | Bugfix: daftar produk kosong di signed APK (R8 obfuscation) — tambah `@ColumnInfo` pada semua entity Room + `proguard-rules.pro` |
| 1.0 | 1 | — | Rilis perdana |

---

## 🌟 Fitur Utama

- **Offline-First (Room Database)**: Semua data produk, riwayat transaksi, dan pengaturan rumah makan disimpan secara lokal di perangkat Anda. Tidak memerlukan koneksi internet untuk beroperasi.
- **Katalog Produk & Keranjang Belanja**: Tampilan katalog yang responsif dengan spasi menu ergonomis untuk mempercepat akses dan menghemat jarak scroll.
- **Kustomisasi Harga & Porsi Transaksi**: Kasir dapat menyesuaikan harga makanan/minuman langsung di keranjang atau memilih porsi kustom (misal: 0.5 porsi) tanpa memengaruhi harga master produk.
- **Multi-Select Nomor Meja**: Kasir dapat memilih lebih dari satu nomor meja sekaligus untuk rombongan tamu yang duduk di beberapa meja (misal: "1, 2"). Nomor meja otomatis terurut dan dicetak pada struk nota belanja.
- **Pencatatan DP / Titipan & Kekurangan Otomatis**:
  - Mendukung kasus tamu titip uang atau bayar uang muka (DP) terlebih dahulu.
  - Jika kasir memasukkan jumlah tunai diterima lebih kecil dari total tagihan (`bayar < total`), sistem secara otomatis mendeteksi transaksi sebagai DP.
  - Label struk dan preview otomatis berubah menjadi **"DP"** dan **"Kekurangan"**.
  - Tombol checkout tetap aktif sehingga struk nota DP dapat langsung dicetak dan disimpan.
- **Alur Pelunasan Transaksi via Riwayat (Edit Transaksi)**:
  - Transaksi belum lunas dapat dilunasi kapan saja melalui menu Riwayat $\rightarrow$ *Edit Transaksi*.
  - Di menu pembayaran kasir, terdapat kartu info pengingat nominal DP sebelumnya beserta sisa kekurangannya agar kasir tidak perlu menghitung manual.
  - Setelah kasir mengisi pembayaran penuh dan menyimpannya, status transaksi otomatis ter-update menjadi Lunas dan struk tercetak normal.
- **Tampilan Daftar Riwayat yang Rapi & Informatif**:
  - Transaksi yang belum lunas memiliki border halus, badge soft **"Belum Lunas"**, serta keterangan sisa kekurangan yang proporsional dan bebas distorsi teks.
- **Sistem Perpajakan (Pajak Adjustable)**: Nilai persentase pajak dapat disesuaikan di menu Settings dan otomatis dihitung saat checkout serta dicetak di struk.
- **Pencetakan Struk Bluetooth (ESC/POS)**:
  - Integrasi printer thermal Bluetooth (ukuran kertas 58mm).
  - Pilihan **Bayar saja** (menyimpan transaksi) atau **Cetak Struk** (menyimpan dan langsung mencetak).
  - Struk otomatis menyesuaikan format: mencetak Total, DP, dan Kekurangan jika belum lunas, atau Total, Bayar, dan Kembali jika lunas.
  - Fitur cetak ulang (*reprint*) struk langsung dari riwayat transaksi.
- **Logo Struk Kustom & Default**:
  - Pengguna dapat mengunggah gambar logo rumah makan sendiri dari galeri HP di menu Settings.
  - Jika belum mengunggah logo kustom, aplikasi otomatis mencetak logo stempel default bertuliskan **"RM. MEKAR SARI"** agar struk tetap estetik.
- **Dashboard Laporan & Statistik Bulanan**:
  - Ringkasan performa penjualan bulanan (Total Omzet, Jumlah Transaksi, dan Rata-rata Pembelian/Ticket Size).
  - Grafik batang harian (*Daily Sales Bar Chart*) yang interaktif berbasis Jetpack Compose untuk memantau tren omzet harian.
  - Daftar **5 Produk Terlaris** lengkap dengan indikator rasio penjualan berbentuk progress bar.
- **Multi-Theme (Light Mode)**: Pilihan 4 varian tema warna cerah (Orange, Biru, Hijau, Ungu) yang dapat diganti di halaman Settings dan tersimpan secara permanen.

---

## 🛠️ Arsitektur & Teknologi

- **Bahasa Pemrograman**: Kotlin
- **UI Framework**: Jetpack Compose (Modern Declarative UI)
- **Database**: Room Database (SQLite abstraction)
- **Navigation**: Jetpack Compose Navigation
- **Lifecycle & State**: ViewModel, Kotlin Coroutines, StateFlow / Flow
- **Library Printer**: `com.github.dantsu:escpos-thermalprinter-android:3.3.0`

---

## 🚀 Cara Menjalankan & Membangun Proyek

### Persyaratan Sistem
- **Android Studio** (Koala atau versi terbaru)
- **Java JDK 17 / 21** (Sudah dibundel langsung di dalam folder instalasi Android Studio)
- **Android SDK** (Min SDK 26 / Target SDK 34)

### Langkah-Langkah Membuka Proyek
1. Clone atau unduh repositori ini ke komputer Anda.
2. Jalankan **Android Studio**.
3. Pilih **Open** dan arahkan ke folder proyek ini (`ms31-kasir`).
4. Tunggu beberapa menit hingga Gradle mengunduh (*sync*) seluruh dependensi proyek secara otomatis.
5. Hubungkan HP Android asli Anda via Kabel Data (pastikan USB Debugging aktif) atau jalankan Emulator.
6. Klik tombol **Run** (ikon segitiga hijau) di toolbar atas Android Studio untuk menginstal aplikasi di perangkat Anda.

### Cara Membuat File APK Debug
1. Di menu atas Android Studio, pilih **Build** ➔ **Build Bundle(s) / APK(s)** ➔ **Build APK(s)**.
2. Setelah proses selesai, klik opsi **locate** pada notifikasi gelembung di pojok kanan bawah untuk mengambil file `.apk` Anda yang berada di folder:
   `app/build/outputs/apk/debug/app-debug.apk`

### Cara Membuat Signed APK (Release)
1. Di menu atas Android Studio, pilih **Build** ➔ **Generate Signed Bundle / APK**.
2. Pilih **APK** lalu klik **Next**.
3. Pilih atau buat **keystore** Anda, isi semua kolom password & alias, lalu klik **Next**.
4. Pilih build variant **release**, lalu klik **Finish**.
5. File signed APK berada di: `app/release/app-release.apk`

> **Catatan penting setelah update versi**: Jika HP sudah terinstall APK versi lama, **uninstall terlebih dahulu** sebelum install APK baru agar database dibuat ulang dengan benar.

---

## 🐛 Riwayat Perbaikan Bug

### v1.1 — Daftar Produk Kosong di Signed APK
**Gejala**: Saat menggunakan signed/release APK, halaman kasir menampilkan daftar produk kosong. Namun di versi debug tidak ada masalah.

**Penyebab**: R8 compiler (obfuscator bawaan build release) mengganti nama field Kotlin (`nama`, `harga`, `stok`, dst.) menjadi nama pendek (`a`, `b`, `c`). Room Database memetakan kolom SQLite ke field berdasarkan nama, sehingga saat nama field berubah, query menghasilkan hasil kosong.

**Solusi**:
- Menambahkan anotasi `@ColumnInfo(name = "...")` secara eksplisit ke seluruh field pada semua entity Room (`Product`, `Transaction`, `TransactionItem`, `SettingEntry`).
- Membuat file `proguard-rules.pro` untuk melindungi kelas-kelas Room, entity, dan DAO dari obfuscation R8.

### v1.6 — Pratinjau Struk & Whitespace (Header, Footer, & Spacing)
**Gejala**: Pada tab pratinjau struk di kasir maupun riwayat, header "Selamat Datang!", alamat toko, serta footer "Terima Kasih!" sempat tidak muncul dan whitespace atas-bawah terlihat hilang atau terlalu sempit.

**Penyebab**: Nilai default pengaturan struk belum memiliki fallback yang lengkap saat database belum memiliki record untuk key tersebut, dan tinggi spacer baris kosong di preview diset terlalu tipis (4.dp).

**Solusi**:
- Menetapkan fallback resmi pada UI & ViewModel (`RM. Mekar Sari`, `Jl. Gatot Subroto No. 31, Cilacap`, `Selamat Datang!`, `Terima Kasih!`, `RM. Mekar Sari Cilacap`, spasi atas 1, spasi bawah 4).
- Menambahkan seeding default settings di `AppDatabase.kt`.
- Menyesuaikan tinggi baris kosong di `ReceiptPreview.kt` menjadi `8.dp` agar proporsi spasi atas dan spasi bawah kertas thermal akurat dan nyaman dipandang.

### v1.6 — Fitur Nama Tamu (Customer Name) pada Struk & Checkout
- Penambahan input freetext `Nama Tamu: [...]` pada bottom sheet kasir (tersedia di tab "Pesanan" di bawah judul "Detail Pesanan" maupun di tab "Pratinjau & Bayar").
- Ukuran font judul "Detail Pesanan" dan "Pratinjau Struk & Pembayaran" diperkecil agar tampilan lebih ringkas dan hemat ruang.
- Field nama tamu disimpan ke database (`transactions.nama_pelanggan`) melalui Room Database Migration 12 ➔ 13.
- Baris `Nama Tamu: [nama]` tercetak dan tampil tepat di bawah nama kasir baik pada cetak baru, bagikan via WhatsApp/gambar, maupun cetak ulang (reprint) dari riwayat transaksi.
