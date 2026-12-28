package id.lapaksayur.logika;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/** Membaca dan menampilkan angka dengan kebiasaan penulisan Indonesia. */
public final class Angka {

    private static final Pattern POLA_JUMLAH = Pattern.compile("\\d{1,6}([.,]\\d{1,3})?");
    /** Seperti "1.000": tidak jelas apakah seribu atau satu, jadi ditolak. */
    private static final Pattern POLA_RIBUAN = Pattern.compile("[1-9]\\d{0,2}\\.\\d{3}");
    private static final Pattern POLA_HARGA =
            Pattern.compile("\\d{1,9}|\\d{1,3}(\\.\\d{3}){1,2}");

    private Angka() {
    }

    /** Mengembalikan null bila kosong, negatif, bukan angka, atau di luar batas. */
    public static Double bacaJumlah(String teks) {
        String t = rapikan(teks);
        if (!POLA_JUMLAH.matcher(t).matches() || POLA_RIBUAN.matcher(t).matches()) {
            return null;
        }
        return new BigDecimal(t.replace(',', '.')).doubleValue();
    }

    /** Harga dalam rupiah bulat. Mengembalikan null bila tidak valid. */
    public static Long bacaHarga(String teks) {
        String t = rapikan(teks);
        if (t.regionMatches(true, 0, "Rp", 0, 2)) {
            t = t.substring(2).trim();
        }
        if (!POLA_HARGA.matcher(t).matches()) {
            return null;
        }
        return Long.valueOf(t.replace(".", ""));
    }

    /** 2.5 menjadi "2,5" dan 5.0 menjadi "5"; hasilnya selalu bisa dibaca bacaJumlah. */
    public static String jumlah(double nilai) {
        return new DecimalFormat("0.###", simbol()).format(nilai);
    }

    /** Negatif ditulis "−Rp25.000". */
    public static String rupiah(long nilai) {
        return (nilai < 0 ? "−Rp" : "Rp")
                + new DecimalFormat("#,##0", simbol()).format(Math.abs(nilai));
    }

    /** 1.250.000 menjadi "1.250", dipakai di grafik supaya angkanya muat. */
    public static String ribuan(long nilai) {
        return new DecimalFormat("#,##0.#", simbol()).format(nilai / 1000.0);
    }

    private static String rapikan(String teks) {
        return teks == null ? "" : teks.trim();
    }

    private static DecimalFormatSymbols simbol() {
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.ROOT);
        s.setDecimalSeparator(',');
        s.setGroupingSeparator('.');
        return s;
    }
}
