package id.lapaksayur.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static id.lapaksayur.ui.Uji.buka;
import static id.lapaksayur.ui.Uji.isi;
import static id.lapaksayur.ui.Uji.isiDaftar;
import static id.lapaksayur.ui.Uji.kartuPertama;
import static id.lapaksayur.ui.Uji.ketuk;
import static id.lapaksayur.ui.Uji.tampak;
import static id.lapaksayur.ui.Uji.teks;
import static id.lapaksayur.ui.Uji.tunggu;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.util.concurrent.atomic.AtomicBoolean;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.logika.Tanggal;

/** Menu bawah, Beranda, Keuangan, Laporan, dan Riwayat (FR-01, FR-09, FR-10). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
public class AlurKeuanganTest {

    private final String hariIni = Tanggal.hariIni();

    @Before
    public void databaseBaru() throws Exception {
        Uji.databaseBaru();
    }

    @Test
    public void menuBawahMembukaKelimaLayar() {
        Class<?>[] layar = {BerandaActivity.class, StokActivity.class, BelanjaActivity.class,
                KeuanganActivity.class, LaporanActivity.class};
        int[] menu = {R.id.menu_beranda, R.id.menu_stok, R.id.menu_belanja,
                R.id.menu_keuangan, R.id.menu_laporan};
        for (int i = 0; i < layar.length; i++) {
            Activity a = buka(layar[i].asSubclass(Activity.class), new Intent()).get();
            BottomNavigationView bawah = a.findViewById(R.id.menu_bawah);
            assertEquals("menu yang menyala", menu[i], bawah.getSelectedItemId());
            bawah.findViewById(menu[i]).performClick();
            assertNull("menu yang sedang dibuka tidak membuka ulang",
                    shadowOf(a).getNextStartedActivity());

            int tujuan = (i + 1) % layar.length;
            bawah.findViewById(menu[tujuan]).performClick();
            // Beranda selalu di dasar, jadi tombol kembali dari menu mana pun ke Beranda.
            Intent terakhir = shadowOf(a).getNextStartedActivity();
            Intent berikut = shadowOf(a).getNextStartedActivity();
            if (berikut != null) {
                boolean berandaDulu = terakhir.getComponent().getClassName()
                        .equals(BerandaActivity.class.getName());
                assertTrue(berandaDulu || berikut.getComponent().getClassName()
                        .equals(BerandaActivity.class.getName()));
                terakhir = berandaDulu ? berikut : terakhir;
            }
            assertEquals(layar[tujuan].getName(), terakhir.getComponent().getClassName());
            assertEquals("tanda menu tidak pindah di layar lama",
                    menu[i], bawah.getSelectedItemId());
        }
    }

    /** Jam di atas (40) dan garis navigasi di bawah (48) tidak boleh menutupi isi layar. */
    @Test
    public void toolbarDanMenuMemberiRuangUntukTepiLayar() {
        KeuanganActivity a = buka(KeuanganActivity.class, new Intent()).get();
        View toolbar = a.findViewById(R.id.toolbar);
        View menu = a.findViewById(R.id.menu_bawah);
        int tinggiToolbar = toolbar.getHeight();
        int tinggiMenu = menu.getHeight();
        WindowInsetsCompat tepi = new WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 40, 0, 48)).build();
        // Dua kali, karena Android bisa mengirimnya berulang.
        for (int i = 0; i < 2; i++) {
            ViewCompat.dispatchApplyWindowInsets(a.findViewById(R.id.akar), tepi);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals(tinggiToolbar + 40, toolbar.getHeight());
        assertEquals(tinggiMenu + 48, menu.getHeight());
        assertEquals("menu menempel di dasar layar",
                a.findViewById(R.id.akar).getHeight(), menu.getBottom());
    }

    @Test
    public void berandaKosongMengajakMenambahSayuran() throws Exception {
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        tunggu(() -> tampak(beranda, R.id.kosong));
        assertFalse(tampak(beranda, R.id.isi));
        Gambar.simpan(beranda, "beranda_kosong");
        ketuk(beranda, R.id.tambah_sayuran);
        assertEquals(SayuranActivity.class.getName(),
                shadowOf(beranda).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void omzetDanBiayaSampaiLaporan() throws Exception {
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        siapkan(beranda.repo);

        // Beranda: 2 dari 3 dihitung, jahe perlu dibeli
        tunggu(() -> teks(beranda, R.id.kotak_angka).equals("Rp100.000"));
        assertEquals("1 barang", teks(beranda, R.id.kotak_catatan));
        assertEquals("2 dari 3 sudah dihitung", rincian(beranda, R.id.langkah_stok));
        assertEquals("Periksa jumlah dan harga dulu", rincian(beranda, R.id.langkah_daftar));
        assertEquals("Omzet belum diisi", rincian(beranda, R.id.langkah_uang));
        assertEquals("1 masih kurang, 1 cukup, 1 belum dihitung",
                rincian(beranda, R.id.baris_stok));
        assertEquals("Belum diisi", teks(beranda, R.id.omzet));

        // AC-06: omzet
        ActivityController<KeuanganActivity> layarKeuangan =
                buka(KeuanganActivity.class, new Intent());
        KeuanganActivity keuangan = layarKeuangan.get();
        tunggu(() -> rincian(keuangan, R.id.baris_omzet).equals("Omzet belum diisi"));
        assertEquals("Catat omzet", teks(keuangan, R.id.catat_omzet));
        ketuk(keuangan, R.id.catat_omzet);
        Dialog omzet = ShadowDialog.getLatestDialog();
        omzet.findViewById(R.id.simpan).performClick();
        assertTrue("isian kosong tidak boleh menutup lembar", omzet.isShowing());
        isi(omzet, R.id.uang, "1250000");
        Gambar.simpan(omzet, "catat_omzet");
        omzet.findViewById(R.id.simpan).performClick();
        tunggu(() -> teks(keuangan, R.id.kotak_angka).equals("Rp1.250.000"));
        assertEquals("Ubah omzet", teks(keuangan, R.id.catat_omzet));

        // Biaya: 0 ditolak, lalu dua biaya disimpan
        ketuk(keuangan, R.id.tambah_biaya);
        Dialog biaya = ShadowDialog.getLatestDialog();
        isi(biaya, R.id.uang, "0");
        biaya.findViewById(R.id.simpan).performClick();
        assertTrue("biaya 0 tidak boleh disimpan", biaya.isShowing());
        isi(biaya, R.id.uang, "25000");
        Gambar.simpan(biaya, "catat_biaya");
        biaya.findViewById(R.id.simpan).performClick();
        tunggu(() -> isiDaftar(keuangan).equals("Bensin||Rp25.000"));
        ketuk(keuangan, R.id.tambah_biaya);
        Dialog upah = ShadowDialog.getLatestDialog();
        upah.findViewById(R.id.upah).performClick();
        isi(upah, R.id.uang, "15000");
        isi(upah, R.id.catatan, "Budi");
        upah.findViewById(R.id.simpan).performClick();
        tunggu(() -> isiDaftar(keuangan).equals("Bensin||Rp25.000\nUpah|Budi|Rp15.000"));
        assertEquals("2 catatan", rincian(keuangan, R.id.baris_biaya));

        // Pembelian sayur masuk sendiri dari Belanja (BR-07)
        jalankan(() -> {
            LapakRepository repo = keuangan.repo;
            repo.simpanRencana(hariIni);
            for (BarisStok x : repo.daftarStok(hariIni)) {
                if (x.nama.equals("Jahe")) {
                    repo.simpanPembelian(0, detailJahe(repo), hariIni, 5, 21_000, 105_000);
                }
            }
        });
        tunggu(() -> teks(keuangan, R.id.kotak_angka).equals("Rp1.105.000"));
        assertEquals("−Rp105.000", nilai(keuangan, R.id.baris_belanja));
        assertEquals("−Rp40.000", nilai(keuangan, R.id.baris_biaya));
        Gambar.simpan(keuangan, "keuangan");

        // Biaya lama dibuka lagi dengan isinya, lalu dihapus setelah ditanya
        kartuPertama(keuangan).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        Dialog ubah = ShadowDialog.getLatestDialog();
        assertEquals("25000", teks(ubah, R.id.uang));
        ubah.findViewById(R.id.hapus).performClick();
        AlertDialog tanya = (AlertDialog) ShadowDialog.getLatestDialog();
        tanya.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        tunggu(() -> isiDaftar(keuangan).equals("Upah|Budi|Rp15.000"));

        // Tanggal lain kosong, dan tanggalnya bertahan saat layar diputar
        ketuk(keuangan, R.id.sebelumnya);
        String kemarin = Tanggal.tampil(Tanggal.geser(hariIni, -1));
        assertEquals(kemarin, teks(keuangan, R.id.tanggal));
        tunggu(() -> teks(keuangan, R.id.kotak_angka).equals("Rp0"));
        layarKeuangan.recreate();
        assertEquals(kemarin, teks(layarKeuangan.get(), R.id.tanggal));

        // Beranda ikut berubah
        tunggu(() -> teks(beranda, R.id.omzet).equals("Rp1.250.000"));
        tunggu(() -> rincian(beranda, R.id.langkah_uang).equals("Omzet dan 1 biaya tercatat"));
        tunggu(() -> rincian(beranda, R.id.langkah_daftar).equals("Sudah disimpan"));
        assertEquals("✓", nomor(beranda, R.id.langkah_daftar));
        assertEquals("1", nomor(beranda, R.id.langkah_stok));
        assertEquals("Rp15.000", teks(beranda, R.id.biaya));
        Gambar.simpan(beranda, "beranda");

        periksaLaporan(beranda.repo);
    }

    private void periksaLaporan(LapakRepository repo) throws Exception {
        jalankan(() -> {
            long[] omzet = {1_100_000, 1_180_000, 980_000, 1_320_000, 1_400_000};
            for (int i = 0; i < omzet.length; i++) {
                repo.simpanOmzet(Tanggal.geser(hariIni, i - 6), omzet[i], "");
            }
            repo.simpanOmzet(Tanggal.geser(hariIni, -7), 9_000_000, "");
        });
        ActivityController<LaporanActivity> layar = buka(LaporanActivity.class, new Intent());
        LaporanActivity laporan = layar.get();
        // 5.980.000 + 1.250.000 - 105.000 - 15.000; hari ke-8 tidak ikut
        tunggu(() -> teks(laporan, R.id.kotak_angka).equals("Rp7.110.000"));
        assertEquals("6 hari diisi", rincian(laporan, R.id.baris_omzet));
        LinearLayout grafik = laporan.findViewById(R.id.batang);
        tunggu(() -> grafik.getChildCount() == 7);
        assertEquals("1.400", teksDalam(grafik.getChildAt(4), R.id.nilai_batang));
        assertEquals("kemarin belum diisi", "",
                teksDalam(grafik.getChildAt(5), R.id.nilai_batang));
        int tertinggi = grafik.getChildAt(4).findViewById(R.id.isi_batang)
                .getLayoutParams().height;
        int terendah = grafik.getChildAt(2).findViewById(R.id.isi_batang)
                .getLayoutParams().height;
        assertEquals(0.7, (double) terendah / tertinggi, 0.02);
        Gambar.simpan(laporan, "laporan");

        pilih(laporan, R.id.harian);
        tunggu(() -> teks(laporan, R.id.kotak_angka).equals("Rp1.130.000"));
        assertFalse(tampak(laporan, R.id.grafik));
        ketuk(laporan, R.id.sebelumnya);
        tunggu(() -> teks(laporan, R.id.kotak_angka).equals("Rp0"));
        ketuk(laporan, R.id.berikutnya);

        // Riwayat memakai periode yang sama dengan laporan
        ketuk(laporan, R.id.baris_belanja);
        RiwayatActivity riwayat = buka(RiwayatActivity.class,
                shadowOf(laporan).getNextStartedActivity()).get();
        String t = Tanggal.tampil(hariIni);
        tunggu(() -> isiDaftar(riwayat).equals("Jahe|" + t + "\n5 kg × Rp21.000|Rp105.000"));
        assertEquals("Rp105.000", teks(riwayat, R.id.jumlah_total));
        pilih(riwayat, R.id.tab_stok);
        tunggu(() -> isiDaftar(riwayat).equals("Bayam|" + t + "\nSisa 3 kg, target 3 kg|Cukup\n"
                + "Jahe|" + t + "\nSisa 2 kg, beli 5 kg|Stok 7 kg"));
        assertEquals("2 catatan", teks(riwayat, R.id.jumlah_total));
        Gambar.simpan(riwayat, "riwayat");
        pilih(riwayat, R.id.tab_omzet);
        tunggu(() -> isiDaftar(riwayat).equals(t + "||Rp1.250.000"));
        pilih(riwayat, R.id.tab_biaya);
        tunggu(() -> isiDaftar(riwayat).equals("Upah|" + t + "\nBudi|Rp15.000"));

        // Layar diputar: pilihan periode tetap
        layar.recreate();
        tunggu(() -> teks(layar.get(), R.id.kotak_angka).equals("Rp1.130.000"));
        assertFalse(tampak(layar.get(), R.id.grafik));
    }

    /** Bayam cukup, jahe kurang 5 kg seharga Rp20.000, tomat belum dihitung. */
    private void siapkan(LapakRepository repo) throws InterruptedException {
        jalankan(() -> {
            for (String nama : new String[] {"Bayam", "Jahe", "Tomat"}) {
                repo.tambahSayuran(nama, "kg");
            }
            for (BarisStok x : repo.daftarStok(hariIni)) {
                if (x.nama.equals("Bayam")) {
                    repo.simpanStok(x.sayuranId, hariIni, 3, 3);
                } else if (x.nama.equals("Jahe")) {
                    repo.simpanStok(x.sayuranId, hariIni, 7, 2);
                    repo.simpanBarang(x.sayuranId, hariIni, 5, 20_000L);
                }
            }
        });
    }

    /** Satu-satunya barang di daftar, jadi id-nya 1. */
    private static long detailJahe(LapakRepository repo) {
        assertEquals("Jahe", repo.satuBarang(1).nama);
        return 1;
    }

    private static void jalankan(Runnable kerja) throws InterruptedException {
        AtomicBoolean siap = new AtomicBoolean();
        Latar.jalankan(kerja, () -> siap.set(true));
        tunggu(siap::get);
    }

    /** Tombol pilihan tidak memakai pendengar ketukan, jadi hasil performClick selalu false. */
    private static void pilih(Activity a, int tombol) {
        a.findViewById(tombol).performClick();
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static String rincian(Activity a, int baris) {
        return teksDalam(a.findViewById(baris), R.id.rincian);
    }

    private static String nilai(Activity a, int baris) {
        return teksDalam(a.findViewById(baris), R.id.nilai);
    }

    private static String nomor(Activity a, int langkah) {
        return teksDalam(a.findViewById(langkah), R.id.nomor);
    }

    private static String teksDalam(View induk, int id) {
        return ((TextView) induk.findViewById(id)).getText().toString();
    }
}
