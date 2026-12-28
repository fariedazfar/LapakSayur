package id.lapaksayur.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

/** Daftar belanja, status barang, dan pembelian aktual (FR-06 sampai FR-08, BR-04, BR-05). */
@RunWith(RobolectricTestRunner.class)
public class BelanjaTest {

    private static final String KEMARIN = "2026-12-23";
    private static final String HARI_INI = "2026-12-24";
    private static final String BESOK = "2026-12-25";

    private LapakDatabase db;
    private LapakRepository repo;
    private long jahe;

    @Before
    public void buka() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, LapakDatabase.class)
                .allowMainThreadQueries().build();
        repo = new LapakRepository(db);
        jahe = tambah("Jahe");
    }

    @After
    public void tutup() {
        db.close();
    }

    private long tambah(String nama) {
        repo.tambahSayuran(nama, "kg");
        return db.sayuranDao().cariNama(nama).id;
    }

    private BarisRencana rencana(long sayuranId, String tanggal) {
        for (BarisRencana x : db.belanjaDao().rencana(tanggal)) {
            if (x.sayuranId == sayuranId) {
                return x;
            }
        }
        throw new AssertionError("tidak ada di rencana");
    }

    private BarisBelanja satuBarang(String tanggal) {
        List<BarisBelanja> semua = db.belanjaDao().barang(tanggal);
        assertEquals(1, semua.size());
        return semua.get(0);
    }

    private BarisStok stokJahe(String tanggal) {
        return db.stokDao().daftar(tanggal).get(0);
    }

    /** Jahe sisa 2, target 7, harga Rp20.000, daftar sudah disimpan. */
    private long siapBelanja() {
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanBarang(jahe, HARI_INI, 5, 20_000L);
        repo.simpanRencana(HARI_INI);
        return satuBarang(HARI_INI).detailId;
    }

    @Test
    public void jumlahRencanaManualTersimpan() {
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanBarang(jahe, HARI_INI, 6.5, 20_000L);
        assertEquals(6.5, rencana(jahe, HARI_INI).jumlah(), 0);
        assertEquals(Long.valueOf(130_000), rencana(jahe, HARI_INI).estimasiBiaya());
        assertEquals("hitungan stok tidak ikut berubah",
                5, rencana(jahe, HARI_INI).kebutuhan(), 0);
        repo.simpanRencana(HARI_INI);
        assertEquals(6.5, satuBarang(HARI_INI).jumlahRencana, 0);
    }

    @Test
    public void menyimpanStokTanpaPerubahanTidakMenghapusJumlahManual() {
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanBarang(jahe, HARI_INI, 6, null);
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        assertEquals(6, rencana(jahe, HARI_INI).jumlah(), 0);
    }

    @Test
    public void drafDihitungUlangSaatStokBerubah() {
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanBarang(jahe, HARI_INI, 6, 20_000L);
        repo.simpanStok(jahe, HARI_INI, 7, 4);
        assertEquals(3, rencana(jahe, HARI_INI).jumlah(), 0);
        assertEquals(Long.valueOf(60_000), rencana(jahe, HARI_INI).estimasiBiaya());
    }

    @Test
    public void daftarYangSudahDisimpanTidakBerubahSendiri() {
        siapBelanja();
        assertTrue(rencana(jahe, HARI_INI).sudahTersimpan());
        repo.simpanStok(jahe, HARI_INI, 7, 4);
        assertEquals(5, satuBarang(HARI_INI).jumlahRencana, 0);
        assertEquals(3, rencana(jahe, HARI_INI).kebutuhan(), 0);
    }

    @Test
    public void sayuranBaruDihitungBisaMenyusulKeDaftar() {
        siapBelanja();
        long cabai = tambah("Cabai");
        repo.simpanStok(cabai, HARI_INI, 3, 1);
        assertFalse(rencana(cabai, HARI_INI).sudahTersimpan());
        repo.simpanRencana(HARI_INI);
        assertTrue(rencana(cabai, HARI_INI).sudahTersimpan());
        assertEquals(2, db.belanjaDao().barang(HARI_INI).size());
    }

    @Test
    public void barangTanpaStokBisaDitambahkan() {
        repo.simpanBarang(jahe, HARI_INI, 1, null);
        repo.simpanRencana(HARI_INI);
        BarisBelanja x = satuBarang(HARI_INI);
        assertEquals(1, x.jumlahRencana, 0);
        assertNull(x.stokSisa);
        assertNull(x.estimasiBiaya());
    }

    @Test
    public void barangDikeluarkanTidakMunculLagiSaatDisimpan() {
        long detail = siapBelanja();
        repo.ubahStatus(detail, DetailDaftarBelanja.TIDAK_TERSEDIA);
        repo.keluarkanBarang(jahe, HARI_INI);
        assertEquals(0, rencana(jahe, HARI_INI).jumlah(), 0);
        repo.simpanRencana(HARI_INI);
        assertTrue(db.belanjaDao().barang(HARI_INI).isEmpty());

        repo.simpanBarang(jahe, HARI_INI, 2, null);
        assertEquals(DetailDaftarBelanja.BELUM_DIBELI, satuBarang(HARI_INI).statusBeli);
    }

    @Test
    public void barangDrafYangBelumPernahDisimpanBisaDikeluarkan() {
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.keluarkanBarang(jahe, HARI_INI);
        assertEquals(0, rencana(jahe, HARI_INI).jumlah(), 0);
    }

    @Test
    public void statusTersimpanTanpaMenambahStok() { // AC-04, BR-04, BR-05
        long detail = siapBelanja();
        assertEquals(DetailDaftarBelanja.BELUM_DIBELI, satuBarang(HARI_INI).statusBeli);
        repo.ubahStatus(detail, DetailDaftarBelanja.SUDAH_DIBELI);
        assertEquals(DetailDaftarBelanja.SUDAH_DIBELI, satuBarang(HARI_INI).statusBeli);
        assertTrue(satuBarang(HARI_INI).perluDicatat());
        assertEquals(0, stokJahe(HARI_INI).dibeli, 0);
        assertEquals(Double.valueOf(2), stokJahe(HARI_INI).stokSetelahBelanja());
    }

    @Test
    public void statusAsingDitolak() {
        long detail = siapBelanja();
        assertThrows(IllegalArgumentException.class, () -> repo.ubahStatus(detail, "HILANG"));
    }

    @Test
    public void pembelianMenambahStokDanMengubahStatus() { // AC-05, BR-05
        long detail = siapBelanja();
        repo.simpanPembelian(0, detail, BESOK, 5, 21_000, 100_000);

        BarisBelanja x = satuBarang(HARI_INI);
        assertEquals(DetailDaftarBelanja.SUDAH_DIBELI, x.statusBeli);
        assertFalse(x.perluDicatat());
        assertEquals(5, x.dibeli, 0);
        assertEquals("total yang dikoreksi yang disimpan", 100_000, x.totalDibayar);
        assertEquals("harga perkiraan tetap", Long.valueOf(20_000), x.hargaEstimasi);

        assertEquals(Double.valueOf(7), stokJahe(HARI_INI).stokSetelahBelanja());
        assertEquals("sisa tidak diubah", 2, db.stokDao().cari(jahe, HARI_INI).stokSisa, 0);

        Pembelian p = db.belanjaDao().pembelian(detail).get(0);
        assertEquals(BESOK, p.tanggal);
        assertEquals(21_000, p.hargaAktual);
    }

    @Test
    public void beliDuaKaliDijumlahkanLaluSatuDihapus() {
        long detail = siapBelanja();
        repo.simpanPembelian(0, detail, BESOK, 0.1, 20_000, 2_000);
        repo.simpanPembelian(0, detail, BESOK, 0.2, 22_000, 4_400);
        assertEquals(Double.valueOf(2.3), stokJahe(HARI_INI).stokSetelahBelanja());
        assertEquals(6_400, satuBarang(HARI_INI).totalDibayar);

        repo.hapusPembelian(db.belanjaDao().pembelian(detail).get(0).id);
        assertEquals(1, db.belanjaDao().pembelian(detail).size());
        assertEquals(1, satuBarang(HARI_INI).kaliBeli);
    }

    @Test
    public void pembelianBisaDiubahTanpaMenggandakan() {
        long detail = siapBelanja();
        repo.simpanPembelian(0, detail, BESOK, 5, 21_000, 105_000);
        long id = db.belanjaDao().pembelian(detail).get(0).id;
        repo.simpanPembelian(id, detail, HARI_INI, 4, 20_000, 80_000);
        List<Pembelian> semua = db.belanjaDao().pembelian(detail);
        assertEquals(1, semua.size());
        assertEquals(4, semua.get(0).jumlahAktual, 0);
        assertEquals(80_000, semua.get(0).totalAktual);
        assertEquals(HARI_INI, semua.get(0).tanggal);
    }

    @Test
    public void pembelianTidakValidDitolakDanStatusTetap() {
        long detail = siapBelanja();
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpanPembelian(0, detail, BESOK, 0, 20_000, 0));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpanPembelian(0, detail, BESOK, 1, -1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> repo.simpanPembelian(0, detail, BESOK, 1, 1, -1));
        assertEquals(DetailDaftarBelanja.BELUM_DIBELI, satuBarang(HARI_INI).statusBeli);
    }

    @Test
    public void barangYangSudahDibeliTidakBisaTidakTersediaAtauDikeluarkan() {
        long detail = siapBelanja();
        repo.simpanPembelian(0, detail, BESOK, 5, 20_000, 100_000);
        assertThrows(IllegalStateException.class,
                () -> repo.ubahStatus(detail, DetailDaftarBelanja.TIDAK_TERSEDIA));
        assertThrows(IllegalStateException.class, () -> repo.keluarkanBarang(jahe, HARI_INI));
    }

    @Test
    public void daftarSelesaiTerkunciSampaiDibukaLagi() {
        long detail = siapBelanja();
        repo.ubahSelesai(HARI_INI, true);
        assertThrows(IllegalStateException.class,
                () -> repo.simpanPembelian(0, detail, BESOK, 5, 20_000, 100_000));
        assertThrows(IllegalStateException.class,
                () -> repo.ubahStatus(detail, DetailDaftarBelanja.SEDANG_DICARI));
        assertThrows(IllegalStateException.class,
                () -> repo.simpanBarang(jahe, HARI_INI, 1, null));
        assertThrows(IllegalStateException.class, () -> repo.simpanRencana(HARI_INI));

        repo.ubahSelesai(HARI_INI, false);
        repo.simpanPembelian(0, detail, BESOK, 5, 20_000, 100_000);
        assertEquals(1, satuBarang(HARI_INI).kaliBeli);
    }

    @Test
    public void hargaAwalDariPembelianTerakhir() {
        repo.simpanStok(jahe, KEMARIN, 7, 2);
        repo.simpanBarang(jahe, KEMARIN, 5, 20_000L);
        repo.simpanRencana(KEMARIN);
        repo.simpanPembelian(0, satuBarang(KEMARIN).detailId, HARI_INI, 5, 23_000, 115_000);
        repo.simpanStok(jahe, HARI_INI, 7, 5);
        assertEquals(Long.valueOf(46_000), rencana(jahe, HARI_INI).estimasiBiaya());
    }

    @Test
    public void daftarTerbaruMengabaikanDraf() {
        assertNull(repo.tanggalDaftarTerbaru());
        repo.simpanStok(jahe, KEMARIN, 7, 2);
        repo.simpanRencana(KEMARIN);
        repo.simpanBarang(jahe, HARI_INI, 5, null);
        assertEquals(KEMARIN, repo.tanggalDaftarTerbaru());
        repo.simpanRencana(HARI_INI);
        assertEquals(HARI_INI, repo.tanggalDaftarTerbaru());
    }

    @Test
    public void sayuranDihapusHilangDariDaftarKecualiSudahDibeli() {
        long detail = siapBelanja();
        long cabai = tambah("Cabai");
        repo.simpanBarang(cabai, HARI_INI, 1, null);
        repo.simpanPembelian(0, detail, BESOK, 5, 20_000, 100_000);
        repo.hapusSayuran(jahe);
        repo.hapusSayuran(cabai);
        assertEquals("Jahe", satuBarang(HARI_INI).nama);
    }
}
