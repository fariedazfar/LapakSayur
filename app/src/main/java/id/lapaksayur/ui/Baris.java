package id.lapaksayur.ui;

import android.view.View;

import androidx.annotation.Nullable;

import id.lapaksayur.databinding.BarisUangBinding;

/** Mengisi baris "judul, rincian, nilai" di Beranda, Keuangan, dan Laporan. */
final class Baris {

    private Baris() {
    }

    /** saatDiketuk null berarti baris hanya untuk dibaca, tanpa tanda panah. */
    static void isi(BarisUangBinding b, int judul, String rincian, String nilai,
                    @Nullable Runnable saatDiketuk) {
        b.judul.setText(judul);
        b.rincian.setText(rincian);
        b.rincian.setVisibility(rincian.isEmpty() ? View.GONE : View.VISIBLE);
        b.nilai.setText(nilai);
        b.panah.setVisibility(saatDiketuk == null ? View.INVISIBLE : View.VISIBLE);
        if (saatDiketuk != null) {
            b.getRoot().setOnClickListener(v -> saatDiketuk.run());
        }
    }
}
