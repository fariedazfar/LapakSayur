package id.lapaksayur.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisRencana;
import id.lapaksayur.data.DaftarBelanja;
import id.lapaksayur.databinding.ActivityRencanaBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Tanggal;
import id.lapaksayur.pengingat.NotifikasiPengingat;

/** Kebutuhan, jumlah yang akan dibeli, dan estimasi biaya (FR-04 sampai FR-06). */
public class RencanaActivity extends LayarDasar {

    private ActivityRencanaBinding b;
    private KartuAdapter adapter;
    private String tanggal;
    private List<BarisRencana> semua = Collections.emptyList();
    private boolean tersimpan;
    private boolean selesai;

    public static Intent buka(Context context, String tanggal) {
        return new Intent(context, RencanaActivity.class).putExtra(TANGGAL, tanggal);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityRencanaBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        tanggal = getIntent().getStringExtra(TANGGAL);
        b.keterangan.setText(getString(R.string.rencana_untuk, Tanggal.tampil(tanggal)));

        adapter = new KartuAdapter(this::bukaBarang);
        b.daftar.setAdapter(adapter);
        repo.amatiRencana(tanggal).observe(this, this::tampilkan);
        b.tambah.setOnClickListener(v -> TambahBarang.tampilkan(this, semua, tanggal));
        b.simpan.setOnClickListener(v -> {
            if (tersimpan) {
                bukaDaftar();
                return;
            }
            b.simpan.setEnabled(false); // cegah ketukan ganda
            Latar.jalankan(() -> repo.simpanRencana(tanggal), () -> {
                b.simpan.setEnabled(true);
                NotifikasiPengingat.hapus(this); // daftarnya sudah siap
                bukaDaftar();
            });
        });
    }

    private void tampilkan(List<BarisRencana> hasil) {
        semua = hasil;
        List<Kartu> kartu = new ArrayList<>();
        long total = 0;
        int tanpaHarga = 0;
        boolean stokDiisi = false;
        tersimpan = true;
        selesai = false;
        for (BarisRencana x : hasil) {
            stokDiisi |= x.stokSisa != null;
            tersimpan &= x.sudahTersimpan();
            selesai |= DaftarBelanja.SELESAI.equals(x.statusDaftar);
            if (x.jumlah() == 0) {
                continue;
            }
            Long biaya = x.estimasiBiaya();
            if (biaya == null) {
                tanpaHarga++;
            } else {
                total += biaya;
            }
            kartu.add(new Kartu(x.sayuranId, x.nama, rincian(x),
                    biaya == null ? getString(R.string.isi_harga) : Angka.rupiah(biaya)));
        }
        tersimpan |= selesai; // daftar yang sudah selesai terkunci
        adapter.submitList(kartu);

        b.kosong.setText(stokDiisi ? R.string.kosong_rencana_cukup
                : R.string.kosong_rencana_stok);
        b.kosong.setVisibility(kartu.isEmpty() ? View.VISIBLE : View.GONE);
        b.kotakTotal.setVisibility(kartu.isEmpty() ? View.GONE : View.VISIBLE);
        b.total.setText(Angka.rupiah(total));
        b.tanpaHarga.setText(getResources().getQuantityString(
                R.plurals.tanpa_harga, tanpaHarga, tanpaHarga));
        b.tanpaHarga.setVisibility(tanpaHarga == 0 ? View.GONE : View.VISIBLE);
        b.tambah.setVisibility(selesai ? View.GONE : View.VISIBLE);
        b.simpan.setText(tersimpan ? R.string.buka_daftar : R.string.simpan_daftar);
        b.simpan.setVisibility(kartu.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private String rincian(BarisRencana x) {
        String jumlah = jumlah(x.jumlah(), x.satuan);
        String rincian = x.harga() == null ? getString(R.string.harga_belum_diisi, jumlah)
                : getString(R.string.rencana_hitung, jumlah, Angka.rupiah(x.harga()));
        // Jumlahnya diubah manual, atau stoknya berubah setelah daftar disimpan.
        return x.stokSisa == null || x.jumlah() == x.kebutuhan() ? rincian
                : getString(R.string.beda_dari_stok, rincian, jumlah(x.kebutuhan(), x.satuan));
    }

    private String jumlah(double nilai, String satuan) {
        return getString(R.string.jumlah_satuan, Angka.jumlah(nilai), satuan);
    }

    private void bukaBarang(long sayuranId) {
        if (selesai) {
            return;
        }
        for (BarisRencana x : semua) {
            if (x.sayuranId == sayuranId) {
                BarangDialog.buat(x, tanggal).show(getSupportFragmentManager(), "barang");
            }
        }
    }

    private void bukaDaftar() {
        startActivity(new Intent(this, BelanjaActivity.class).putExtra(TANGGAL, tanggal));
    }
}
