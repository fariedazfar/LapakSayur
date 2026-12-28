package id.lapaksayur.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.util.List;

/** Omzet, biaya usaha, dan ringkasannya (FR-09, FR-10, BR-06, BR-07). */
@RunWith(RobolectricTestRunner.class)
public class KeuanganTest {

    private static final String KEMARIN = "2026-12-23";
    private static final String HARI_INI = "2026-12-24";
    private static final String BESOK = "2026-12-25";

    private LapakDatabase db;
    private LapakRepository repo;
    private KeuanganDao dao;

    @Before
    public void buka() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, LapakDatabase.class)
                .allowMainThreadQueries().build();
        repo = new LapakRepository(db);
        dao = db.keuanganDao();
    }

    @After
    public void tutup() {
        db.close();
    }

    /** Daftar belanja jahe tanggal hari ini, dibayar pada tanggal lain bila perlu. */
    private void beliJahe(String dibayar, long total) {
        repo.tambahSayuran("Jahe", "kg");
        long jahe = db.sayuranDao().cariNama("Jahe").id;
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanRencana(HARI_INI);
        long detail = db.belanjaDao().barang(HARI_INI).get(0).detailId;
        repo.simpanPembelian(0, detail, dibayar, 5, 21_000, total);
    }

    @Test
    public void omzetDanBiayaMasukRingkasan() { // AC-06, BR-07
        beliJahe(HARI_INI, 139_000);
        repo.simpanOmzet(HARI_INI, 500_000, "");
        repo.simpanPengeluaran(0, HARI_INI, "Bensin", 25_000, "");
        repo.simpanPengeluaran(0, HARI_INI, "Upah", 15_000, "Budi");

        RingkasanKeuangan r = dao.ringkasan(HARI_INI, HARI_INI);
        assertEquals(500_000, r.omzet);
        assertEquals(139_000, r.belanja);
        assertEquals(40_000, r.biaya);
        assertEquals(2, r.jumlahBiaya);
        assertEquals(321_000, r.selisih());
    }

    @Test
    public void ringkasanKosongBerartiOmzetBelumDiisi() {
        RingkasanKeuangan r = dao.ringkasan(HARI_INI, HARI_INI);
        assertEquals(0, r.hariOmzet);
        assertEquals(0, r.selisih());
        repo.simpanOmzet(HARI_INI, 0, "");
        assertEquals("omzet 0 tetap dianggap sudah diisi",
                1, dao.ringkasan(HARI_INI, HARI_INI).hariOmzet);
    }

    @Test
    public void belanjaDihitungPadaTanggalDibayar() {
        beliJahe(BESOK, 105_000);
        assertEquals(0, dao.ringkasan(HARI_INI, HARI_INI).belanja);
        assertEquals(105_000, dao.ringkasan(BESOK, BESOK).belanja);
        assertEquals(-105_000, dao.ringkasan(HARI_INI, BESOK).selisih());
    }

    @Test
    public void menyimpanOmzetLagiMenggantiYangLama() {
        repo.simpanOmzet(HARI_INI, 500_000, "ramai");
        repo.simpanOmzet(HARI_INI, 450_000, " ");
        List<KeuanganHarian> semua = dao.omzet(HARI_INI, HARI_INI);
        assertEquals(1, semua.size());
        assertEquals(450_000, semua.get(0).omzet);
        assertNull("catatan kosong disimpan sebagai null", semua.get(0).catatan);
    }

    @Test
    public void omzetBisaDihapus() {
        repo.simpanOmzet(HARI_INI, 500_000, "");
        repo.hapusOmzet(HARI_INI);
        repo.hapusOmzet(KEMARIN); // tidak ada, tidak boleh gagal
        assertEquals(0, dao.ringkasan(HARI_INI, HARI_INI).hariOmzet);
    }

    @Test
    public void periodeHanyaMemuatTanggalDiDalamnya() {
        repo.simpanOmzet(KEMARIN, 100_000, "");
        repo.simpanOmzet(HARI_INI, 200_000, "");
        repo.simpanOmzet(BESOK, 400_000, "");
        assertEquals(300_000, dao.ringkasan(KEMARIN, HARI_INI).omzet);
        List<KeuanganHarian> semua = dao.omzet(KEMARIN, HARI_INI);
        assertEquals("terbaru di atas", HARI_INI, semua.get(0).tanggal);
        assertEquals(2, semua.size());
    }

    @Test
    public void biayaBisaDiubahDanDihapus() {
        repo.simpanPengeluaran(0, HARI_INI, "Bensin", 25_000, "");
        long id = dao.pengeluaran(HARI_INI, HARI_INI).get(0).id;
        repo.simpanPengeluaran(id, HARI_INI, "Upah", 30_000, "Budi");
        List<Pengeluaran> semua = dao.pengeluaran(HARI_INI, HARI_INI);
        assertEquals(1, semua.size());
        assertEquals("Upah", semua.get(0).kategori);
        assertEquals(30_000, semua.get(0).nominal);
        assertEquals("Budi", semua.get(0).catatan);
        repo.hapusPengeluaran(id);
        assertTrue(dao.pengeluaran(HARI_INI, HARI_INI).isEmpty());
    }

    @Test
    public void angkaTidakValidDitolak() {
        assertThrows(IllegalArgumentException.class, () -> repo.simpanOmzet(HARI_INI, -1, ""));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpanPengeluaran(0, HARI_INI, "Bensin", 0, ""));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpanPengeluaran(0, HARI_INI, " ", 1_000, ""));
    }

    @Test
    public void riwayatStokDanPembelianTetapAdaSetelahSayuranDihapus() {
        beliJahe(BESOK, 100_000);
        repo.hapusSayuran(db.sayuranDao().cariNama("Jahe").id);

        RiwayatStok stok = db.stokDao().riwayat(HARI_INI, HARI_INI).get(0);
        assertEquals("Jahe", stok.nama);
        assertEquals(2, stok.stokSisa, 0);
        assertEquals(5, stok.dibeli, 0);
        assertTrue(db.stokDao().riwayat(BESOK, BESOK).isEmpty());

        RiwayatPembelian beli = db.belanjaDao().riwayat(BESOK, BESOK).get(0);
        assertEquals("Jahe", beli.nama);
        assertEquals("kg", beli.satuan);
        assertEquals(21_000, beli.hargaAktual);
        assertEquals("total yang dikoreksi", 100_000, beli.totalAktual);
        assertTrue(db.belanjaDao().riwayat(HARI_INI, HARI_INI).isEmpty());
    }

    @Test
    public void ringkasanBerandaMengikutiStokDanRencana() {
        for (String nama : new String[] {"Bayam", "Cabai", "Jahe"}) {
            repo.tambahSayuran(nama, "kg");
        }
        long bayam = db.sayuranDao().cariNama("Bayam").id;
        long cabai = db.sayuranDao().cariNama("Cabai").id;
        long jahe = db.sayuranDao().cariNama("Jahe").id;
        repo.simpanStok(bayam, HARI_INI, 3, 3);
        repo.simpanStok(cabai, HARI_INI, 5, 1);
        repo.simpanBarang(cabai, HARI_INI, 4, 40_000L);

        RingkasanBeranda r = ringkasanBeranda();
        assertEquals(3, r.sayuran);
        assertEquals(2, r.dihitung);
        assertEquals(1, r.kurang);
        assertEquals(1, r.cukup);
        assertEquals(1, r.barang);
        assertEquals(160_000, r.perkiraan);
        assertEquals(false, r.daftarTersimpan);

        repo.simpanStok(jahe, HARI_INI, 7, 2);
        assertEquals("jahe belum punya harga", 1, ringkasanBeranda().tanpaHarga);
        repo.simpanRencana(HARI_INI);
        assertTrue(ringkasanBeranda().daftarTersimpan);

        // Setelah dibeli, stoknya tidak lagi kurang.
        long detail = db.belanjaDao().barang(HARI_INI).get(0).detailId;
        repo.simpanPembelian(0, detail, BESOK, 4, 40_000, 160_000);
        assertEquals(1, ringkasanBeranda().kurang);
        assertEquals(2, ringkasanBeranda().cukup);

        // Daftar yang selesai tetap dianggap tersimpan walau stoknya dikoreksi.
        repo.ubahSelesai(HARI_INI, true);
        repo.tambahSayuran("Tomat", "kg");
        repo.simpanStok(db.sayuranDao().cariNama("Tomat").id, HARI_INI, 2, 0);
        assertTrue(ringkasanBeranda().daftarTersimpan);
    }

    private RingkasanBeranda ringkasanBeranda() {
        return RingkasanBeranda.dari(db.stokDao().daftar(HARI_INI),
                db.belanjaDao().rencana(HARI_INI));
    }
}
