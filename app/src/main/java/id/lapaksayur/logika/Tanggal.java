package id.lapaksayur.logika;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Tanggal disimpan sebagai teks yyyy-MM-dd agar mudah dibaca dan diurutkan. */
public final class Tanggal {

    private static final String[] HARI =
            {"Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu"};
    private static final String[] BULAN = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"};

    private Tanggal() {
    }

    public static String hariIni() {
        return format(Calendar.getInstance());
    }

    /** bulan dimulai dari 0, sama seperti Calendar dan DatePickerDialog. */
    public static String dari(int tahun, int bulan, int hari) {
        return format(new GregorianCalendar(tahun, bulan, hari));
    }

    public static String geser(String tanggal, int jumlahHari) {
        Calendar k = kalender(tanggal);
        k.add(Calendar.DAY_OF_MONTH, jumlahHari);
        return format(k);
    }

    public static String tampil(String tanggal) {
        return HARI[kalender(tanggal).get(Calendar.DAY_OF_WEEK) - 1] + ", " + tanpaHari(tanggal);
    }

    /** Misalnya "5 Jan 2027". */
    public static String tanpaHari(String tanggal) {
        Calendar k = kalender(tanggal);
        return k.get(Calendar.DAY_OF_MONTH) + " " + BULAN[k.get(Calendar.MONTH)]
                + " " + k.get(Calendar.YEAR);
    }

    /** Tulisan dua baris di bawah grafik, misalnya "Sel" lalu "5". */
    public static String sumbu(String tanggal) {
        Calendar k = kalender(tanggal);
        return HARI[k.get(Calendar.DAY_OF_WEEK) - 1].substring(0, 3) + "\n"
                + k.get(Calendar.DAY_OF_MONTH);
    }

    /** Kalender rentang dari Material menyebut tanggal sebagai tengah malam UTC. */
    public static long keUtc(String tanggal) {
        Calendar k = kalender(tanggal);
        Calendar utc = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis();
    }

    public static String dariUtc(long utc) {
        Calendar k = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        k.setTimeInMillis(utc);
        return dari(k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH));
    }

    public static Calendar kalender(String tanggal) {
        try {
            Calendar k = new GregorianCalendar();
            k.setTime(pola().parse(tanggal));
            return k;
        } catch (ParseException e) {
            throw new IllegalArgumentException("Tanggal harus yyyy-MM-dd: " + tanggal, e);
        }
    }

    private static String format(Calendar k) {
        return pola().format(k.getTime());
    }

    private static SimpleDateFormat pola() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
    }
}
