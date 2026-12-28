package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.KeuanganHarian;
import id.lapaksayur.data.Pengeluaran;
import id.lapaksayur.data.RingkasanKeuangan;
import id.lapaksayur.databinding.ActivityKeuanganBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Periode;
import id.lapaksayur.logika.Tanggal;

/** Omzet, belanja sayur, dan biaya usaha pada satu tanggal (FR-09). */
public class KeuanganActivity extends LayarDasar {

    private final MutableLiveData<String> tanggal = new MutableLiveData<>();
    private ActivityKeuanganBinding b;
    /** Null bila omzet tanggal ini belum diisi. */
    private KeuanganHarian omzet;
    private List<Pengeluaran> semuaBiaya = Collections.emptyList();

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityKeuanganBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        tanggal.setValue(state == null ? Tanggal.hariIni() : state.getString(TANGGAL));
        b.kotak.kotakJudul.setText(R.string.masuk_kurang_keluar);

        KartuAdapter adapter = new KartuAdapter(this::ubahBiaya);
        b.daftar.setAdapter(adapter);

        // switchMap: setiap tanggal berganti, data yang diamati ikut berganti.
        tanggal.observe(this, t -> b.bar.tanggal.setText(Tanggal.tampil(t)));
        Transformations.switchMap(tanggal, t -> repo.amatiRingkasan(t, t))
                .observe(this, this::tampilkanRingkasan);
        Transformations.switchMap(tanggal, t -> repo.amatiOmzet(t, t)).observe(this, hasil -> {
            omzet = hasil.isEmpty() ? null : hasil.get(0);
            b.catatOmzet.setText(omzet == null ? R.string.catat_omzet : R.string.ubah_omzet);
        });
        Transformations.switchMap(tanggal, t -> repo.amatiPengeluaran(t, t))
                .observe(this, hasil -> {
                    semuaBiaya = hasil;
                    List<Kartu> kartu = new ArrayList<>();
                    for (Pengeluaran p : hasil) {
                        kartu.add(new Kartu(p.id, p.kategori,
                                p.catatan == null ? "" : p.catatan, Angka.rupiah(p.nominal)));
                    }
                    adapter.submitList(kartu);
                    b.kosong.setVisibility(hasil.isEmpty() ? View.VISIBLE : View.GONE);
                });

        b.bar.sebelumnya.setOnClickListener(v -> geser(-1));
        b.bar.berikutnya.setOnClickListener(v -> geser(1));
        b.bar.tanggal.setOnClickListener(v ->
                pilihDariKalender(tanggal.getValue(), this::gantiTanggal));
        b.catatOmzet.setOnClickListener(v -> bukaOmzet());
        b.tambahBiaya.setOnClickListener(v -> BiayaDialog.buat(tanggal.getValue(), null)
                .show(getSupportFragmentManager(), "biaya"));
    }

    private void tampilkanRingkasan(RingkasanKeuangan r) {
        boolean diisi = r.hariOmzet > 0;
        b.kotak.kotakAngka.setText(Angka.rupiah(r.selisih()));
        b.kotak.kotakCatatan.setText(diisi ? R.string.belum_tentu_untung
                : R.string.omzet_belum_diisi);
        Baris.isi(b.barisOmzet, R.string.omzet,
                getString(diisi ? R.string.total_jualan : R.string.omzet_belum_diisi),
                diisi ? Angka.rupiah(r.omzet) : getString(R.string.tanda_kosong),
                this::bukaOmzet);
        Baris.isi(b.barisBelanja, R.string.belanja_sayur,
                getString(R.string.otomatis_dari_pembelian), Angka.rupiah(-r.belanja),
                () -> startActivity(RiwayatActivity.buka(this,
                        Periode.dari(Periode.Jenis.HARI, tanggal.getValue()),
                        R.id.tab_belanja)));
        Baris.isi(b.barisBiaya, R.string.biaya_usaha,
                getString(R.string.banyak_catatan, r.jumlahBiaya),
                Angka.rupiah(-r.biaya), null);
    }

    private void bukaOmzet() {
        OmzetDialog.buat(tanggal.getValue(), omzet).show(getSupportFragmentManager(), "omzet");
    }

    private void ubahBiaya(long id) {
        for (Pengeluaran p : semuaBiaya) {
            if (p.id == id) {
                BiayaDialog.buat(p.tanggal, p).show(getSupportFragmentManager(), "biaya");
            }
        }
    }

    private void geser(int hari) {
        gantiTanggal(Tanggal.geser(tanggal.getValue(), hari));
    }

    private void gantiTanggal(String baru) {
        omzet = null; // jangan sampai isian tanggal lama terbawa
        tanggal.setValue(baru);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(TANGGAL, tanggal.getValue());
    }
}
