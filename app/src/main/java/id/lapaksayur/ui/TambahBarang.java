package id.lapaksayur.ui;

import android.content.Intent;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisRencana;

/** Pilihan sayuran yang belum masuk daftar, dipakai di layar Rencana dan Daftar belanja. */
final class TambahBarang {

    private TambahBarang() {
    }

    static void tampilkan(LayarDasar layar, List<BarisRencana> semua, String tanggal) {
        List<BarisRencana> pilihan = new ArrayList<>();
        List<String> nama = new ArrayList<>();
        for (BarisRencana x : semua) {
            if (!x.adaDiDaftar()) {
                pilihan.add(x);
                nama.add(x.nama);
            }
        }
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(layar)
                .setTitle(R.string.tambah_barang)
                .setNeutralButton(R.string.sayuran_baru, (d, w) -> layar.startActivity(
                        new Intent(layar, SayuranActivity.class)))
                .setNegativeButton(R.string.batal, null);
        if (pilihan.isEmpty()) {
            dialog.setMessage(R.string.semua_sudah_masuk);
        } else {
            dialog.setItems(nama.toArray(new String[0]), (d, i) ->
                    BarangDialog.buat(pilihan.get(i), tanggal)
                            .show(layar.getSupportFragmentManager(), "barang"));
        }
        dialog.show();
    }
}
