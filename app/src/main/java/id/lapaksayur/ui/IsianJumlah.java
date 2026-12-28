package id.lapaksayur.ui;

import android.widget.EditText;

import id.lapaksayur.logika.Angka;

/** Tombol kurang dan tambah di samping isian jumlah. */
final class IsianJumlah {

    private static final double MAKS = 999_999;

    private IsianJumlah() {
    }

    /** Satu ketukan bernilai 0,5 untuk kg dan 1 untuk satuan lain. arah: -1 atau 1. */
    static void geser(EditText isian, String satuan, int arah) {
        double selisih = "kg".equalsIgnoreCase(satuan) ? 0.5 : 1;
        Double nilai = Angka.bacaJumlah(isian.getText().toString());
        double baru = (nilai == null ? 0 : nilai) + arah * selisih;
        isian.setText(Angka.jumlah(Math.min(MAKS, Math.max(0, baru))));
        isian.setSelection(isian.length());
    }
}
