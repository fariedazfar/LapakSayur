package id.lapaksayur.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static id.lapaksayur.ui.Uji.buka;
import static id.lapaksayur.ui.Uji.isiDaftar;
import static id.lapaksayur.ui.Uji.ketuk;
import static id.lapaksayur.ui.Uji.tampak;
import static id.lapaksayur.ui.Uji.teks;
import static id.lapaksayur.ui.Uji.tunggu;

import android.app.Activity;
import android.content.Intent;
import android.os.Looper;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.util.Pair;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.concurrent.atomic.AtomicBoolean;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.data.LapakDatabase;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.logika.Periode;
import id.lapaksayur.logika.Tanggal;

/** Pencarian nama di Stok, Data sayuran, dan Riwayat, serta filter tanggal di Riwayat. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
public class AlurCariTest {

    private final String hariIni = Tanggal.hariIni();
    private final String lama = Tanggal.geser(hariIni, -40);
    private LapakRepository repo;

    @Before
    public void siapkan() throws Exception {
        Uji.databaseBaru();
        repo = new LapakRepository(
                LapakDatabase.ambil(ApplicationProvider.getApplicationContext()));
    }

    @Test
    public void dataSayuranDicariSambilMengetik() throws Exception {
        tambahSayuran();
        ActivityController<SayuranActivity> layar = buka(SayuranActivity.class, new Intent());
        SayuranActivity a = layar.get();
        tunggu(() -> isiDaftar(a).equals("Bayam|kg|\nCabai Merah|kg|\nCabai Rawit|kg|\nJahe|kg|"));

        teks(a, R.id.isian_cari, "CABAI");
        tunggu(() -> isiDaftar(a).equals("Cabai Merah|kg|\nCabai Rawit|kg|"));
        Gambar.simpan(a, "cari_sayuran");

        teks(a, R.id.isian_cari, "wortel");
        tunggu(() -> tampak(a, R.id.kosong));
        assertTrue(teks(a, R.id.kosong).startsWith("Tidak ada sayur yang cocok dengan “wortel”."));

        // Kata yang dicari bertahan saat layar diputar
        layar.recreate();
        SayuranActivity baru = layar.get();
        tunggu(() -> tampak(baru, R.id.kosong));
        assertEquals("wortel", teks(baru, R.id.isian_cari));

        ketuk(baru, R.id.kosong);
        assertEquals("", teks(baru, R.id.isian_cari));
        tunggu(() -> isiDaftar(baru).startsWith("Bayam|kg|\nCabai Merah"));
        assertFalse(tampak(baru, R.id.kosong));

        // Tanda silang ada selama kotaknya terisi, walau kursor sudah pindah
        TextInputLayout kotak = baru.findViewById(R.id.kotak_cari);
        assertFalse(kotak.isEndIconVisible());
        teks(baru, R.id.isian_cari, "jahe");
        assertTrue(kotak.isEndIconVisible());
        kotak.findViewById(com.google.android.material.R.id.text_input_end_icon).performClick();
        assertEquals("", teks(baru, R.id.isian_cari));
        assertFalse(kotak.isEndIconVisible());
    }

    /** HP yang umum lebarnya 360dp: keempat pilihan tanggal harus muat dalam satu baris. */
    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    public void pilihanTanggalMuatSatuBaris() throws Exception {
        RiwayatActivity a = buka(RiwayatActivity.class,
                RiwayatActivity.buka(ApplicationProvider.getApplicationContext(),
                        Periode.dari(Periode.Jenis.BULAN, hariIni), R.id.tab_stok)).get();
        assertEquals(a.findViewById(R.id.hari_ini).getTop(),
                a.findViewById(R.id.pilih_tanggal).getTop());
        Gambar.simpan(a, "riwayat_360");
    }

    @Test
    public void tanpaSayuranKotakCariTidakTampil() throws Exception {
        SayuranActivity a = buka(SayuranActivity.class, new Intent()).get();
        tunggu(() -> tampak(a, R.id.kosong));
        assertFalse(tampak(a, R.id.cari));
        assertTrue(teks(a, R.id.kosong).startsWith("Belum ada sayuran."));

        StokActivity stok = buka(StokActivity.class, new Intent()).get();
        tunggu(() -> tampak(stok, R.id.kosong));
        assertFalse(tampak(stok, R.id.cari));
        ketuk(stok, R.id.kosong);
        assertEquals(SayuranActivity.class.getName(),
                shadowOf(stok).getNextStartedActivity().getComponent().getClassName());
    }

    @Test
    public void stokDicariSambilMengetik() throws Exception {
        tambahSayuran();
        StokActivity a = buka(StokActivity.class, new Intent()).get();
        tunggu(() -> tampak(a, R.id.cari) && !isiDaftar(a).isEmpty());
        teks(a, R.id.isian_cari, "rawit");
        tunggu(() -> isiDaftar(a).equals("Cabai Rawit|Belum diisi|Isi"));
        Gambar.simpan(a, "cari_stok");

        // Tanggal diganti: pencarian tetap berlaku
        ketuk(a, R.id.sebelumnya);
        tunggu(() -> isiDaftar(a).equals("Cabai Rawit|Belum diisi|Isi"));

        teks(a, R.id.isian_cari, "zzz");
        tunggu(() -> tampak(a, R.id.kosong));
        assertTrue(teks(a, R.id.kosong).startsWith("Tidak ada sayur yang cocok"));
        Gambar.simpan(a, "cari_stok_kosong");
        assertTrue("rencana tidak bergantung pada pencarian",
                a.findViewById(R.id.rencana).isEnabled());
        ketuk(a, R.id.kosong);
        tunggu(() -> isiDaftar(a).startsWith("Bayam|"));
    }

    /** Di HP kecil, menu dan tombol di atas keyboard akan menutupi hasil pencarian. */
    @Test
    public void menuMenyingkirSaatKeyboardTerbuka() {
        StokActivity a = buka(StokActivity.class, new Intent()).get();
        kirimKeyboard(a, 600);
        assertFalse(tampak(a, R.id.menu_bawah));
        assertFalse(tampak(a, R.id.rencana));
        assertEquals(600, a.findViewById(R.id.akar).getPaddingBottom());
        kirimKeyboard(a, 0);
        assertTrue(tampak(a, R.id.menu_bawah));
        assertTrue(tampak(a, R.id.rencana));
        assertEquals(0, a.findViewById(R.id.akar).getPaddingBottom());
    }

    @Test
    public void riwayatDicariDanDisaringTanggalnya() throws Exception {
        tambahSayuran();
        jalankan(() -> {
            beli("Jahe", hariIni, 105_000);
            beli("Bayam", hariIni, 20_000);
            beli("Jahe", lama, 90_000);
            repo.simpanOmzet(hariIni, 500_000, "");
        });
        // Dibuka dari Laporan mingguan: periodenya sama, jadi "7 hari" yang menyala
        ActivityController<RiwayatActivity> layar = buka(RiwayatActivity.class,
                RiwayatActivity.buka(ApplicationProvider.getApplicationContext(),
                        Periode.dari(Periode.Jenis.TUJUH_HARI, hariIni), R.id.tab_belanja));
        RiwayatActivity a = layar.get();
        tunggu(() -> teks(a, R.id.jumlah_total).equals("Rp125.000"));
        assertEquals(R.id.tujuh_hari, dipilih(a));

        // Jumlah di kanan mengikuti hasil pencarian
        teks(a, R.id.isian_cari, "jahe");
        tunggu(() -> teks(a, R.id.jumlah_total).equals("Rp105.000"));
        assertTrue(isiDaftar(a).startsWith("Jahe|"));
        Gambar.simpan(a, "cari_riwayat");
        pilih(a, R.id.tab_stok);
        tunggu(() -> teks(a, R.id.jumlah_total).equals("1 catatan"));

        // Omzet tidak punya nama sayur, jadi tidak ikut disaring
        pilih(a, R.id.tab_omzet);
        tunggu(() -> teks(a, R.id.jumlah_total).equals("Rp500.000"));
        assertFalse(tampak(a, R.id.cari));
        pilih(a, R.id.tab_belanja);
        tunggu(() -> tampak(a, R.id.cari) && teks(a, R.id.jumlah_total).equals("Rp105.000"));

        // Tombol cepat
        pilih(a, R.id.hari_ini);
        assertEquals(Tanggal.tampil(hariIni), teks(a, R.id.periode));
        pilih(a, R.id.bulan_ini);
        assertEquals(Periode.dari(Periode.Jenis.BULAN, hariIni).tampil(), teks(a, R.id.periode));

        // Kalender dibatalkan: pilihan sebelumnya menyala lagi
        pilih(a, R.id.pilih_tanggal);
        kalender(a).dismiss();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(R.id.bulan_ini, dipilih(a));

        // Rentang sendiri, dan layar diputar saat kalender masih terbuka
        pilih(a, R.id.pilih_tanggal);
        layar.recreate();
        RiwayatActivity baru = layar.get();
        shadowOf(Looper.getMainLooper()).idle();
        pilihRentang(baru, lama, Tanggal.geser(lama, 2));
        tunggu(() -> teks(baru, R.id.jumlah_total).equals("Rp90.000"));
        assertEquals(R.id.pilih_tanggal, dipilih(baru));
        String rentang = Periode.rentang(lama, Tanggal.geser(lama, 2)).tampil();
        assertEquals(rentang, teks(baru, R.id.periode));

        // Tidak ketemu
        teks(baru, R.id.isian_cari, "bayam");
        tunggu(() -> tampak(baru, R.id.kosong));
        assertTrue(teks(baru, R.id.kosong)
                .startsWith("Tidak ada catatan “bayam” pada periode ini."));
        assertEquals("Rp0", teks(baru, R.id.jumlah_total));
        Gambar.simpan(baru, "cari_riwayat_kosong");

        // Rentang dan kata bertahan setelah diputar
        layar.recreate();
        RiwayatActivity lagi = layar.get();
        tunggu(() -> tampak(lagi, R.id.kosong));
        assertEquals(rentang, teks(lagi, R.id.periode));
        assertEquals(R.id.pilih_tanggal, dipilih(lagi));
        ketuk(lagi, R.id.kosong);
        tunggu(() -> teks(lagi, R.id.jumlah_total).equals("Rp90.000"));

        // Periode yang memang kosong memakai pesan lain
        pilihRentang(lagi, Tanggal.geser(lama, -9), Tanggal.geser(lama, -8));
        tunggu(() -> tampak(lagi, R.id.kosong));
        assertEquals("Belum ada catatan pada periode ini.", teks(lagi, R.id.kosong));
    }

    private void tambahSayuran() throws InterruptedException {
        jalankan(() -> {
            for (String nama : new String[] {"Jahe", "Cabai Rawit", "Bayam", "Cabai Merah"}) {
                repo.tambahSayuran(nama, "kg");
            }
        });
    }

    private void beli(String nama, String tanggal, long total) {
        for (BarisStok x : repo.daftarStok(tanggal)) {
            if (x.nama.equals(nama)) {
                repo.simpanStok(x.sayuranId, tanggal, 7, 2);
                repo.simpanBarang(x.sayuranId, tanggal, 5, null);
            }
        }
        repo.simpanRencana(tanggal);
        LapakDatabase db = LapakDatabase.ambil(ApplicationProvider.getApplicationContext());
        for (BarisBelanja x : db.belanjaDao().barang(tanggal)) {
            if (x.nama.equals(nama)) {
                repo.simpanPembelian(0, x.detailId, tanggal, 5, total / 5, total);
            }
        }
    }

    private static void kirimKeyboard(Activity a, int tinggi) {
        ViewCompat.dispatchApplyWindowInsets(a.findViewById(R.id.akar),
                new WindowInsetsCompat.Builder()
                        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, tinggi))
                        .setVisible(WindowInsetsCompat.Type.ime(), tinggi > 0).build());
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static int dipilih(Activity a) {
        return ((ChipGroup) a.findViewById(R.id.rentang)).getCheckedChipId();
    }

    private static DialogFragment kalender(RiwayatActivity a) {
        a.getSupportFragmentManager().executePendingTransactions();
        return (DialogFragment) a.getSupportFragmentManager()
                .findFragmentByTag(RiwayatActivity.KALENDER);
    }

    /** Memilih rentang di kalender yang sedang terbuka, atau membukanya dulu. */
    @SuppressWarnings("unchecked")
    private static void pilihRentang(RiwayatActivity a, String mulai, String akhir)
            throws ReflectiveOperationException {
        if (kalender(a) == null) {
            pilih(a, R.id.pilih_tanggal);
        }
        MaterialDatePicker<Pair<Long, Long>> k =
                (MaterialDatePicker<Pair<Long, Long>>) kalender(a);
        java.lang.reflect.Method m =
                MaterialDatePicker.class.getDeclaredMethod("getDateSelector");
        m.setAccessible(true);
        ((com.google.android.material.datepicker.DateSelector<Pair<Long, Long>>) m.invoke(k))
                .setSelection(new Pair<>(Tanggal.keUtc(mulai), Tanggal.keUtc(akhir)));
        View simpan = k.requireDialog().findViewById(
                com.google.android.material.R.id.confirm_button);
        simpan.setEnabled(true);
        simpan.performClick();
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static void pilih(Activity a, int tombol) {
        a.findViewById(tombol).performClick();
        shadowOf(Looper.getMainLooper()).idle();
    }

    private static void jalankan(Runnable kerja) throws InterruptedException {
        AtomicBoolean siap = new AtomicBoolean();
        Latar.jalankan(kerja, () -> siap.set(true));
        tunggu(siap::get);
    }
}
