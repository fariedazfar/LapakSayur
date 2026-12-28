package id.lapaksayur.logika;

import java.util.Calendar;

/** Rentang tanggal untuk Laporan dan Riwayat. RENTANG berarti kedua ujungnya dipilih sendiri. */
public final class Periode {

    public enum Jenis { HARI, TUJUH_HARI, BULAN, RENTANG }

    public final Jenis jenis;
    /** Tanggal pertama dan terakhir, keduanya ikut dihitung. */
    public final String mulai;
    public final String akhir;

    private Periode(Jenis jenis, String mulai, String akhir) {
        this.jenis = jenis;
        this.mulai = mulai;
        this.akhir = akhir;
    }

    public static Periode rentang(String mulai, String akhir) {
        return new Periode(mulai.equals(akhir) ? Jenis.HARI : Jenis.RENTANG, mulai, akhir);
    }

    /** Periode yang memuat tanggal ini. Tujuh hari berakhir tepat pada tanggal ini. */
    public static Periode dari(Jenis jenis, String tanggal) {
        switch (jenis) {
            case HARI:
                return new Periode(jenis, tanggal, tanggal);
            case TUJUH_HARI:
                return new Periode(jenis, Tanggal.geser(tanggal, -6), tanggal);
            case RENTANG:
                throw new IllegalArgumentException("Pakai rentang(mulai, akhir)");
            default:
                Calendar k = Tanggal.kalender(tanggal);
                int tahun = k.get(Calendar.YEAR);
                int bulan = k.get(Calendar.MONTH);
                return new Periode(jenis, Tanggal.dari(tahun, bulan, 1), Tanggal.dari(
                        tahun, bulan, k.getActualMaximum(Calendar.DAY_OF_MONTH)));
        }
    }

    /** arah -1 untuk periode sebelumnya, 1 untuk berikutnya. */
    public Periode geser(int arah) {
        switch (jenis) {
            case HARI:
                return dari(jenis, Tanggal.geser(akhir, arah));
            case TUJUH_HARI:
                return dari(jenis, Tanggal.geser(akhir, arah * 7));
            default:
                Calendar k = Tanggal.kalender(mulai);
                // Bulan 12 atau -1 otomatis menjadi tahun berikutnya atau sebelumnya.
                return dari(jenis, Tanggal.dari(k.get(Calendar.YEAR),
                        k.get(Calendar.MONTH) + arah, 1));
        }
    }

    public boolean samaTanggal(Periode lain) {
        return mulai.equals(lain.mulai) && akhir.equals(lain.akhir);
    }

    public String tampil() {
        return jenis == Jenis.HARI ? Tanggal.tampil(mulai)
                : Tanggal.tanpaHari(mulai) + " sampai " + Tanggal.tanpaHari(akhir);
    }
}
