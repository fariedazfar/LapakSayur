package id.lapaksayur.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import java.util.List;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisRencana;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.data.RingkasanBeranda;
import id.lapaksayur.data.RingkasanKeuangan;
import id.lapaksayur.databinding.ActivityBerandaBinding;
import id.lapaksayur.databinding.LangkahBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Tanggal;
import id.lapaksayur.logika.WaktuPengingat;
import id.lapaksayur.pengingat.JadwalPengingat;
import id.lapaksayur.pengingat.NotifikasiPengingat;
import id.lapaksayur.pengingat.PengaturanPengingat;

/** Layar awal: ringkasan stok, belanja, dan uang hari ini (FR-01). */
public class BerandaActivity extends LayarDasar {

    private final MutableLiveData<String> hariIni = new MutableLiveData<>();
    private final ActivityResultLauncher<String> mintaIzin = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), this::jawabTawaran);
    private ActivityBerandaBinding b;
    private PengaturanPengingat pengaturan;
    /** Null selama datanya belum selesai dibaca. */
    private List<BarisStok> stok;
    private List<BarisRencana> rencana;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        b = ActivityBerandaBinding.inflate(getLayoutInflater());
        pasang(b.getRoot());
        pengaturan = new PengaturanPengingat(this);

        hariIni.observe(this, t -> b.tanggal.setText(Tanggal.tampil(t)));
        Transformations.switchMap(hariIni, repo::amatiStok).observe(this, hasil -> {
            stok = hasil;
            tampilkanStok();
        });
        Transformations.switchMap(hariIni, repo::amatiRencana).observe(this, hasil -> {
            rencana = hasil;
            tampilkanStok();
        });
        Transformations.switchMap(hariIni, t -> repo.amatiRingkasan(t, t))
                .observe(this, this::tampilkanUang);

        b.kotak.kotakJudul.setText(R.string.perkiraan_belanja);
        b.kartuOmzet.setOnClickListener(v -> bukaKeuangan());
        b.kartuBiaya.setOnClickListener(v -> bukaKeuangan());
        b.rencana.setOnClickListener(v -> bukaRencana());
        b.tambahSayuran.setOnClickListener(v ->
                startActivity(new Intent(this, SayuranActivity.class)));
        b.tawaranIsi.setText(getString(R.string.tawaran_isi, jamPengingat()));
        b.tawaranYa.setOnClickListener(v -> terimaTawaran());
        b.tawaranTidak.setOnClickListener(v -> jawabTawaran(false));
    }

    /** Aplikasi yang dibiarkan terbuka semalaman harus pindah ke tanggal baru. */
    @Override
    protected void onStart() {
        super.onStart();
        String sekarang = Tanggal.hariIni();
        if (!sekarang.equals(hariIni.getValue())) {
            hariIni.setValue(sekarang);
        }
        tampilkanTawaran(); // mungkin baru dijawab di Pengaturan
        JadwalPengingat.pastikanAda(this);
    }

    // Pengingat malam

    /** Ditanyakan sekali saja. Setelah dijawab, pilihannya diubah di Pengaturan. */
    private void tampilkanTawaran() {
        b.tawaran.setVisibility(pengaturan.sudahDipilih() ? View.GONE : View.VISIBLE);
    }

    private void terimaTawaran() {
        if (Build.VERSION.SDK_INT >= 33 && NotifikasiPengingat.perluIzin(this)) {
            mintaIzin.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            jawabTawaran(true);
        }
    }

    private void jawabTawaran(boolean mau) {
        pengaturan.simpanAktif(mau);
        JadwalPengingat.perbarui(this);
        tampilkanTawaran();
        Toast.makeText(this, mau ? getString(R.string.tawaran_diterima, jamPengingat())
                : getString(R.string.tawaran_ditolak), Toast.LENGTH_LONG).show();
    }

    private String jamPengingat() {
        return WaktuPengingat.tampil(pengaturan.jam(), pengaturan.menit());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_beranda, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_pengaturan) {
            startActivity(new Intent(this, PengaturanActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void tampilkanStok() {
        if (stok == null || rencana == null) {
            return;
        }
        RingkasanBeranda r = RingkasanBeranda.dari(stok, rencana);
        b.kosong.setVisibility(r.sayuran == 0 ? View.VISIBLE : View.GONE);
        b.isi.setVisibility(r.sayuran == 0 ? View.GONE : View.VISIBLE);

        boolean belumMulai = r.dihitung == 0 && r.barang == 0;
        b.kotak.kotakAngka.setText(belumMulai ? getString(R.string.tanda_kosong)
                : Angka.rupiah(r.perkiraan));
        b.kotak.kotakCatatan.setText(belumMulai ? getString(R.string.isi_sisa_dulu)
                : r.barang == 0 ? getString(R.string.semua_cukup)
                : r.tanpaHarga == 0 ? getString(R.string.banyak_barang, r.barang)
                : getString(R.string.banyak_barang_tanpa_harga, r.barang, r.tanpaHarga));

        boolean semuaDihitung = r.dihitung == r.sayuran;
        isiLangkah(b.langkahStok, 1, R.string.langkah_stok, semuaDihitung,
                getString(R.string.langkah_stok_rincian, r.dihitung, r.sayuran),
                this::bukaStok);

        boolean daftarBeres = r.daftarBeres();
        isiLangkah(b.langkahDaftar, 2, R.string.langkah_daftar, daftarBeres,
                getString(!daftarBeres ? R.string.langkah_daftar_belum
                        : r.barang > 0 ? R.string.langkah_daftar_sudah
                        : R.string.langkah_daftar_kosong),
                this::bukaRencana);

        int belum = r.sayuran - r.dihitung;
        Baris.isi(b.barisStok, R.string.stok_sayur,
                r.dihitung == 0 ? getString(R.string.stok_belum_dihitung)
                        : belum == 0 ? getString(R.string.stok_ringkas, r.kurang, r.cukup)
                        : getString(R.string.stok_ringkas_belum, r.kurang, r.cukup, belum),
                "", this::bukaStok);
    }

    private void tampilkanUang(RingkasanKeuangan r) {
        boolean diisi = r.hariOmzet > 0;
        b.omzet.setText(diisi ? Angka.rupiah(r.omzet) : getString(R.string.belum_diisi));
        b.biaya.setText(Angka.rupiah(r.biaya));
        isiLangkah(b.langkahUang, 3, R.string.langkah_uang, diisi,
                diisi ? getString(R.string.langkah_uang_sudah, r.jumlahBiaya)
                        : getString(R.string.omzet_belum_diisi),
                this::bukaKeuangan);
    }

    private void isiLangkah(LangkahBinding x, int nomor, int judul, boolean selesai,
                            String rincian, Runnable saatDiketuk) {
        x.nomor.setText(selesai ? getString(R.string.tanda_selesai) : String.valueOf(nomor));
        x.nomor.setContentDescription(selesai ? getString(R.string.langkah_selesai)
                : getString(R.string.langkah_ke, nomor));
        x.nomor.setBackgroundResource(selesai ? R.drawable.bg_langkah_selesai
                : R.drawable.bg_langkah);
        x.nomor.setTextColor(ContextCompat.getColor(this,
                selesai ? R.color.putih : R.color.teks));
        x.judul.setText(judul);
        x.rincian.setText(rincian);
        x.getRoot().setOnClickListener(v -> saatDiketuk.run());
    }

    private void bukaStok() {
        MenuBawah.buka(this, StokActivity.class);
    }

    private void bukaKeuangan() {
        MenuBawah.buka(this, KeuanganActivity.class);
    }

    private void bukaRencana() {
        startActivity(new Intent(this, RencanaActivity.class)
                .putExtra(TANGGAL, hariIni.getValue()));
    }
}
