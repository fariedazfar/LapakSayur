package id.lapaksayur.ui;

import androidx.annotation.ColorRes;
import androidx.annotation.IdRes;
import androidx.annotation.StringRes;

import id.lapaksayur.R;
import id.lapaksayur.data.DetailDaftarBelanja;

/** Tulisan, warna, dan tombol pilihan untuk setiap isi kolom status_beli (FR-07). */
enum StatusBarang {
    BELUM(DetailDaftarBelanja.BELUM_DIBELI, R.string.status_belum,
            R.color.status_belum, R.color.teks, R.id.belum),
    DICARI(DetailDaftarBelanja.SEDANG_DICARI, R.string.status_dicari,
            R.color.status_dicari, R.color.status_dicari_teks, R.id.dicari),
    SUDAH(DetailDaftarBelanja.SUDAH_DIBELI, R.string.status_sudah,
            R.color.hijau_muda, R.color.hijau_tua, R.id.sudah),
    TIDAK_ADA(DetailDaftarBelanja.TIDAK_TERSEDIA, R.string.status_tidak_ada,
            R.color.status_tidak_ada, R.color.status_tidak_ada_teks, R.id.tidak_ada);

    final String kode;
    @StringRes
    final int teks;
    @ColorRes
    final int latar;
    @ColorRes
    final int warnaTeks;
    @IdRes
    final int tombol;

    StatusBarang(String kode, int teks, int latar, int warnaTeks, int tombol) {
        this.kode = kode;
        this.teks = teks;
        this.latar = latar;
        this.warnaTeks = warnaTeks;
        this.tombol = tombol;
    }

    static StatusBarang dariKode(String kode) {
        for (StatusBarang s : values()) {
            if (s.kode.equals(kode)) {
                return s;
            }
        }
        return BELUM;
    }

    static StatusBarang dariTombol(@IdRes int tombol) {
        for (StatusBarang s : values()) {
            if (s.tombol == tombol) {
                return s;
            }
        }
        return BELUM;
    }
}
