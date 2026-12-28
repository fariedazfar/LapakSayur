package id.lapaksayur.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Pair;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.google.android.material.datepicker.MaterialDatePicker;

import java.util.ArrayList;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.KeuanganHarian;
import id.lapaksayur.data.Pengeluaran;
import id.lapaksayur.data.RiwayatPembelian;
import id.lapaksayur.data.RiwayatStok;
import id.lapaksayur.databinding.ActivityRiwayatBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.HitungBelanja;
import id.lapaksayur.logika.Periode;
import id.lapaksayur.logika.Tanggal;

/** Catatan stok, belanja, omzet, dan biaya di balik angka Laporan (FR-10). */
public class RiwayatActivity extends LayarDasar {

    private static final String JENIS = "jenis";
    private static final String TAB = "tab";
    private static final String MULAI = "mulai";
    private static final String AKHIR = "akhir";
    static final String KALENDER = "kalender";

    /** Satu kartu beserta uangnya, supaya jumlah di pojok kanan mengikuti hasil pencarian. */
    private static final class Catatan {
        final Kartu kartu;
        final long uang;

        Catatan(Kartu kartu, long uang) {
            this.kartu = kartu;
            this.uang = uang;
        }
    }

    private final MutableLiveData<Integer> tab = new MutableLiveData<>();
    private final MutableLiveData<Periode> periode = new MutableLiveData<>();
    private final KartuAdapter adapter = new KartuAdapter(null);
    private ActivityRiwayatBinding b;
    private KotakCari cari;
    /** Null selama data masih dibaca dari database. */
    @Nullable
    private List<Catatan> semua;

    static Intent buka(Context c, Periode periode, int tab) {
        return new Intent(c, RiwayatActivity.class).putExtra(JENIS, periode.jenis.name())
                .putExtra(TANGGAL, periode.akhir).putExtra(TAB, tab);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityRiwayatBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        periode.setValue(state == null
                ? Periode.dari(Periode.Jenis.valueOf(getIntent().getStringExtra(JENIS)),
                        getIntent().getStringExtra(TANGGAL))
                : Periode.rentang(state.getString(MULAI), state.getString(AKHIR)));

        b.daftar.setAdapter(adapter);
        cari = new KotakCari(b.cari, () -> tampilkan(true));
        // Ganti periode atau tab: baca ulang database. Mengetik cukup menyaring yang sudah dibaca.
        Transformations.switchMap(periode, p ->
                Transformations.switchMap(tab, t -> amati(p, t))).observe(this, hasil -> {
            semua = hasil;
            tampilkan(false);
        });
        b.pilihan.addOnButtonCheckedListener((grup, tombol, dipilih) -> {
            if (dipilih) {
                tab.setValue(tombol);
            }
        });
        if (state == null) {
            b.pilihan.check(getIntent().getIntExtra(TAB, R.id.tab_stok));
        } // setelah layar diputar, pilihannya dipulihkan oleh Android

        periode.observe(this, p -> {
            b.periode.setText(p.tampil());
            tandaiRentang();
        });
        b.hariIni.setOnClickListener(v -> pilihPeriode(Periode.Jenis.HARI));
        b.tujuhHari.setOnClickListener(v -> pilihPeriode(Periode.Jenis.TUJUH_HARI));
        b.bulanIni.setOnClickListener(v -> pilihPeriode(Periode.Jenis.BULAN));
        b.pilihTanggal.setOnClickListener(v -> bukaKalender());
        sambungkanKalender();
    }

    private LiveData<List<Catatan>> amati(Periode p, int tombol) {
        if (tombol == R.id.tab_belanja) {
            return Transformations.map(repo.amatiRiwayatPembelian(p.mulai, p.akhir),
                    this::belanja);
        } else if (tombol == R.id.tab_omzet) {
            return Transformations.map(repo.amatiOmzet(p.mulai, p.akhir), this::omzet);
        } else if (tombol == R.id.tab_biaya) {
            return Transformations.map(repo.amatiPengeluaran(p.mulai, p.akhir), this::biaya);
        }
        return Transformations.map(repo.amatiRiwayatStok(p.mulai, p.akhir), this::stok);
    }

    /** Omzet dan biaya tidak punya nama sayur, jadi kotak pencariannya disembunyikan. */
    private void tampilkan(boolean dariAtas) {
        if (semua == null) {
            return;
        }
        boolean tabStok = tab.getValue() == R.id.tab_stok;
        boolean bisaDicari = tabStok || tab.getValue() == R.id.tab_belanja;
        List<Kartu> kartu = new ArrayList<>();
        long total = 0;
        for (Catatan c : semua) {
            if (!bisaDicari || cari.cocok(c.kartu.judul)) {
                kartu.add(c.kartu);
                total += c.uang;
            }
        }
        adapter.submitList(kartu, dariAtas ? () -> b.daftar.scrollToPosition(0) : null);
        b.jumlahTotal.setText(tabStok ? getString(R.string.banyak_catatan, kartu.size())
                : Angka.rupiah(total));
        b.cari.getRoot().setVisibility(bisaDicari ? View.VISIBLE : View.GONE);
        b.kosong.setVisibility(kartu.isEmpty() ? View.VISIBLE : View.GONE);
        if (semua.isEmpty()) {
            b.kosong.setText(R.string.kosong_riwayat);
            b.kosong.setOnClickListener(null);
        } else {
            cari.tampilkanTidakAda(b.kosong, R.string.tidak_ada_catatan);
        }
    }

    // Filter tanggal

    private void pilihPeriode(Periode.Jenis jenis) {
        periode.setValue(Periode.dari(jenis, Tanggal.hariIni()));
    }

    /** Menyalakan tombol yang tanggalnya sama dengan periode sekarang. */
    private void tandaiRentang() {
        Periode p = periode.getValue();
        String hariIni = Tanggal.hariIni();
        b.rentang.check(
                p.samaTanggal(Periode.dari(Periode.Jenis.HARI, hariIni)) ? R.id.hari_ini
                : p.samaTanggal(Periode.dari(Periode.Jenis.TUJUH_HARI, hariIni)) ? R.id.tujuh_hari
                : p.samaTanggal(Periode.dari(Periode.Jenis.BULAN, hariIni)) ? R.id.bulan_ini
                : R.id.pilih_tanggal);
    }

    private void bukaKalender() {
        if (getSupportFragmentManager().findFragmentByTag(KALENDER) != null) {
            return; // tombolnya diketuk dua kali
        }
        Periode p = periode.getValue();
        MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText(R.string.pilih_rentang)
                .setSelection(new Pair<>(Tanggal.keUtc(p.mulai), Tanggal.keUtc(p.akhir)))
                .build().showNow(getSupportFragmentManager(), KALENDER);
        sambungkanKalender();
    }

    /** Dipanggil juga saat layar dibuat, karena kalender tetap terbuka setelah layar diputar. */
    @SuppressWarnings("unchecked")
    private void sambungkanKalender() {
        MaterialDatePicker<Pair<Long, Long>> kalender = (MaterialDatePicker<Pair<Long, Long>>)
                getSupportFragmentManager().findFragmentByTag(KALENDER);
        if (kalender != null) {
            kalender.addOnPositiveButtonClickListener(x -> periode.setValue(
                    Periode.rentang(Tanggal.dariUtc(x.first), Tanggal.dariUtc(x.second))));
            kalender.addOnDismissListener(x -> tandaiRentang()); // juga saat dibatalkan
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(MULAI, periode.getValue().mulai);
        state.putString(AKHIR, periode.getValue().akhir);
    }

    // Isi tiap tab

    private List<Catatan> stok(List<RiwayatStok> semua) {
        List<Catatan> hasil = new ArrayList<>();
        for (RiwayatStok x : semua) {
            String sisa = jumlah(x.stokSisa, x.satuan);
            double butuh = HitungBelanja.kebutuhan(x.targetStok, x.stokSisa);
            String rincian = x.dibeli > 0
                    ? getString(R.string.stok_rincian_beli, sisa, jumlah(x.dibeli, x.satuan))
                    : getString(R.string.stok_rincian, sisa, jumlah(x.targetStok, x.satuan));
            String label = x.dibeli > 0 ? getString(R.string.label_stok,
                            jumlah(x.stokSetelahBelanja(), x.satuan))
                    : butuh == 0 ? getString(R.string.label_cukup)
                    : getString(R.string.label_beli, jumlah(butuh, x.satuan));
            hasil.add(new Catatan(
                    new Kartu(x.id, x.nama, denganTanggal(x.tanggal, rincian), label), 0));
        }
        return hasil;
    }

    private List<Catatan> belanja(List<RiwayatPembelian> semua) {
        List<Catatan> hasil = new ArrayList<>();
        for (RiwayatPembelian x : semua) {
            hasil.add(new Catatan(new Kartu(x.id, x.nama, denganTanggal(x.tanggal,
                    getString(R.string.rencana_hitung, jumlah(x.jumlahAktual, x.satuan),
                            Angka.rupiah(x.hargaAktual))), Angka.rupiah(x.totalAktual)),
                    x.totalAktual));
        }
        return hasil;
    }

    private List<Catatan> omzet(List<KeuanganHarian> semua) {
        List<Catatan> hasil = new ArrayList<>();
        for (KeuanganHarian x : semua) {
            hasil.add(new Catatan(new Kartu(x.id, Tanggal.tampil(x.tanggal),
                    x.catatan == null ? "" : x.catatan, Angka.rupiah(x.omzet)), x.omzet));
        }
        return hasil;
    }

    private List<Catatan> biaya(List<Pengeluaran> semua) {
        List<Catatan> hasil = new ArrayList<>();
        for (Pengeluaran x : semua) {
            hasil.add(new Catatan(new Kartu(x.id, x.kategori, x.catatan == null
                    ? Tanggal.tampil(x.tanggal) : denganTanggal(x.tanggal, x.catatan),
                    Angka.rupiah(x.nominal)), x.nominal));
        }
        return hasil;
    }

    private String denganTanggal(String tanggal, String rincian) {
        return getString(R.string.dua_baris, Tanggal.tampil(tanggal), rincian);
    }

    private String jumlah(double nilai, String satuan) {
        return getString(R.string.jumlah_satuan, Angka.jumlah(nilai), satuan);
    }
}
