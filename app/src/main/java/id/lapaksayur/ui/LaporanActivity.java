package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import id.lapaksayur.R;
import id.lapaksayur.data.KeuanganHarian;
import id.lapaksayur.data.RingkasanKeuangan;
import id.lapaksayur.databinding.ActivityLaporanBinding;
import id.lapaksayur.databinding.ItemBatangBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Periode;
import id.lapaksayur.logika.Tanggal;

/** Ringkasan uang per hari, tujuh hari, atau bulan (FR-10). */
public class LaporanActivity extends LayarDasar {

    private static final String JENIS = "jenis";
    private static final int TINGGI_BATANG_DP = 84;

    private final MutableLiveData<Periode> periode = new MutableLiveData<>();
    private ActivityLaporanBinding b;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityLaporanBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        periode.setValue(state == null
                ? Periode.dari(Periode.Jenis.TUJUH_HARI, Tanggal.hariIni())
                : Periode.dari(Periode.Jenis.valueOf(state.getString(JENIS)),
                        state.getString(TANGGAL)));

        b.kotak.kotakJudul.setText(R.string.masuk_kurang_keluar);
        b.bar.sebelumnya.setContentDescription(getString(R.string.periode_sebelumnya));
        b.bar.berikutnya.setContentDescription(getString(R.string.periode_berikutnya));

        periode.observe(this, p -> b.bar.tanggal.setText(p.tampil()));
        Transformations.switchMap(periode, p -> repo.amatiRingkasan(p.mulai, p.akhir))
                .observe(this, this::tampilkanRingkasan);
        Transformations.switchMap(periode, p -> repo.amatiOmzet(p.mulai, p.akhir))
                .observe(this, this::tampilkanGrafik);

        b.bar.sebelumnya.setOnClickListener(v -> periode.setValue(periode.getValue().geser(-1)));
        b.bar.berikutnya.setOnClickListener(v -> periode.setValue(periode.getValue().geser(1)));
        b.bar.tanggal.setOnClickListener(v -> pilihDariKalender(periode.getValue().akhir,
                t -> periode.setValue(Periode.dari(periode.getValue().jenis, t))));
        b.lihatRiwayat.setOnClickListener(v -> bukaRiwayat(R.id.tab_stok));
    }

    /** Dipasang di sini agar pilihan yang dipulihkan setelah layar diputar tidak dianggap ketukan. */
    @Override
    protected void onPostCreate(@Nullable Bundle state) {
        super.onPostCreate(state);
        b.pilihan.check(tombolUntuk(periode.getValue().jenis));
        b.pilihan.addOnButtonCheckedListener((grup, tombol, dipilih) -> {
            if (dipilih) {
                periode.setValue(Periode.dari(jenisUntuk(tombol), Tanggal.hariIni()));
            }
        });
    }

    private void tampilkanRingkasan(RingkasanKeuangan r) {
        boolean diisi = r.hariOmzet > 0;
        b.kotak.kotakAngka.setText(Angka.rupiah(r.selisih()));
        b.kotak.kotakCatatan.setText(diisi ? R.string.belum_tentu_untung
                : R.string.omzet_belum_diisi);
        Baris.isi(b.barisOmzet, R.string.omzet,
                diisi ? getString(R.string.hari_diisi, r.hariOmzet)
                        : getString(R.string.omzet_belum_diisi),
                diisi ? Angka.rupiah(r.omzet) : getString(R.string.tanda_kosong),
                () -> bukaRiwayat(R.id.tab_omzet));
        Baris.isi(b.barisBelanja, R.string.belanja_sayur,
                getString(R.string.otomatis_dari_pembelian), Angka.rupiah(-r.belanja),
                () -> bukaRiwayat(R.id.tab_belanja));
        Baris.isi(b.barisBiaya, R.string.biaya_usaha,
                getString(R.string.banyak_catatan, r.jumlahBiaya), Angka.rupiah(-r.biaya),
                () -> bukaRiwayat(R.id.tab_biaya));
    }

    /** Tujuh batang. Yang tertinggi 84dp, yang lain mengikuti perbandingan omzetnya. */
    private void tampilkanGrafik(List<KeuanganHarian> semua) {
        Periode p = periode.getValue();
        b.batang.removeAllViews();
        Map<String, Long> omzet = new HashMap<>();
        long tertinggi = 0;
        for (KeuanganHarian k : semua) {
            omzet.put(k.tanggal, k.omzet);
            tertinggi = Math.max(tertinggi, k.omzet);
        }
        if (p.jenis != Periode.Jenis.TUJUH_HARI || tertinggi == 0) {
            b.grafik.setVisibility(View.GONE);
            return;
        }
        b.grafik.setVisibility(View.VISIBLE);
        float tinggiPenuh = TINGGI_BATANG_DP * getResources().getDisplayMetrics().density;
        for (int i = 0; i < 7; i++) {
            String t = Tanggal.geser(p.mulai, i);
            Long nilai = omzet.get(t); // null berarti hari itu belum diisi
            ItemBatangBinding x =
                    ItemBatangBinding.inflate(getLayoutInflater(), b.batang, true);
            x.sumbu.setText(Tanggal.sumbu(t));
            x.nilaiBatang.setText(nilai == null ? "" : Angka.ribuan(nilai));
            ViewGroup.LayoutParams ukuran = x.isiBatang.getLayoutParams();
            ukuran.height = nilai == null ? 0 : Math.round(tinggiPenuh * nilai / tertinggi);
            x.isiBatang.setLayoutParams(ukuran);
            x.getRoot().setContentDescription(Tanggal.tampil(t) + ": "
                    + (nilai == null ? getString(R.string.belum_diisi) : Angka.rupiah(nilai)));
        }
    }

    private void bukaRiwayat(int tab) {
        startActivity(RiwayatActivity.buka(this, periode.getValue(), tab));
    }

    private static int tombolUntuk(Periode.Jenis jenis) {
        return jenis == Periode.Jenis.HARI ? R.id.harian
                : jenis == Periode.Jenis.BULAN ? R.id.bulanan : R.id.tujuh_hari;
    }

    private static Periode.Jenis jenisUntuk(int tombol) {
        return tombol == R.id.harian ? Periode.Jenis.HARI
                : tombol == R.id.bulanan ? Periode.Jenis.BULAN : Periode.Jenis.TUJUH_HARI;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(JENIS, periode.getValue().jenis.name());
        state.putString(TANGGAL, periode.getValue().akhir);
    }
}
