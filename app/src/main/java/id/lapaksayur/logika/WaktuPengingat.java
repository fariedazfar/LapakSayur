package id.lapaksayur.logika;

import java.util.Calendar;
import java.util.Locale;

/** Menghitung kapan pengingat berikutnya berbunyi. */
public final class WaktuPengingat {

    private WaktuPengingat() {
    }

    /** Hari ini bila jamnya belum lewat, selain itu besok pada jam yang sama. */
    public static Calendar berikutnya(Calendar sekarang, int jam, int menit) {
        Calendar k = (Calendar) sekarang.clone();
        k.set(Calendar.HOUR_OF_DAY, jam);
        k.set(Calendar.MINUTE, menit);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (!k.after(sekarang)) {
            k.add(Calendar.DAY_OF_MONTH, 1);
        }
        return k;
    }

    /** Misalnya "20.00". */
    public static String tampil(int jam, int menit) {
        return String.format(Locale.ROOT, "%02d.%02d", jam, menit);
    }
}
