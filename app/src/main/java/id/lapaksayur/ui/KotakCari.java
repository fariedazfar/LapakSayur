package id.lapaksayur.ui;

import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.StringRes;

import id.lapaksayur.databinding.BarCariBinding;
import id.lapaksayur.logika.Cari;

/** Kotak pencarian nama sayur, dipakai di Stok, Data sayuran, dan Riwayat. */
final class KotakCari {

    private final EditText isian;

    /** saatBerubah dijalankan setiap kali satu huruf diketik atau dihapus. */
    KotakCari(BarCariBinding b, Runnable saatBerubah) {
        isian = b.isianCari;
        b.kotakCari.setEndIconVisible(false);
        b.kotakCari.setEndIconOnClickListener(v -> isian.setText(""));
        isian.addTextChangedListener(new SaatBerubah(() -> {
            // Tanda silang hanya ada selama kotaknya terisi.
            b.kotakCari.setEndIconVisible(isian.length() > 0);
            saatBerubah.run();
        }));
    }

    boolean cocok(String nama) {
        return Cari.cocok(nama, isian.getText().toString());
    }

    /** Pesan untuk pencarian tanpa hasil. Ketuk pesannya untuk menampilkan semua lagi. */
    void tampilkanTidakAda(TextView kosong, @StringRes int pesan) {
        kosong.setText(kosong.getContext().getString(pesan, isian.getText().toString().trim()));
        kosong.setOnClickListener(v -> isian.setText(""));
    }
}
