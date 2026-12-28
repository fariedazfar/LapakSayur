package id.lapaksayur.logika;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AngkaTest {

    @Test
    public void jumlahMenerimaKomaDanTitikDesimal() {
        assertEquals(2.5, Angka.bacaJumlah("2,5"), 0);
        assertEquals(2.5, Angka.bacaJumlah(" 2.5 "), 0);
        assertEquals(0.0, Angka.bacaJumlah("0"), 0);
    }

    @Test
    public void jumlahTidakValidDitolak() {
        assertNull(Angka.bacaJumlah(""));
        assertNull(Angka.bacaJumlah(null));
        assertNull(Angka.bacaJumlah("abc"));
        assertNull(Angka.bacaJumlah("-1"));
        assertNull(Angka.bacaJumlah("1,2,3"));
        assertNull(Angka.bacaJumlah("1e5"));
    }

    @Test
    public void jumlahLebihDariTigaDesimalAtauTerlaluBesarDitolak() {
        assertNull(Angka.bacaJumlah("1,2345"));
        assertNull(Angka.bacaJumlah("1000000"));
        assertEquals(999_999.0, Angka.bacaJumlah("999999"), 0);
    }

    @Test
    public void jumlahDenganTitikRibuanDitolakKarenaMembingungkan() {
        // "1.000" bisa berarti seribu atau satu; lebih aman minta diketik ulang.
        assertNull(Angka.bacaJumlah("1.000"));
        assertEquals(1000.0, Angka.bacaJumlah("1000"), 0);
        assertEquals(0.25, Angka.bacaJumlah("0.250"), 0);
    }

    @Test
    public void hargaMenerimaTitikRibuan() {
        assertEquals(Long.valueOf(20_000), Angka.bacaHarga("20000"));
        assertEquals(Long.valueOf(20_000), Angka.bacaHarga("20.000"));
        assertEquals(Long.valueOf(1_250_000), Angka.bacaHarga("Rp1.250.000"));
    }

    @Test
    public void hargaTidakValidDitolak() {
        assertNull(Angka.bacaHarga(""));
        assertNull(Angka.bacaHarga("-5000"));
        assertNull(Angka.bacaHarga("20.00"));
        assertNull(Angka.bacaHarga("20,5"));
        assertNull(Angka.bacaHarga("1000000000"));
    }

    @Test
    public void formatIndonesia() {
        assertEquals("5", Angka.jumlah(5));
        assertEquals("2,5", Angka.jumlah(2.5));
        assertEquals("Rp100.000", Angka.rupiah(100_000));
        assertEquals("Rp0", Angka.rupiah(0));
    }

    @Test
    public void rupiahNegatifMemakaiTandaKurangDiDepan() {
        assertEquals("−Rp25.000", Angka.rupiah(-25_000));
        assertEquals("Rp0", Angka.rupiah(0));
    }

    @Test
    public void ribuanUntukGrafik() {
        assertEquals("1.250", Angka.ribuan(1_250_000));
        assertEquals("50,5", Angka.ribuan(50_500));
    }
}
