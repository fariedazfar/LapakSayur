package id.lapaksayur.logika;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.TimeZone;

public class TanggalTest {

    @Test
    public void geserMelewatiAkhirBulanDanTahun() {
        assertEquals("2027-01-01", Tanggal.geser("2026-12-31", 1));
        assertEquals("2026-02-28", Tanggal.geser("2026-03-01", -1));
    }

    @Test
    public void tampilanMemakaiNamaIndonesia() {
        assertEquals("Kamis, 24 Des 2026", Tanggal.tampil("2026-12-24"));
    }

    @Test
    public void dariKalenderMemakaiBulanMulaiNol() {
        assertEquals("2026-01-05", Tanggal.dari(2026, 0, 5));
    }

    @Test
    public void tampilanPendek() {
        assertEquals("5 Jan 2027", Tanggal.tanpaHari("2027-01-05"));
        assertEquals("Sel\n5", Tanggal.sumbu("2027-01-05"));
    }

    /** Kalender rentang memakai tengah malam UTC, tidak peduli zona waktu HP. */
    @Test
    public void bolakBalikKeUtc() {
        TimeZone semula = TimeZone.getDefault();
        try {
            for (String zona : new String[] {"Asia/Jakarta", "America/New_York", "UTC"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(zona));
                assertEquals(1_798_156_800_000L, Tanggal.keUtc("2026-12-25"));
                assertEquals("2026-12-25", Tanggal.dariUtc(1_798_156_800_000L));
            }
        } finally {
            TimeZone.setDefault(semula);
        }
    }
}
