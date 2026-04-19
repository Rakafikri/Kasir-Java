# Aplikasi Kasir (Point of Sale)

Aplikasi desktop berbasis Java Swing yang dirancang untuk memudahkan manajemen penjualan, inventori barang, dan pelaporan pada toko atau bisnis ritel. Project ini dibangun menggunakan IDE Apache NetBeans (Java Ant).

## 🚀 Fitur Utama

- **Sistem Login**: Akses aman ke dalam sistem.
- **Dashboard Kasir**: Tampilan metrik dan navigasi cepat.
- **Manajemen Barang (Inventaris)**: Tambah, edit, hapus, dan kelola stok barang.
- **Transaksi Penjualan**: Antarmuka mesin kasir (Point of Sale) untuk memproses pembelian pelanggan.
- **Laporan Data**: Laporan lengkap untuk transaksi, serta mendukung pengolahan data menggunakan format Excel (Apache POI).
- **Dukungan Barcode**: Mendukung pemindaian dan pembuatan barcode produk (ZXing & Webcam Capture).
- **Pemilihan Tanggal Otomatis**: Mendukung input penanggalan yang interaktif di UI (JCalendar).

## 🛠️ Teknologi & Library yang Digunakan

Aplikasi ini dibangun menggunakan Java dan beberapa library pihak ketiga (terdapat di folder `lib/`):

- **Java Swing** - GUI Toolkit bawaan Java.
- **MySQL Connector/J (v9.5.0)** - Driver untuk koneksi ke database MySQL.
- **JCalendar (v1.4)** - Komponen kalender untuk Java Swing.
- **Apache POI (v5.2.3)** - Library untuk memproses dokumen Microsoft Office (seperti ekspor/impor ke `.xls` atau `.xlsx`).
- **ZXing** - Library untuk memproses barcode (scan & generate).
- **Webcam Capture** - Mengakses web camera untuk kebutuhan scan barcode langsung dari aplikasi.
- **SLF4J** - Komponen logging Java.

## 📂 Struktur Project

```text
Kasir/
├── build/                 # Hasil kompilasi code (class files)
├── dist/                  # Hasil build JAR siap pakai
├── lib/                   # File dependency/library (.jar) dan file database (.sql)
├── nbproject/             # File konfigurasi dari NetBeans IDE
│
├── src/                   # Source code Java
│   ├── config/            # Package konfigurasi dasar
│   │   └── KoneksiDB.java # Kelas penghubung Java ke database MySQL
│   │
│   └── kasir/             # Package utama (View & Controller)
│       ├── Kasir.java           # Main Class (Entry Point)
│       ├── JFrameLogin.java     # GUI Login
│       ├── JFrameDashboard.java # GUI Dashboard utama
│       ├── JFrameBarang.java    # GUI Manajemen Barang
│       ├── JFrameTransaksi.java # GUI Transaksi Penjualan
│       └── JFrameLaporan.java   # GUI Laporan (Report)
│
└── README.md              # File referensi ini
```

## ⚙️ Prasyarat Instalasi

Sebelum menjalankan project ini, pastikan sistem Anda telah terpasang:

1. **Java Development Kit (JDK)** - Minimum versi 8 atau versi terbaru.
2. **NetBeans IDE** - (Direkomendasikan untuk pengembangan dan pengelolaan GUI form `.form`).
3. **Database Server MySQL** - Bisa menggunakan XAMPP, WAMP, Laragon, MAMP, atau MySQL installer.

## 💻 Cara Instalasi & Penggunaan

1. **Persiapkan Database:**
   - Buka MySQL atau jalankan phpMyAdmin lewat XAMPP/WAMP.
   - Buat database baru dengan nama: `db_kasir_toko`.
     *(Catatan: Anda dapat mengubah nama ini nanti di class `KoneksiDB.java` jika diinginkan).*
   - Lakukan impor (Import) database di dalam root folder `lib/` (Pilih salah satu, misalnya file `db_kasir_with_data_dummy.sql` agar langsung memiliki data semu).
   
2. **Buka Project:**
   - Jalankan **Apache NetBeans IDE**.
   - Pilih *File > Open Project* dan arahkan ke folder `Kasir`.

3. **Set Up Library (Jika diperlukan):**
   - Pastikan seluruh file `.jar` yang ada pada menu folder `lib/` terpanggil dengan benar pada project *Libraries* di IDE.
   - Apabila ada error "Library not found", klik kanan project di rekapitalisasi tab *Libraries* untuk re-add semua file di directory `lib/`.

4. **Jalankan Aplikasi:**
   - Temukan file `Kasir.java` yang merupakan _Main Class_ di dalam package `kasir`.
   - Lakukan *Run File* (klik Kanan `->` Run), atau tekan tombol `F6` pada NetBeans.

---
*Dibuat untuk mempermudah operasional kasir bisnis ritel dengan Java Swing NetBeans.*
