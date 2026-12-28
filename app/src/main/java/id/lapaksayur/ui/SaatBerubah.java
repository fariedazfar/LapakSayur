package id.lapaksayur.ui;

import android.text.Editable;
import android.text.TextWatcher;

/** TextWatcher singkat: jalankan sesuatu setiap kali teks berubah. */
final class SaatBerubah implements TextWatcher {

    private final Runnable aksi;

    SaatBerubah(Runnable aksi) {
        this.aksi = aksi;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int mulai, int jumlah, int sesudah) {
    }

    @Override
    public void onTextChanged(CharSequence s, int mulai, int sebelum, int jumlah) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        aksi.run();
    }
}
