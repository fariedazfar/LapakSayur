package id.lapaksayur.pengingat;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Pilihan pengguna tentang pengingat. Isinya hanya tiga nilai kecil, jadi cukup disimpan
 * di SharedPreferences dan tidak perlu tabel baru di database.
 */
public class PengaturanPengingat {

    private static final String AKTIF = "pengingat_aktif";
    private static final String JAM = "pengingat_jam";
    private static final String MENIT = "pengingat_menit";

    private final SharedPreferences simpanan;

    public PengaturanPengingat(Context context) {
        simpanan = context.getSharedPreferences("pengaturan", Context.MODE_PRIVATE);
    }

    /** False selama pengguna belum pernah memilih mau diingatkan atau tidak. */
    public boolean sudahDipilih() {
        return simpanan.contains(AKTIF);
    }

    public boolean aktif() {
        return simpanan.getBoolean(AKTIF, false);
    }

    public int jam() {
        return simpanan.getInt(JAM, 20);
    }

    public int menit() {
        return simpanan.getInt(MENIT, 0);
    }

    public void simpanAktif(boolean aktif) {
        simpanan.edit().putBoolean(AKTIF, aktif).apply();
    }

    public void simpanWaktu(int jam, int menit) {
        simpanan.edit().putInt(JAM, jam).putInt(MENIT, menit).apply();
    }
}
