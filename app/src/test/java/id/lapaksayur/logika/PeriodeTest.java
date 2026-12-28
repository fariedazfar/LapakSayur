package id.lapaksayur.logika;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PeriodeTest {

    private static void periksa(String mulai, String akhir, Periode p) {
        assertEquals(mulai, p.mulai);
        assertEquals(akhir, p.akhir);
    }

    @Test
    public void satuHari() {
        Periode p = Periode.dari(Periode.Jenis.HARI, "2027-01-01");
        periksa("2027-01-01", "2027-01-01", p);
        periksa("2026-12-31", "2026-12-31", p.geser(-1));
    }

    @Test
    public void tujuhHariBerakhirPadaTanggalAcuan() {
        Periode p = Periode.dari(Periode.Jenis.TUJUH_HARI, "2027-01-05");
        periksa("2026-12-30", "2027-01-05", p);
        periksa("2026-12-23", "2026-12-29", p.geser(-1));
        periksa("2027-01-06", "2027-01-12", p.geser(1));
    }

    @Test
    public void bulanMengikutiJumlahHarinya() {
        Periode p = Periode.dari(Periode.Jenis.BULAN, "2027-01-31");
        periksa("2027-01-01", "2027-01-31", p);
        periksa("2027-02-01", "2027-02-28", p.geser(1));
        periksa("2026-12-01", "2026-12-31", p.geser(-1));
    }

    @Test
    public void tulisanPeriode() {
        assertEquals("Selasa, 5 Jan 2027",
                Periode.dari(Periode.Jenis.HARI, "2027-01-05").tampil());
        assertEquals("30 Des 2026 sampai 5 Jan 2027",
                Periode.dari(Periode.Jenis.TUJUH_HARI, "2027-01-05").tampil());
    }

    @Test
    public void rentangPilihanSendiri() {
        Periode p = Periode.rentang("2026-12-20", "2027-01-03");
        periksa("2026-12-20", "2027-01-03", p);
        assertEquals("20 Des 2026 sampai 3 Jan 2027", p.tampil());
    }

    @Test
    public void rentangSatuHariDitulisSebagaiSatuHari() {
        assertEquals("Selasa, 5 Jan 2027",
                Periode.rentang("2027-01-05", "2027-01-05").tampil());
    }
}
