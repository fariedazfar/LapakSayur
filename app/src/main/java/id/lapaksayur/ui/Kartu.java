package id.lapaksayur.ui;

import androidx.annotation.NonNull;

import java.util.Objects;

/** Isi satu kartu di daftar. */
final class Kartu {
    final long id;
    final String judul;
    final String rincian;
    /** Kosong berarti label tidak ditampilkan. */
    final String label;

    Kartu(long id, @NonNull String judul, @NonNull String rincian, @NonNull String label) {
        this.id = id;
        this.judul = judul;
        this.rincian = rincian;
        this.label = label;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Kartu)) {
            return false;
        }
        Kartu k = (Kartu) o;
        return id == k.id && judul.equals(k.judul) && rincian.equals(k.rincian)
                && label.equals(k.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, judul, rincian, label);
    }
}
