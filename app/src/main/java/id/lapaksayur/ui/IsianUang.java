package id.lapaksayur.ui;

import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

import id.lapaksayur.logika.Angka;

/** Menampilkan angka yang diketik dengan titik ribuan, supaya salah nol cepat terlihat. */
final class IsianUang {

    private IsianUang() {
    }

    static void pasang(TextInputLayout kotak, EditText isian) {
        isian.addTextChangedListener(new SaatBerubah(() -> {
            Long uang = Angka.bacaHarga(isian.getText().toString());
            kotak.setError(null);
            kotak.setHelperText(uang == null ? null : Angka.rupiah(uang));
        }));
    }
}
