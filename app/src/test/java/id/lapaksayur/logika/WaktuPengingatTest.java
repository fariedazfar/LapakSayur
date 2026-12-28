package id.lapaksayur.logika;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.GregorianCalendar;

public class WaktuPengingatTest {

    private static Calendar jam(int tanggal, int jam, int menit) {
        return new GregorianCalendar(2026, Calendar.DECEMBER, tanggal, jam, menit);
    }

    @Test
    public void hariIniBilaBelumLewatSelainItuBesok() {
        assertEquals(jam(31, 20, 0), WaktuPengingat.berikutnya(jam(31, 19, 59), 20, 0));
        assertEquals("tepat pada jamnya berarti sudah berbunyi",
                new GregorianCalendar(2027, Calendar.JANUARY, 1, 20, 0),
                WaktuPengingat.berikutnya(jam(31, 20, 0), 20, 0));
    }

    @Test
    public void jamDitulisDuaAngka() {
        assertEquals("08.05", WaktuPengingat.tampil(8, 5));
    }
}
