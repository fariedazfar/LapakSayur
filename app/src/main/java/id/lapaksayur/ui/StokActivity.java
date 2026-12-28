package id.lapaksayur.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.databinding.ActivityStokBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.HitungBelanja;
import id.lapaksayur.logika.Tanggal;

/** Stok semua sayuran pada satu tanggal (FR-03). */
public class StokActivity extends LayarDasar {

    private final MutableLiveData<String> tanggal = new MutableLiveData<>();
    /** Null selama data masih dibaca dari database. */
    @Nullable
    private List<BarisStok> semua;
    private ActivityStokBinding b;
    private KotakCari cari;
    private final KartuAdapter adapter = new KartuAdapter(this::bukaHitungSisa);

    public static Intent buka(Context context, String tanggal) {
        return new Intent(context, StokActivity.class).putExtra(TANGGAL, tanggal);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityStokBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        String diminta = state == null ? getIntent().getStringExtra(TANGGAL)
                : state.getString(TANGGAL);
        tanggal.setValue(diminta == null ? Tanggal.hariIni() : diminta);

        b.daftar.setAdapter(adapter);
        cari = new KotakCari(b.cari, () -> tampilkan(true));

        tanggal.observe(this, t -> b.bar.tanggal.setText(Tanggal.tampil(t)));
        Transformations.switchMap(tanggal, repo::amatiStok).observe(this, baris -> {
            semua = baris;
            tampilkan(false);
            b.rencana.setEnabled(!baris.isEmpty());
        });

        b.bar.sebelumnya.setOnClickListener(v -> geser(-1));
        b.bar.berikutnya.setOnClickListener(v -> geser(1));
        b.bar.tanggal.setOnClickListener(v ->
                pilihDariKalender(tanggal.getValue(), tanggal::setValue));
        b.rencana.setOnClickListener(v -> startActivity(
                new Intent(this, RencanaActivity.class).putExtra(TANGGAL, tanggal.getValue())));
    }

    /** Menampilkan sayuran yang namanya cocok dengan kotak pencarian. */
    private void tampilkan(boolean dariAtas) {
        if (semua == null) {
            return;
        }
        List<Kartu> kartu = new ArrayList<>();
        for (BarisStok x : semua) {
            if (cari.cocok(x.nama)) {
                kartu.add(kartu(x));
            }
        }
        adapter.submitList(kartu, dariAtas ? () -> b.daftar.scrollToPosition(0) : null);
        b.cari.getRoot().setVisibility(semua.isEmpty() ? View.GONE : View.VISIBLE);
        b.kosong.setVisibility(kartu.isEmpty() ? View.VISIBLE : View.GONE);
        if (semua.isEmpty()) {
            b.kosong.setText(R.string.kosong_sayuran);
            b.kosong.setOnClickListener(v -> bukaSayuran());
        } else {
            cari.tampilkanTidakAda(b.kosong, R.string.tidak_ada_sayur);
        }
    }

    @Override
    void saatKeyboard(boolean terbuka) {
        b.rencana.setVisibility(terbuka ? View.GONE : View.VISIBLE);
    }

    /** Dibuka lagi setelah Selesai belanja: tampilkan tanggal daftar belanja itu. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        String diminta = intent.getStringExtra(TANGGAL);
        if (diminta != null) {
            tanggal.setValue(diminta);
        }
    }

    private Kartu kartu(BarisStok x) {
        if (x.dibeli > 0) {
            String beli = jumlah(x.dibeli, x.satuan);
            return x.stokSisa == null
                    ? new Kartu(x.sayuranId, x.nama,
                            getString(R.string.stok_belum_dihitung_beli, beli),
                            getString(R.string.label_isi))
                    : new Kartu(x.sayuranId, x.nama,
                            getString(R.string.stok_rincian_beli,
                                    jumlah(x.stokSisa, x.satuan), beli),
                            getString(R.string.label_stok,
                                    jumlah(x.stokSetelahBelanja(), x.satuan)));
        }
        if (x.targetStok == null || x.stokSisa == null) {
            return new Kartu(x.sayuranId, x.nama, getString(R.string.stok_belum_diisi),
                    getString(R.string.label_isi));
        }
        double butuh = HitungBelanja.kebutuhan(x.targetStok, x.stokSisa);
        String rincian = getString(R.string.stok_rincian,
                jumlah(x.stokSisa, x.satuan), jumlah(x.targetStok, x.satuan));
        String label = butuh == 0 ? getString(R.string.label_cukup)
                : getString(R.string.label_beli, jumlah(butuh, x.satuan));
        return new Kartu(x.sayuranId, x.nama, rincian, label);
    }

    private String jumlah(double nilai, String satuan) {
        return getString(R.string.jumlah_satuan, Angka.jumlah(nilai), satuan);
    }

    private void geser(int hari) {
        tanggal.setValue(Tanggal.geser(tanggal.getValue(), hari));
    }

    private void bukaHitungSisa(long sayuranId) {
        startActivity(new Intent(this, HitungSisaActivity.class)
                .putExtra(TANGGAL, tanggal.getValue())
                .putExtra(HitungSisaActivity.SAYURAN_ID, sayuranId));
    }

    private void bukaSayuran() {
        startActivity(new Intent(this, SayuranActivity.class));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_stok, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_sayuran) {
            bukaSayuran();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(TANGGAL, tanggal.getValue());
    }
}
