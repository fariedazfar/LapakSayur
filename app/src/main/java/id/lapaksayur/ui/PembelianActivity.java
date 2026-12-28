package id.lapaksayur.ui;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Calendar;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.data.Pembelian;
import id.lapaksayur.databinding.ActivityPembelianBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.HitungBelanja;
import id.lapaksayur.logika.Tanggal;

/** Mencatat jumlah dan harga yang benar-benar dibayar (FR-08). */
public class PembelianActivity extends LayarDasar {

    private static final String DETAIL_ID = "detail_id";
    /** 0 berarti pembelian baru. */
    private static final String PEMBELIAN_ID = "pembelian_id";
    private static final long UANG_MAKS = 999_999_999;

    private ActivityPembelianBinding b;
    private long detailId;
    private long pembelianId;
    private String tanggal;
    private BarisBelanja barang;
    /** Pembelian lain untuk barang yang sama, tidak termasuk yang sedang diisi. */
    private double dibeliLain;

    static Intent buka(Context c, long detailId, long pembelianId) {
        return new Intent(c, PembelianActivity.class)
                .putExtra(DETAIL_ID, detailId).putExtra(PEMBELIAN_ID, pembelianId);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityPembelianBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        detailId = getIntent().getLongExtra(DETAIL_ID, 0);
        pembelianId = getIntent().getLongExtra(PEMBELIAN_ID, 0);
        pilihTanggal(state == null ? Tanggal.hariIni() : state.getString(TANGGAL));

        b.simpan.setEnabled(false);
        b.hapus.setVisibility(pembelianId == 0 ? View.GONE : View.VISIBLE);
        b.simpan.setOnClickListener(v -> simpan());
        b.hapus.setOnClickListener(v -> tanyaHapus());
        b.tanggal.setOnClickListener(v -> bukaKalender());

        // Setelah layar diputar, isian yang sedang diketik dipertahankan.
        boolean isiUlang = state == null;
        Latar.jalankan(() -> repo.satuBarang(detailId), x ->
                Latar.jalankan(() -> repo.cariPembelian(pembelianId), p ->
                        tampilkan(x, p, isiUlang)));
    }

    private void tampilkan(BarisBelanja x, @Nullable Pembelian p, boolean isi) {
        barang = x;
        dibeliLain = x.dibeli - (p == null ? 0 : p.jumlahAktual);
        b.nama.setText(x.nama);
        b.rencana.setText(x.jumlahRencana == 0 ? getString(R.string.di_luar_rencana)
                : getString(R.string.rencana_ringkas, jumlah(x.jumlahRencana)));
        b.labelJumlah.setText(getString(R.string.jumlah_dibeli, x.satuan));
        b.kotakHarga.setHint(getString(R.string.harga_sebenarnya, x.satuan));
        // BR-03: perkiraan hanya petunjuk, tidak diisikan sebagai harga sebenarnya.
        b.kotakHarga.setHelperText(x.hargaEstimasi == null ? null
                : getString(R.string.petunjuk_perkiraan, Angka.rupiah(x.hargaEstimasi)));
        b.judulStok.setText(getString(R.string.stok_jadi, x.nama));
        if (isi) {
            if (p != null) {
                b.jumlah.setText(Angka.jumlah(p.jumlahAktual));
                b.harga.setText(String.valueOf(p.hargaAktual));
                b.total.setText(String.valueOf(p.totalAktual));
                pilihTanggal(p.tanggal);
            } else {
                double kurang = HitungBelanja.kebutuhan(x.jumlahRencana, x.dibeli);
                b.jumlah.setText(kurang == 0 ? "" : Angka.jumlah(kurang));
                b.harga.requestFocus();
            }
        }
        // Dipasang setelah isian awal, supaya total hasil koreksi tidak dihitung ulang.
        b.jumlah.addTextChangedListener(new SaatBerubah(() -> {
            b.jumlah.setError(null);
            hitungTotal();
            hitungStok();
        }));
        b.harga.addTextChangedListener(new SaatBerubah(() -> {
            b.kotakHarga.setError(null);
            hitungTotal();
        }));
        b.total.addTextChangedListener(new SaatBerubah(() -> b.kotakTotal.setError(null)));
        b.kurang.setOnClickListener(v -> IsianJumlah.geser(b.jumlah, x.satuan, -1));
        b.tambah.setOnClickListener(v -> IsianJumlah.geser(b.jumlah, x.satuan, 1));
        hitungStok();
        b.simpan.setEnabled(true);
    }

    /** Total = jumlah x harga. Pengguna masih bisa menggantinya setelah itu. */
    private void hitungTotal() {
        Double jumlah = Angka.bacaJumlah(b.jumlah.getText().toString());
        Long harga = Angka.bacaHarga(String.valueOf(b.harga.getText()));
        if (jumlah == null || harga == null) {
            b.total.setText("");
            return;
        }
        long total = HitungBelanja.estimasiBiaya(jumlah, harga);
        b.total.setText(total > UANG_MAKS ? "" : String.valueOf(total));
    }

    /** BR-05: stok setelah belanja = sisa + semua pembelian. */
    private void hitungStok() {
        Double jumlah = Angka.bacaJumlah(b.jumlah.getText().toString());
        double dibeli = HitungBelanja.tambah(dibeliLain, jumlah == null ? 0 : jumlah);
        double sisa = barang.stokSisa == null ? 0 : barang.stokSisa;
        b.stok.setText(jumlah(HitungBelanja.tambah(sisa, dibeli)));
        b.hitunganStok.setText(barang.stokSisa == null
                ? getString(R.string.hanya_beli, jumlah(dibeli))
                : getString(R.string.sisa_tambah_beli, jumlah(sisa), jumlah(dibeli)));
    }

    private String jumlah(double nilai) {
        return getString(R.string.jumlah_satuan, Angka.jumlah(nilai), barang.satuan);
    }

    private void simpan() {
        Double jumlah = Angka.bacaJumlah(b.jumlah.getText().toString());
        Long harga = Angka.bacaHarga(String.valueOf(b.harga.getText()));
        Long total = Angka.bacaHarga(String.valueOf(b.total.getText()));
        if (jumlah == null || jumlah == 0) {
            b.jumlah.setError(getString(R.string.salah_jumlah_nol));
            b.jumlah.requestFocus();
        }
        if (harga == null) {
            b.kotakHarga.setError(getString(R.string.salah_harga));
        }
        if (total == null) {
            b.kotakTotal.setError(getString(R.string.salah_harga));
        }
        if (jumlah == null || jumlah == 0 || harga == null || total == null) {
            return;
        }
        b.simpan.setEnabled(false); // cegah ketukan ganda
        String dibayar = tanggal;
        Latar.jalankan(() -> repo.simpanPembelian(pembelianId, detailId, dibayar,
                jumlah, harga, total), this::finish);
    }

    private void tanyaHapus() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tanya_hapus_pembelian)
                .setMessage(R.string.penjelasan_hapus_pembelian)
                .setPositiveButton(R.string.hapus, (d, w) -> Latar.jalankan(
                        () -> repo.hapusPembelian(pembelianId), this::finish))
                .setNegativeButton(R.string.batal, null)
                .show();
    }

    private void bukaKalender() {
        Calendar k = Tanggal.kalender(tanggal);
        new DatePickerDialog(this,
                (v, tahun, bulan, hari) -> pilihTanggal(Tanggal.dari(tahun, bulan, hari)),
                k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void pilihTanggal(String baru) {
        tanggal = baru;
        b.tanggal.setText(getString(R.string.dibayar_pada, Tanggal.tampil(baru)));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString(TANGGAL, tanggal);
    }
}
