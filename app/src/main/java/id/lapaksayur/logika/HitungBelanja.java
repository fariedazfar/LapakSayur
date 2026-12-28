package id.lapaksayur.logika;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rumus rencana belanja (FR-04, FR-05, BR-01). Tidak bergantung pada Android. */
public final class HitungBelanja {

    /** Jumlah disimpan sampai 3 angka desimal, misalnya 0,125 kg. */
    public static final int DESIMAL_JUMLAH = 3;

    private HitungBelanja() {
    }

    /** maksimum(0, target - sisa) */
    public static double kebutuhan(double targetStok, double stokSisa) {
        return BigDecimal.valueOf(targetStok)
                .subtract(BigDecimal.valueOf(stokSisa))
                .max(BigDecimal.ZERO)
                .setScale(DESIMAL_JUMLAH, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** a + b tanpa selisih pembulatan, misalnya 0,1 + 0,2 = 0,3. */
    public static double tambah(double a, double b) {
        return BigDecimal.valueOf(a)
                .add(BigDecimal.valueOf(b))
                .setScale(DESIMAL_JUMLAH, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** jumlah rencana x harga estimasi per satuan, dibulatkan ke rupiah terdekat. */
    public static long estimasiBiaya(double jumlahRencana, long hargaEstimasi) {
        return BigDecimal.valueOf(jumlahRencana)
                .multiply(BigDecimal.valueOf(hargaEstimasi))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}
