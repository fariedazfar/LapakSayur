package id.lapaksayur.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Collections;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.data.BarisRencana;
import id.lapaksayur.data.DaftarBelanja;
import id.lapaksayur.data.Pembelian;
import id.lapaksayur.databinding.ActivityBelanjaBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Tanggal;

/**
 * Daftar yang dipakai di pasar: status tiap barang dan pembeliannya (FR-06 sampai FR-08).
 * Tanpa TANGGAL, layar ini membuka daftar terbaru.
 */
public class BelanjaActivity extends LayarDasar {

    private ActivityBelanjaBinding b;
    private String tanggal;
    private boolean selesai;
    private int belumDicatat;
    private List<BarisBelanja> barang = Collections.emptyList();
    private List<BarisRencana> semuaSayuran = Collections.emptyList();

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityBelanjaBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        b.ringkasan.setVisibility(View.GONE);
        b.tambah.setVisibility(View.GONE);
        b.selesai.setVisibility(View.GONE);

        String diminta = state != null && state.containsKey(TANGGAL)
                ? state.getString(TANGGAL) : getIntent().getStringExtra(TANGGAL);
        if (diminta != null) {
            mulai(diminta);
        } else {
            Latar.jalankan(() -> repo.tanggalDaftarTerbaru(), terbaru -> {
                if (terbaru != null) {
                    mulai(terbaru);
                } else {
                    b.kosong.setText(R.string.kosong_belanja);
                    b.kosong.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private void mulai(String tanggalDaftar) {
        tanggal = tanggalDaftar;
        b.ringkasan.setVisibility(View.VISIBLE);
        b.selesai.setVisibility(View.VISIBLE);
        b.kosong.setText(R.string.kosong_barang);

        BelanjaAdapter adapter = new BelanjaAdapter(this::bukaBaris, this::bukaStatus);
        b.daftar.setAdapter(adapter);
        repo.amatiBarang(tanggal).observe(this, hasil -> {
            barang = hasil;
            adapter.submitList(hasil);
            tampilkanRingkasan();
        });
        repo.amatiDaftar(tanggal).observe(this, daftar -> {
            selesai = daftar != null && DaftarBelanja.SELESAI.equals(daftar.statusDaftar);
            b.tanggal.setText(selesai ? getString(R.string.daftar_selesai)
                    : getString(R.string.rencana_untuk, Tanggal.tampil(tanggal)));
            b.tambah.setVisibility(selesai ? View.GONE : View.VISIBLE);
            b.selesai.setText(selesai ? R.string.buka_lagi : R.string.selesai_belanja);
        });
        repo.amatiRencana(tanggal).observe(this, hasil -> semuaSayuran = hasil);

        b.tambah.setOnClickListener(v ->
                TambahBarang.tampilkan(this, semuaSayuran, tanggal));
        b.selesai.setOnClickListener(v -> {
            if (selesai) {
                Latar.jalankan(() -> repo.ubahSelesai(tanggal, false), () -> { });
            } else if (belumDicatat > 0) {
                tanyaSelesai();
            } else {
                tutupDaftar();
            }
        });
    }

    private void tampilkanRingkasan() {
        int sudah = 0;
        long perkiraan = 0;
        long tercatat = 0;
        belumDicatat = 0;
        for (BarisBelanja x : barang) {
            sudah += x.sudahDibeli() ? 1 : 0;
            belumDicatat += x.perluDicatat() ? 1 : 0;
            perkiraan += x.estimasiBiaya() == null ? 0 : x.estimasiBiaya();
            tercatat += x.totalDibayar;
        }
        b.kemajuan.setText(getString(R.string.kemajuan, sudah, barang.size()));
        b.batang.setMax(Math.max(1, barang.size()));
        b.batang.setProgress(sudah);
        b.perkiraan.setText(getString(R.string.ringkas_perkiraan, Angka.rupiah(perkiraan)));
        b.tercatat.setText(getString(R.string.ringkas_tercatat, Angka.rupiah(tercatat)));
        b.kosong.setVisibility(barang.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Belum dibeli: ubah rencananya. Sudah dibeli: catat atau perbaiki pembeliannya. */
    private void bukaBaris(BarisBelanja x) {
        if (selesai) {
            return;
        }
        if (x.kaliBeli > 0) {
            Latar.jalankan(() -> repo.daftarPembelian(x.detailId),
                    semua -> pilihPembelian(x, semua));
        } else if (x.sudahDibeli()) {
            startActivity(PembelianActivity.buka(this, x.detailId, 0));
        } else {
            for (BarisRencana r : semuaSayuran) {
                if (r.sayuranId == x.sayuranId) {
                    BarangDialog.buat(r, tanggal).show(getSupportFragmentManager(), "barang");
                }
            }
        }
    }

    private void bukaStatus(BarisBelanja x) {
        if (!selesai) {
            StatusDialog.buat(x, BelanjaAdapter.rincian(this, x))
                    .show(getSupportFragmentManager(), "status");
        }
    }

    private void pilihPembelian(BarisBelanja x, List<Pembelian> semua) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        String[] pilihan = new String[semua.size()];
        for (int i = 0; i < pilihan.length; i++) {
            Pembelian p = semua.get(i);
            pilihan[i] = getString(R.string.satu_pembelian,
                    getString(R.string.jumlah_satuan, Angka.jumlah(p.jumlahAktual), x.satuan),
                    Angka.rupiah(p.totalAktual), Tanggal.tampil(p.tanggal));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.pembelian_barang, x.nama))
                .setItems(pilihan, (d, i) -> startActivity(
                        PembelianActivity.buka(this, x.detailId, semua.get(i).id)))
                .setPositiveButton(R.string.beli_lagi, (d, w) -> startActivity(
                        PembelianActivity.buka(this, x.detailId, 0)))
                .setNegativeButton(R.string.batal, null)
                .show();
    }

    private void tanyaSelesai() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getResources().getQuantityString(
                        R.plurals.tanya_selesai, belumDicatat, belumDicatat))
                .setMessage(R.string.penjelasan_selesai)
                .setPositiveButton(R.string.selesai_saja, (d, w) -> tutupDaftar())
                .setNegativeButton(R.string.kembali, null)
                .show();
    }

    /** Menutup daftar, lalu menampilkan stok yang sudah bertambah. */
    private void tutupDaftar() {
        Latar.jalankan(() -> repo.ubahSelesai(tanggal, true), () -> {
            startActivity(new Intent(this, StokActivity.class)
                    .putExtra(TANGGAL, tanggal)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            finish();
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        if (tanggal != null) {
            state.putString(TANGGAL, tanggal);
        }
    }
}
