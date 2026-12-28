package id.lapaksayur.data;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import java.util.Arrays;
import java.util.List;

import id.lapaksayur.logika.HitungBelanja;
import id.lapaksayur.logika.Tanggal;

/**
 * Aturan penyimpanan. Metode selain amati* mengakses database secara langsung,
 * jadi panggil dari luar thread utama.
 */
public class LapakRepository {

    public enum HasilSimpan { TERSIMPAN, DIAKTIFKAN_LAGI, NAMA_SUDAH_ADA, SATUAN_TERKUNCI }

    /** Keadaan daftar belanja besok, dipakai pengingat malam. */
    public enum Persiapan { BELUM_ADA_SAYURAN, HITUNG_SISA, SIMPAN_DAFTAR, SIAP }

    private static final List<String> SEMUA_STATUS = Arrays.asList(
            DetailDaftarBelanja.BELUM_DIBELI, DetailDaftarBelanja.SEDANG_DICARI,
            DetailDaftarBelanja.SUDAH_DIBELI, DetailDaftarBelanja.TIDAK_TERSEDIA);

    private final LapakDatabase db;
    private final SayuranDao sayuranDao;
    private final StokDao stokDao;
    private final BelanjaDao belanjaDao;
    private final KeuanganDao keuanganDao;

    public LapakRepository(LapakDatabase db) {
        this.db = db;
        sayuranDao = db.sayuranDao();
        stokDao = db.stokDao();
        belanjaDao = db.belanjaDao();
        keuanganDao = db.keuanganDao();
    }

    // Sayuran (FR-02)

    public LiveData<List<Sayuran>> amatiSayuran() {
        return sayuranDao.amatiAktif();
    }

    public boolean satuanTerkunci(long id) {
        return sayuranDao.punyaRiwayat(id);
    }

    public HasilSimpan tambahSayuran(String nama, String satuan) {
        return db.runInTransaction(() -> {
            Sayuran lama = sayuranDao.cariNama(nama);
            if (lama == null) {
                Sayuran baru = new Sayuran();
                baru.nama = nama;
                baru.satuan = satuan;
                sayuranDao.tambah(baru);
                return HasilSimpan.TERSIMPAN;
            }
            if (lama.statusAktif) {
                return HasilSimpan.NAMA_SUDAH_ADA;
            }
            // Pernah dihapus: hidupkan lagi dengan satuan lama agar riwayatnya tetap benar.
            lama.statusAktif = true;
            sayuranDao.ubah(lama);
            return HasilSimpan.DIAKTIFKAN_LAGI;
        });
    }

    public HasilSimpan ubahSayuran(long id, String nama, String satuan) {
        return db.runInTransaction(() -> {
            Sayuran senama = sayuranDao.cariNama(nama);
            if (senama != null && senama.id != id) {
                return HasilSimpan.NAMA_SUDAH_ADA;
            }
            Sayuran s = sayuranDao.cari(id);
            // BR-02: riwayat 7 kg tidak boleh berubah arti menjadi 7 ikat.
            if (!s.satuan.equals(satuan) && sayuranDao.punyaRiwayat(id)) {
                return HasilSimpan.SATUAN_TERKUNCI;
            }
            s.nama = nama;
            s.satuan = satuan;
            sayuranDao.ubah(s);
            return HasilSimpan.TERSIMPAN;
        });
    }

    /** Sayuran yang punya riwayat hanya dinonaktifkan. */
    public void hapusSayuran(long id) {
        db.runInTransaction(() -> {
            Sayuran s = sayuranDao.cari(id);
            if (s == null) {
                return;
            }
            if (sayuranDao.punyaRiwayat(id)) {
                s.statusAktif = false;
                sayuranDao.ubah(s);
            } else {
                sayuranDao.hapus(s);
            }
        });
    }

    // Stok harian (FR-03)

    public LiveData<List<BarisStok>> amatiStok(String tanggal) {
        return stokDao.amati(tanggal);
    }

    public List<BarisStok> daftarStok(String tanggal) {
        return stokDao.daftar(tanggal);
    }

    public void simpanStok(long sayuranId, String tanggal, double target, double sisa) {
        if (target < 0 || sisa < 0) {
            throw new IllegalArgumentException("Stok tidak boleh negatif");
        }
        db.runInTransaction(() -> {
            StokHarian stok = stokDao.cari(sayuranId, tanggal);
            boolean baru = stok == null;
            if (baru) {
                stok = new StokHarian();
                stok.sayuranId = sayuranId;
                stok.tanggal = tanggal;
            }
            boolean berubah = baru || stok.targetStok != target || stok.stokSisa != sisa;
            stok.targetStok = target;
            stok.stokSisa = sisa;
            if (baru) {
                stokDao.tambah(stok);
            } else {
                stokDao.ubah(stok);
            }
            if (berubah) {
                hitungUlangDraf(sayuranId, tanggal, HitungBelanja.kebutuhan(target, sisa));
            }
        });
    }

    /** Daftar yang masih DRAF mengikuti stok. Daftar yang sudah disimpan tidak berubah sendiri. */
    private void hitungUlangDraf(long sayuranId, String tanggal, double kebutuhan) {
        DaftarBelanja daftar = belanjaDao.cariDaftar(tanggal);
        if (daftar == null || !DaftarBelanja.DRAF.equals(daftar.statusDaftar)) {
            return;
        }
        DetailDaftarBelanja detail = belanjaDao.cariDetail(daftar.id, sayuranId);
        if (detail != null) {
            detail.jumlahRencana = kebutuhan;
            belanjaDao.ubahDetail(detail);
        }
    }

    // Rencana belanja (FR-04 sampai FR-06)

    public LiveData<List<BarisRencana>> amatiRencana(String tanggal) {
        return belanjaDao.amatiRencana(tanggal);
    }

    /** Menambah barang ke daftar, atau mengubah jumlah dan perkiraan harganya. */
    public void simpanBarang(long sayuranId, String tanggal, double jumlah,
                             @Nullable Long harga) {
        if (jumlah <= 0 || (harga != null && harga < 0)) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0, harga minimal 0");
        }
        db.runInTransaction(() ->
                simpanDetail(daftarTerbuka(tanggal), sayuranId, jumlah, harga));
    }

    /** Jumlah 0 berarti tidak perlu dibeli, jadi barang hilang dari daftar. */
    public void keluarkanBarang(long sayuranId, String tanggal) {
        db.runInTransaction(() -> {
            DaftarBelanja daftar = daftarTerbuka(tanggal);
            DetailDaftarBelanja detail = belanjaDao.cariDetail(daftar.id, sayuranId);
            if (detail == null) {
                simpanDetail(daftar, sayuranId, 0, null);
                return;
            }
            if (punyaPembelian(detail.id)) {
                throw new IllegalStateException("Barang sudah punya pembelian");
            }
            detail.jumlahRencana = 0;
            detail.statusBeli = DetailDaftarBelanja.BELUM_DIBELI;
            belanjaDao.ubahDetail(detail);
        });
    }

    /** Menyalin rencana ke daftar belanja, lalu daftarnya siap dipakai di pasar. */
    public void simpanRencana(String tanggal) {
        db.runInTransaction(() -> {
            DaftarBelanja daftar = daftarTerbuka(tanggal);
            for (BarisRencana baris : belanjaDao.rencana(tanggal)) {
                if (baris.jumlah() > 0) {
                    simpanDetail(daftar, baris.sayuranId, baris.jumlah(), baris.harga());
                }
            }
            daftar.statusDaftar = DaftarBelanja.BELANJA;
            belanjaDao.ubahDaftar(daftar);
        });
    }

    /**
     * Belanja besok memakai daftar dari stok hari ini, jadi aturannya sama dengan centang di
     * Beranda. Daftar yang sengaja dibuat pada tanggal besok juga dihitung.
     */
    public Persiapan persiapanBesok(String hariIni) {
        RingkasanBeranda r = ringkasan(hariIni);
        if (r.sayuran == 0) {
            return Persiapan.BELUM_ADA_SAYURAN;
        }
        if (r.daftarBeres() || ringkasan(Tanggal.geser(hariIni, 1)).daftarBeres()) {
            return Persiapan.SIAP;
        }
        return r.barang > 0 ? Persiapan.SIMPAN_DAFTAR : Persiapan.HITUNG_SISA;
    }

    private RingkasanBeranda ringkasan(String tanggal) {
        return RingkasanBeranda.dari(stokDao.daftar(tanggal), belanjaDao.rencana(tanggal));
    }

    // Daftar belanja dan status barang (FR-06, FR-07)

    public LiveData<DaftarBelanja> amatiDaftar(String tanggal) {
        return belanjaDao.amatiDaftar(tanggal);
    }

    public LiveData<List<BarisBelanja>> amatiBarang(String tanggal) {
        return belanjaDao.amatiBarang(tanggal);
    }

    public BarisBelanja satuBarang(long detailId) {
        return belanjaDao.satuBarang(detailId);
    }

    /** Null bila belum ada daftar yang disimpan. */
    @Nullable
    public String tanggalDaftarTerbaru() {
        return belanjaDao.tanggalTerbaru();
    }

    /** BR-04, BR-05: status hanya tanda centang. Stok tidak berubah di sini. */
    public void ubahStatus(long detailId, String status) {
        if (!SEMUA_STATUS.contains(status)) {
            throw new IllegalArgumentException("Status tidak dikenal: " + status);
        }
        db.runInTransaction(() -> {
            DetailDaftarBelanja detail = detailTerbuka(detailId);
            if (DetailDaftarBelanja.TIDAK_TERSEDIA.equals(status) && punyaPembelian(detailId)) {
                throw new IllegalStateException("Barang sudah punya pembelian");
            }
            detail.statusBeli = status;
            belanjaDao.ubahDetail(detail);
        });
    }

    /** Menutup daftar, atau membukanya lagi bila ada yang perlu diperbaiki. */
    public void ubahSelesai(String tanggal, boolean selesai) {
        db.runInTransaction(() -> {
            DaftarBelanja daftar = belanjaDao.cariDaftar(tanggal);
            daftar.statusDaftar = selesai ? DaftarBelanja.SELESAI : DaftarBelanja.BELANJA;
            belanjaDao.ubahDaftar(daftar);
        });
    }

    // Pembelian aktual (FR-08)

    public List<Pembelian> daftarPembelian(long detailId) {
        return belanjaDao.pembelian(detailId);
    }

    @Nullable
    public Pembelian cariPembelian(long id) {
        return belanjaDao.cariPembelian(id);
    }

    /**
     * Mencatat pembelian (id 0) atau memperbaiki yang lama, sekaligus menandai barangnya
     * Sudah Dibeli. Stok bertambah sendiri karena dihitung dari tabel pembelian.
     */
    public void simpanPembelian(long id, long detailId, String tanggal, double jumlah,
                                long harga, long total) {
        if (jumlah <= 0 || harga < 0 || total < 0) {
            throw new IllegalArgumentException("Jumlah harus lebih dari 0, uang minimal 0");
        }
        db.runInTransaction(() -> {
            DetailDaftarBelanja detail = detailTerbuka(detailId);
            Pembelian p = id == 0 ? new Pembelian() : belanjaDao.cariPembelian(id);
            p.detailId = detailId;
            p.tanggal = tanggal;
            p.jumlahAktual = jumlah;
            p.hargaAktual = harga;
            p.totalAktual = total;
            if (id == 0) {
                belanjaDao.tambahPembelian(p);
            } else {
                belanjaDao.ubahPembelian(p);
            }
            detail.statusBeli = DetailDaftarBelanja.SUDAH_DIBELI;
            belanjaDao.ubahDetail(detail);
        });
    }

    /** Statusnya tetap Sudah Dibeli, sehingga layar meminta harganya dicatat lagi. */
    public void hapusPembelian(long id) {
        db.runInTransaction(() -> {
            Pembelian p = belanjaDao.cariPembelian(id);
            if (p != null) {
                detailTerbuka(p.detailId);
                belanjaDao.hapusPembelian(p);
            }
        });
    }

    // Omzet dan biaya usaha (FR-09)

    public LiveData<RingkasanKeuangan> amatiRingkasan(String mulai, String akhir) {
        return keuanganDao.amatiRingkasan(mulai, akhir);
    }

    public LiveData<List<KeuanganHarian>> amatiOmzet(String mulai, String akhir) {
        return keuanganDao.amatiOmzet(mulai, akhir);
    }

    public LiveData<List<Pengeluaran>> amatiPengeluaran(String mulai, String akhir) {
        return keuanganDao.amatiPengeluaran(mulai, akhir);
    }

    /** Satu tanggal punya satu omzet, jadi menyimpan lagi berarti mengganti yang lama. */
    public void simpanOmzet(String tanggal, long omzet, String catatan) {
        if (omzet < 0) {
            throw new IllegalArgumentException("Omzet minimal 0");
        }
        db.runInTransaction(() -> {
            KeuanganHarian k = keuanganDao.cariOmzet(tanggal);
            boolean baru = k == null;
            if (baru) {
                k = new KeuanganHarian();
                k.tanggal = tanggal;
            }
            k.omzet = omzet;
            k.catatan = kosongJadiNull(catatan);
            if (baru) {
                keuanganDao.tambahOmzet(k);
            } else {
                keuanganDao.ubahOmzet(k);
            }
        });
    }

    public void hapusOmzet(String tanggal) {
        keuanganDao.hapusOmzet(tanggal);
    }

    /** Mencatat biaya baru (id 0) atau memperbaiki yang lama. */
    public void simpanPengeluaran(long id, String tanggal, String kategori, long nominal,
                                  String catatan) {
        if (nominal <= 0 || kategori.trim().isEmpty()) {
            throw new IllegalArgumentException("Kategori wajib diisi, biaya harus lebih dari 0");
        }
        Pengeluaran p = new Pengeluaran();
        p.id = id;
        p.tanggal = tanggal;
        p.kategori = kategori;
        p.nominal = nominal;
        p.catatan = kosongJadiNull(catatan);
        if (id == 0) {
            keuanganDao.tambahPengeluaran(p);
        } else {
            keuanganDao.ubahPengeluaran(p);
        }
    }

    public void hapusPengeluaran(long id) {
        keuanganDao.hapusPengeluaran(id);
    }

    @Nullable
    private static String kosongJadiNull(String teks) {
        return teks.trim().isEmpty() ? null : teks.trim();
    }

    // Riwayat (FR-10)

    public LiveData<List<RiwayatStok>> amatiRiwayatStok(String mulai, String akhir) {
        return stokDao.amatiRiwayat(mulai, akhir);
    }

    public LiveData<List<RiwayatPembelian>> amatiRiwayatPembelian(String mulai, String akhir) {
        return belanjaDao.amatiRiwayat(mulai, akhir);
    }

    private boolean punyaPembelian(long detailId) {
        return !belanjaDao.pembelian(detailId).isEmpty();
    }

    private DetailDaftarBelanja detailTerbuka(long detailId) {
        DetailDaftarBelanja detail = belanjaDao.detailDenganId(detailId);
        pastikanTerbuka(belanjaDao.daftarDenganId(detail.daftarId));
        return detail;
    }

    /** Daftar tanggal itu, dibuat sebagai DRAF bila belum ada. */
    private DaftarBelanja daftarTerbuka(String tanggal) {
        DaftarBelanja daftar = belanjaDao.cariDaftar(tanggal);
        if (daftar == null) {
            daftar = new DaftarBelanja();
            daftar.tanggal = tanggal;
            daftar.id = belanjaDao.tambahDaftar(daftar);
        }
        pastikanTerbuka(daftar);
        return daftar;
    }

    private static void pastikanTerbuka(DaftarBelanja daftar) {
        if (DaftarBelanja.SELESAI.equals(daftar.statusDaftar)) {
            throw new IllegalStateException("Daftar sudah selesai, buka lagi dulu");
        }
    }

    private void simpanDetail(DaftarBelanja daftar, long sayuranId, double jumlah,
                              @Nullable Long harga) {
        DetailDaftarBelanja detail = belanjaDao.cariDetail(daftar.id, sayuranId);
        boolean baru = detail == null;
        if (baru) {
            detail = new DetailDaftarBelanja();
            detail.daftarId = daftar.id;
            detail.sayuranId = sayuranId;
        }
        detail.jumlahRencana = jumlah;
        detail.hargaEstimasi = harga;
        if (baru) {
            belanjaDao.tambahDetail(detail);
        } else {
            belanjaDao.ubahDetail(detail);
        }
    }
}
