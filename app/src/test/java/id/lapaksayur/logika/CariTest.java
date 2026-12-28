package id.lapaksayur.logika;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CariTest {

    @Test
    public void besarKecilHurufTidakBerpengaruh() {
        assertTrue(Cari.cocok("Cabai Rawit", "cabai"));
        assertTrue(Cari.cocok("cabai rawit", "RAWIT"));
    }

    @Test
    public void cukupSebagianNama() {
        assertTrue(Cari.cocok("Bayam", "aya"));
        assertFalse(Cari.cocok("Bayam", "jahe"));
    }

    @Test
    public void kataKosongCocokDenganSemua() {
        assertTrue(Cari.cocok("Bayam", ""));
        assertTrue(Cari.cocok("Bayam", "  "));
    }

    @Test
    public void spasiDiUjungDiabaikan() {
        assertTrue(Cari.cocok("Bayam", " bayam "));
    }

    /** Di SQL LIKE tanda ini berarti "apa saja". Di sini hanya huruf biasa. */
    @Test
    public void tandaPersenBukanTandaKhusus() {
        assertFalse(Cari.cocok("Bayam", "%"));
    }
}
