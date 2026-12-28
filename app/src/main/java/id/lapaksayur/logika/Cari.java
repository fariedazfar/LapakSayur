package id.lapaksayur.logika;

import java.util.Locale;

/** Pencocokan nama untuk kotak pencarian. */
public final class Cari {

    private Cari() {
    }

    /** Cukup sebagian nama, dan besar kecil huruf tidak berpengaruh. Kata kosong selalu cocok. */
    public static boolean cocok(String nama, String kata) {
        return nama.toLowerCase(Locale.ROOT).contains(kata.trim().toLowerCase(Locale.ROOT));
    }
}
