package id.lapaksayur.logika;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HitungBelanjaTest {

    @Test
    public void jaheTarget7Sisa2ButuhBelanja5() { // AC-02
        assertEquals(5.0, HitungBelanja.kebutuhan(7, 2), 0);
    }

    @Test
    public void jahe5KgHarga20000Estimasi100000() { // AC-03
        assertEquals(100_000L, HitungBelanja.estimasiBiaya(5, 20_000));
    }

    @Test
    public void sisaSamaDenganTargetTidakPerluBelanja() { // BR-01
        assertEquals(0.0, HitungBelanja.kebutuhan(7, 7), 0);
    }

    @Test
    public void sisaLebihBesarDariTargetTidakNegatif() { // BR-01
        assertEquals(0.0, HitungBelanja.kebutuhan(2, 7), 0);
    }

    @Test
    public void selisihPecahanTidakMeninggalkanSisaPembulatan() {
        assertEquals(0.2, HitungBelanja.kebutuhan(0.3, 0.1), 0);
    }

    @Test
    public void estimasiDibulatkanKeRupiahTerdekat() {
        assertEquals(4_998L, HitungBelanja.estimasiBiaya(0.333, 15_010));
    }

    @Test
    public void penjumlahanPecahanTidakMeleset() {
        assertEquals(0.3, HitungBelanja.tambah(0.1, 0.2), 0);
    }
}
