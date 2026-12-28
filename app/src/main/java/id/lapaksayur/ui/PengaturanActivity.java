package id.lapaksayur.ui;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import id.lapaksayur.R;
import id.lapaksayur.databinding.ActivityPengaturanBinding;
import id.lapaksayur.logika.WaktuPengingat;
import id.lapaksayur.pengingat.JadwalPengingat;
import id.lapaksayur.pengingat.NotifikasiPengingat;
import id.lapaksayur.pengingat.PengaturanPengingat;

/** Menyalakan pengingat malam dan memilih jamnya. */
public class PengaturanActivity extends LayarDasar {

    private final ActivityResultLauncher<String> mintaIzin = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), diizinkan -> tampilkan());
    private ActivityPengaturanBinding b;
    private PengaturanPengingat pengaturan;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityPengaturanBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        pengaturan = new PengaturanPengingat(this);

        b.barisAktif.setOnClickListener(v -> ubahAktif(!pengaturan.aktif()));
        b.bukaSetelan.setOnClickListener(v -> bukaSetelanHp());
    }

    /** Izin bisa berubah saat pengguna kembali dari setelan HP. */
    @Override
    protected void onResume() {
        super.onResume();
        tampilkan();
    }

    private void tampilkan() {
        boolean aktif = pengaturan.aktif();
        b.aktif.setChecked(aktif);
        Baris.isi(b.barisJam, R.string.jam_pengingat, "",
                WaktuPengingat.tampil(pengaturan.jam(), pengaturan.menit()), this::pilihJam);
        b.barisJam.getRoot().setVisibility(aktif ? View.VISIBLE : View.GONE);
        b.garis.setVisibility(aktif ? View.VISIBLE : View.GONE);
        b.terblokir.setVisibility(aktif && !NotifikasiPengingat.bisaTampil(this)
                ? View.VISIBLE : View.GONE);
    }

    private void ubahAktif(boolean aktif) {
        pengaturan.simpanAktif(aktif);
        JadwalPengingat.perbarui(this);
        tampilkan();
        if (!aktif) {
            NotifikasiPengingat.hapus(this);
        } else if (Build.VERSION.SDK_INT >= 33 && NotifikasiPengingat.perluIzin(this)) {
            mintaIzin.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void pilihJam() {
        new TimePickerDialog(this, (v, jam, menit) -> {
            pengaturan.simpanWaktu(jam, menit);
            JadwalPengingat.perbarui(this);
            tampilkan();
        }, pengaturan.jam(), pengaturan.menit(), true).show();
    }

    private void bukaSetelanHp() {
        startActivity(Build.VERSION.SDK_INT >= 26
                ? new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())
                : new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
    }
}
