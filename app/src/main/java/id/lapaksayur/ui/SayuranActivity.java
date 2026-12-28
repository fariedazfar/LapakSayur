package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.Sayuran;
import id.lapaksayur.databinding.ActivitySayuranBinding;

/** Data master sayuran (FR-02). */
public class SayuranActivity extends LayarDasar {

    /** Null selama data masih dibaca dari database. */
    @Nullable
    private List<Sayuran> semua;
    private ActivitySayuranBinding b;
    private KotakCari cari;
    private final KartuAdapter adapter = new KartuAdapter(this::ubah);

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivitySayuranBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());

        b.daftar.setAdapter(adapter);
        cari = new KotakCari(b.cari, () -> tampilkan(true));
        b.tambah.setOnClickListener(v -> buka(new Sayuran()));
        repo.amatiSayuran().observe(this, hasil -> {
            semua = hasil;
            tampilkan(false);
        });
    }

    /** Menampilkan sayuran yang namanya cocok dengan kotak pencarian. */
    private void tampilkan(boolean dariAtas) {
        if (semua == null) {
            return;
        }
        List<Kartu> kartu = new ArrayList<>();
        for (Sayuran s : semua) {
            if (cari.cocok(s.nama)) {
                kartu.add(new Kartu(s.id, s.nama, s.satuan, ""));
            }
        }
        adapter.submitList(kartu, dariAtas ? () -> b.daftar.scrollToPosition(0) : null);
        b.cari.getRoot().setVisibility(semua.isEmpty() ? View.GONE : View.VISIBLE);
        b.kosong.setVisibility(kartu.isEmpty() ? View.VISIBLE : View.GONE);
        if (semua.isEmpty()) {
            b.kosong.setText(R.string.kosong_sayuran);
            b.kosong.setOnClickListener(null);
        } else {
            cari.tampilkanTidakAda(b.kosong, R.string.tidak_ada_sayur);
        }
    }

    private void ubah(long id) {
        for (Sayuran s : semua) {
            if (s.id == id) {
                buka(s);
            }
        }
    }

    private void buka(Sayuran s) {
        SayuranDialog.buat(s).show(getSupportFragmentManager(), "sayuran");
    }
}
