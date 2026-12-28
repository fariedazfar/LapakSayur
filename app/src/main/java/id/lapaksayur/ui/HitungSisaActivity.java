package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.databinding.ActivityHitungSisaBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.HitungBelanja;
import id.lapaksayur.logika.Tanggal;

/** Mengisi sisa dan target satu per satu, lalu lanjut ke sayuran berikutnya. */
public class HitungSisaActivity extends LayarDasar {

    static final String SAYURAN_ID = "sayuran_id";

    private ActivityHitungSisaBinding b;
    private String tanggal;
    private long sayuranId;
    private List<BarisStok> semua;
    private int posisi = -1;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityHitungSisaBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        tanggal = getIntent().getStringExtra(TANGGAL);
        sayuranId = state == null ? getIntent().getLongExtra(SAYURAN_ID, 0)
                : state.getLong(SAYURAN_ID);

        b.tanggal.setText(Tanggal.tampil(tanggal));
        b.simpan.setEnabled(false);
        b.simpan.setOnClickListener(v -> simpan());
        pasangIsian(b.sisa, b.sisaKurang, b.sisaTambah);
        pasangIsian(b.target, b.targetKurang, b.targetTambah);

        // Setelah layar diputar, isian yang sedang diketik dipertahankan.
        boolean isiUlang = state == null;
        Latar.jalankan(() -> repo.daftarStok(tanggal), hasil -> {
            semua = hasil;
            for (int i = 0; i < hasil.size(); i++) {
                if (hasil.get(i).sayuranId == sayuranId) {
                    tampilkan(i, isiUlang);
                    return;
                }
            }
            finish();
        });
    }

    private void pasangIsian(EditText isian, View kurang, View tambah) {
        kurang.setOnClickListener(v -> langkah(isian, -1));
        tambah.setOnClickListener(v -> langkah(isian, 1));
        isian.addTextChangedListener(new SaatBerubah(() -> {
            isian.setError(null);
            hitung();
        }));
    }

    private void langkah(EditText isian, int arah) {
        if (posisi >= 0) {
            IsianJumlah.geser(isian, semua.get(posisi).satuan, arah);
        }
    }

    private void tampilkan(int i, boolean isi) {
        posisi = i;
        BarisStok x = semua.get(i);
        sayuranId = x.sayuranId;
        b.nama.setText(x.nama);
        b.labelSisa.setText(getString(R.string.sisa_satuan, x.satuan));
        b.labelTarget.setText(getString(R.string.target_satuan, x.satuan));
        b.peringatan.setVisibility(x.dibeli > 0 ? View.VISIBLE : View.GONE);
        b.peringatan.setText(getString(R.string.ingat_sebelum_belanja,
                getString(R.string.jumlah_satuan, Angka.jumlah(x.dibeli), x.satuan)));
        if (isi) {
            Double target = x.targetStok != null ? x.targetStok : x.targetTerakhir;
            b.sisa.setText(x.stokSisa == null ? "" : Angka.jumlah(x.stokSisa));
            b.target.setText(target == null ? "" : Angka.jumlah(target));
            b.sisa.requestFocus();
            b.sisa.setSelection(b.sisa.length());
        }
        b.simpan.setText(i + 1 < semua.size()
                ? getString(R.string.simpan_lanjut, semua.get(i + 1).nama)
                : getString(R.string.simpan));
        b.simpan.setEnabled(true);
        hitung();
    }

    private void hitung() {
        Double sisa = Angka.bacaJumlah(b.sisa.getText().toString());
        Double target = Angka.bacaJumlah(b.target.getText().toString());
        if (posisi < 0 || sisa == null || target == null) {
            b.hasil.setText(R.string.tanda_kosong);
            return;
        }
        double butuh = HitungBelanja.kebutuhan(target, sisa);
        b.hasil.setText(butuh == 0 ? getString(R.string.stok_cukup)
                : getString(R.string.jumlah_satuan, Angka.jumlah(butuh),
                        semua.get(posisi).satuan));
    }

    private void simpan() {
        Double sisa = bacaAtauTandai(b.sisa);
        Double target = bacaAtauTandai(b.target);
        if (sisa == null || target == null) {
            return;
        }
        b.simpan.setEnabled(false); // cegah ketukan ganda
        long id = sayuranId;
        Latar.jalankan(() -> repo.simpanStok(id, tanggal, target, sisa), () -> {
            if (posisi + 1 < semua.size()) {
                tampilkan(posisi + 1, true);
            } else {
                finish();
            }
        });
    }

    private Double bacaAtauTandai(EditText isian) {
        Double nilai = Angka.bacaJumlah(isian.getText().toString());
        if (nilai == null) {
            isian.setError(getString(R.string.salah_jumlah));
            isian.requestFocus();
        }
        return nilai;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong(SAYURAN_ID, sayuranId);
    }
}
