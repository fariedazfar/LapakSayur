# LapakSayur

Aplikasi Android offline untuk pedagang sayur. Versi 0.5 berisi semua fitur utama di PRD
(FR-01 sampai FR-10): beranda, data sayuran, stok harian, rencana dan daftar belanja,
pembelian, omzet, biaya usaha, laporan, dan riwayat. Ditambah pengingat malam bila daftar
belanja besok belum siap, serta pencarian nama sayur dan filter tanggal.

Data dari versi 0.1 sampai 0.4 tetap ada setelah diperbarui. Jangan hapus aplikasi dari HP,
karena datanya ikut terhapus. Jika Android Studio menawarkan **uninstall**, pilih **Cancel**.

## Membuka pertama kali

Perlu Android Studio Narwhal 3 Feature Drop (2025.1.3) atau lebih baru, dan HP atau emulator
Android 7.0 ke atas. Gradle Sync pertama butuh internet. Jika diminta memasang Android SDK
Platform 36, setujui.

Uji otomatis: `./gradlew testDebugUnitTest` (Windows: `gradlew.bat testDebugUnitTest`).

## Mencoba contoh jahe

1. **Data sayuran > Tambah sayuran**: Jahe, satuan kg.
2. Di **Stok harian**, ketuk Jahe, isi sisa 2 dan target 7. Hasilnya 5 kg. Simpan.
3. **Lihat rencana belanja**, ketuk Jahe, isi harga 20000. Totalnya Rp100.000.
   Jumlahnya juga bisa diubah di sini.
4. **Simpan daftar belanja**. Ketuk **Belum dibeli**, pilih **Sudah dibeli**, lalu
   **Lanjut catat harga beli**.
5. Isi harga 21000. Totalnya Rp105.000 dan stoknya menjadi 7 kg. Simpan.
6. **Selesai belanja**. Layar stok menampilkan sisa 2 kg, beli 5 kg, stok 7 kg.

7. Buka **Keuangan**, ketuk **Catat omzet**, isi 500000. Ketuk **Tambah biaya**, isi 25000.
   Hasilnya Rp500.000 - Rp105.000 - Rp25.000 = Rp370.000.
8. Buka **Laporan** untuk melihat jumlah dan grafiknya, lalu **Lihat riwayat**.

## Susunan kode

- `logika`: rumus, pembacaan angka, tanggal. Tidak bergantung pada Android.
- `data`: tabel, query, dan aturan penyimpanan Room.
- `ui`: layar dan dialog. `MenuBawah` mengatur lima tombol di bawah.
- `pengingat`: alarm dan notifikasi malam.
- `app/schemas`: skema database tiap versi, dibutuhkan saat membuat migrasi.

## Aturan yang dipakai

- Status Sudah Dibeli tidak menambah stok. Stok bertambah setelah pembelian disimpan (BR-05).
- Stok setelah belanja = sisa + pembelian. Angka sisa tidak diubah.
- Harga diketik per satuan. Total dihitung otomatis dan boleh dikoreksi.
- Sebelum daftar disimpan, mengubah stok menghitung ulang jumlahnya. Setelah disimpan,
  jumlahnya tidak berubah sendiri; layar Rencana hanya menampilkan hitungan stok terbaru.
- Barang yang sudah punya pembelian tidak bisa dikeluarkan atau diberi status Tidak Tersedia.
- Daftar yang selesai terkunci, tetapi bisa dibuka lagi.
- Uang masuk dikurangi uang keluar = omzet - pembelian sayur - biaya usaha, menurut tanggal
  dibayar. Ini bukan keuntungan.
- Satu tanggal punya satu omzet, tetapi boleh punya banyak biaya usaha.

## Pengingat malam

1. `PengaturanPengingat` menyimpan pilihan nyala/mati dan jamnya.
2. `JadwalPengingat` menitipkan alarm ke Android.
3. `PengingatReceiver` dibangunkan pada jam itu, lalu memeriksa daftar belanja lewat
   `LapakRepository.persiapanBesok`.
4. `NotifikasiPengingat` menampilkan notifikasi bila daftarnya belum siap.

## Pencarian dan filter

1. `KotakCari` memberi tahu layar setiap kali satu huruf diketik.
2. Layar memanggil `tampilkan`, yang memeriksa tiap nama dengan `Cari.cocok`. Data yang
   disaring sudah ada di layar, jadi database tidak dibaca ulang.
3. Di Riwayat, tombol Hari ini, 7 hari, Bulan ini, dan Pilih tanggal mengganti `Periode`.
   Setelah periodenya berganti, barulah database dibaca lagi untuk rentang itu.
4. Jumlah di kanan atas Riwayat mengikuti hasil pencarian. Omzet dan biaya tidak punya nama
   sayur, jadi di sana hanya ada filter tanggal.

## Tebakan yang belum disetujui

- Pengingat jam 20.00, bisa diganti, dan bisa terlambat sampai satu jam.
- Daftar besok dianggap siap bila daftar dari stok hari ini sudah disimpan, semua stok cukup,
  atau sudah ada daftar bertanggal besok.
- Android minimum 7.0 (`minSdk 24`).
- Nama paket `id.lapaksayur`. Sulit diganti setelah aplikasi terbit.
- Jumlah boleh pecahan sampai 3 angka desimal; harga dalam rupiah bulat.
- Satu catatan stok per sayuran per tanggal, dan satu daftar belanja per tanggal stok.
- Target terakhir muncul sebagai isian awal pada tanggal berikutnya. Harga awal diambil dari
  pembelian terakhir, atau perkiraan terakhir jika belum pernah dibeli.
- Barang tambahan saat belanja dicatat dengan jumlah rencananya sendiri, bukan 0.
- Satuan dikunci setelah sayuran punya catatan stok.
- Sayuran yang punya riwayat hanya disembunyikan saat dihapus.
- Pilihan biaya usaha: Bensin, Retribusi pasar, Kantong plastik, Upah, Lainnya.
- Cadangan otomatis Android ke cloud dimatikan.

## Belum ada

Cadangan data.
