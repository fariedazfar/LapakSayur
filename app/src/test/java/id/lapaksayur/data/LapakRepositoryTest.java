package id.lapaksayur.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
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

import id.lapaksayur.data.LapakRepository.HasilSimpan;

@RunWith(RobolectricTestRunner.class)
public class LapakRepositoryTest {

    private static final String KEMARIN = "2026-12-23";
    private static final String HARI_INI = "2026-12-24";

    private LapakDatabase db;
    private LapakRepository repo;

    @Before
    public void buka() {
        Context context = ApplicationProvider.getApplicationContext();
        db = Room.inMemoryDatabaseBuilder(context, LapakDatabase.class)
                .allowMainThreadQueries().build();
        repo = new LapakRepository(db);
    }

    @After
    public void tutup() {
        db.close();
    }

    private long tambah(String nama, String satuan) {
        assertEquals(HasilSimpan.TERSIMPAN, repo.tambahSayuran(nama, satuan));
        return db.sayuranDao().cariNama(nama).id;
    }

    private BarisRencana satuRencana(String tanggal) {
        List<BarisRencana> semua = db.belanjaDao().rencana(tanggal);
        assertEquals(1, semua.size());
        return semua.get(0);
    }

    @Test
    public void contohJaheDariPrd() { // AC-01, AC-02, AC-03
        long jahe = tambah("Jahe", "kg");
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        assertEquals(5, satuRencana(HARI_INI).kebutuhan(), 0);
        assertNull(satuRencana(HARI_INI).estimasiBiaya());

        repo.simpanBarang(jahe, HARI_INI, 5, 20_000L);
        assertEquals(Long.valueOf(100_000), satuRencana(HARI_INI).estimasiBiaya());
        assertFalse(satuRencana(HARI_INI).sudahTersimpan());
        repo.simpanRencana(HARI_INI);
        assertTrue(satuRencana(HARI_INI).sudahTersimpan());
    }

    @Test
    public void namaSamaBedaHurufBesarDitolak() {
        tambah("Jahe", "kg");
        assertEquals(HasilSimpan.NAMA_SUDAH_ADA, repo.tambahSayuran("jahe", "ikat"));
        long cabai = tambah("Cabai", "kg");
        assertEquals(HasilSimpan.NAMA_SUDAH_ADA, repo.ubahSayuran(cabai, "JAHE", "kg"));
        assertEquals(HasilSimpan.TERSIMPAN, repo.ubahSayuran(cabai, "cabai", "ons"));
    }

    @Test
    public void satuanTerkunciSetelahAdaRiwayat() {
        long jahe = tambah("Jahe", "kg");
        assertFalse(repo.satuanTerkunci(jahe));
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        assertTrue(repo.satuanTerkunci(jahe));
        assertEquals(HasilSimpan.SATUAN_TERKUNCI, repo.ubahSayuran(jahe, "Jahe", "ikat"));
        assertEquals("kg", db.sayuranDao().cari(jahe).satuan);
        assertEquals(HasilSimpan.TERSIMPAN, repo.ubahSayuran(jahe, "Jahe merah", "kg"));
    }

    @Test
    public void hapusMenjagaRiwayatDanBisaDihidupkanLagi() {
        long bayam = tambah("Bayam", "ikat");
        repo.hapusSayuran(bayam);
        assertNull(db.sayuranDao().cari(bayam));

        long jahe = tambah("Jahe", "kg");
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.hapusSayuran(jahe);
        assertFalse(db.sayuranDao().cari(jahe).statusAktif);
        assertNotNull(db.stokDao().cari(jahe, HARI_INI));
        assertTrue(db.belanjaDao().rencana(HARI_INI).isEmpty());

        assertEquals(HasilSimpan.DIAKTIFKAN_LAGI, repo.tambahSayuran("jahe", "ikat"));
        assertEquals("kg", db.sayuranDao().cari(jahe).satuan);
        assertEquals(1, db.belanjaDao().rencana(HARI_INI).size());
    }

    @Test
    public void stokTanggalSamaDiperbaruiBukanDigandakan() {
        long jahe = tambah("Jahe", "kg");
        repo.simpanStok(jahe, KEMARIN, 9, 9);
        repo.simpanStok(jahe, HARI_INI, 7, 2);
        repo.simpanStok(jahe, HARI_INI, 7, 4);
        assertEquals(3, satuRencana(HARI_INI).kebutuhan(), 0);
        assertEquals(9, db.stokDao().cari(jahe, KEMARIN).stokSisa, 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void stokNegatifDitolak() {
        repo.simpanStok(tambah("Jahe", "kg"), HARI_INI, -1, 0);
    }

    @Test
    public void hargaTerakhirMenjadiIsianAwalHariBerikutnya() {
        long jahe = tambah("Jahe", "kg");
        repo.simpanStok(jahe, KEMARIN, 7, 2);
        repo.simpanBarang(jahe, KEMARIN, 5, 20_000L);
        repo.simpanStok(jahe, HARI_INI, 7, 4);
        assertEquals(Long.valueOf(60_000), satuRencana(HARI_INI).estimasiBiaya());
        assertFalse(satuRencana(HARI_INI).sudahTersimpan());

        repo.simpanRencana(HARI_INI);
        repo.simpanBarang(jahe, KEMARIN, 5, 30_000L);
        assertEquals("harga yang sudah disimpan tidak ikut berubah",
                Long.valueOf(60_000), satuRencana(HARI_INI).estimasiBiaya());
    }

    @Test
    public void dataTetapAdaSetelahDatabaseDitutupDanDibukaLagi() { // AC-07
        Context context = ApplicationProvider.getApplicationContext();
        LapakDatabase berkas = Room.databaseBuilder(context, LapakDatabase.class, "uji.db")
                .allowMainThreadQueries().build();
        LapakRepository r = new LapakRepository(berkas);
        r.tambahSayuran("Jahe", "kg");
        long jahe = berkas.sayuranDao().cariNama("Jahe").id;
        r.simpanStok(jahe, HARI_INI, 7, 2);
        r.simpanBarang(jahe, HARI_INI, 5, 20_000L);
        berkas.close();

        berkas = Room.databaseBuilder(context, LapakDatabase.class, "uji.db")
                .allowMainThreadQueries().build();
        BarisRencana baris = berkas.belanjaDao().rencana(HARI_INI).get(0);
        berkas.close();
        assertEquals("Jahe", baris.nama);
        assertEquals(Long.valueOf(100_000), baris.estimasiBiaya());
    }
}
