package id.lapaksayur.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static id.lapaksayur.ui.Uji.buka;
import static id.lapaksayur.ui.Uji.ketuk;
import static id.lapaksayur.ui.Uji.tampak;
import static id.lapaksayur.ui.Uji.teks;
import static id.lapaksayur.ui.Uji.tunggu;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Looper;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowDialog;

import java.util.Calendar;
import java.util.concurrent.atomic.AtomicBoolean;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.data.LapakDatabase;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.logika.Tanggal;
import id.lapaksayur.pengingat.JadwalPengingat;
import id.lapaksayur.pengingat.PengaturanPengingat;

/** Pengingat malam: tawaran, Pengaturan, alarm, dan notifikasinya. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
public class AlurPengingatTest {

    private final Application app = ApplicationProvider.getApplicationContext();
    private final PengaturanPengingat pengaturan = new PengaturanPengingat(app);
    private LapakRepository repo;

    @Before
    public void databaseBaru() throws Exception {
        Uji.databaseBaru();
        repo = new LapakRepository(LapakDatabase.ambil(app));
    }

    @Test
    public void tawaranDiBerandaMemasangAlarmJamDelapanMalam() throws Exception {
        jalankan(() -> repo.tambahSayuran("Jahe", "kg"));
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        tunggu(() -> tampak(beranda, R.id.isi));
        assertTrue(tampak(beranda, R.id.tawaran));
        assertNull("belum ditanya, belum ada alarm", alarm());
        Gambar.simpan(beranda, "beranda_tawaran");

        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        ketuk(beranda, R.id.tawaran_ya);
        assertFalse(tampak(beranda, R.id.tawaran));
        Calendar waktu = waktuAlarm();
        assertEquals(20, waktu.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, waktu.get(Calendar.MINUTE));
        assertTrue(waktu.after(Calendar.getInstance()));
    }

    @Test
    public void menolakTawaranTidakMemasangAlarm() {
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        ketuk(beranda, R.id.tawaran_tidak);
        assertFalse(tampak(beranda, R.id.tawaran));
        assertNull(alarm());
        assertFalse(tampak(buka(BerandaActivity.class, new Intent()).get(), R.id.tawaran));
    }

    @Test
    public void pengaturanMengubahJamDanMematikan() throws Exception {
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        assertTrue(shadowOf(beranda).clickMenuItem(R.id.menu_pengaturan));
        ActivityController<PengaturanActivity> layar = buka(PengaturanActivity.class,
                shadowOf(beranda).getNextStartedActivity());
        PengaturanActivity a = layar.get();
        assertFalse(tampak(a, R.id.baris_jam));

        ketuk(a, R.id.baris_aktif);
        assertTrue("izin belum diberikan", tampak(a, R.id.terblokir));
        Gambar.simpan(a, "pengaturan_terblokir");
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        layar.pause().resume(); // kembali dari setelan HP
        assertFalse(tampak(a, R.id.terblokir));
        Gambar.simpan(a, "pengaturan");

        ketuk(a, R.id.baris_jam);
        TimePickerDialog jam = (TimePickerDialog) ShadowDialog.getLatestDialog();
        jam.updateTime(21, 30);
        jam.getButton(TimePickerDialog.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("21.30", teks(a, R.id.nilai));
        assertEquals(21, waktuAlarm().get(Calendar.HOUR_OF_DAY));
        assertEquals("alarm lama diganti, bukan ditambah", 1, semuaAlarm());

        ketuk(a, R.id.baris_aktif);
        assertNull(alarm());
    }

    @Test
    public void notifikasiMengikutiLangkahYangBelumSelesai() throws Exception {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        nyalakan();
        String tanggal = tanggalAlarm();

        // Belum ada sayuran: aplikasi belum dipakai, jangan mengganggu
        bunyikan();
        assertNull(notifikasi());

        // Sisa belum dihitung: buka Stok
        jalankan(() -> repo.tambahSayuran("Jahe", "kg"));
        bunyikan();
        assertEquals("Daftar belanja besok belum siap", judul());
        periksaTujuan(StokActivity.class, tanggal);

        // Sudah dihitung, daftar belum disimpan: buka Rencana
        jalankan(() -> {
            for (BarisStok x : repo.daftarStok(tanggal)) {
                repo.simpanStok(x.sayuranId, tanggal, 7, 2);
            }
        });
        bunyikan();
        periksaTujuan(RencanaActivity.class, tanggal);

        // Menyimpan daftar menghapus notifikasinya, dan malamnya tidak diingatkan
        RencanaActivity rencana = buka(RencanaActivity.class,
                RencanaActivity.buka(app, tanggal)).get();
        tunggu(() -> tampak(rencana, R.id.simpan));
        ketuk(rencana, R.id.simpan);
        tunggu(() -> notifikasi() == null);
        bunyikan();
        assertNull(notifikasi());
        assertNotNull("malam berikutnya tetap terjadwal", alarm());
    }

    @Test
    public void semuaStokCukupAtauDaftarBesokSudahAda() throws Exception {
        String hariIni = "2026-12-25";
        String besok = "2026-12-26";
        jalankan(() -> {
            repo.tambahSayuran("Jahe", "kg");
            long jahe = repo.daftarStok(hariIni).get(0).sayuranId;
            assertEquals(LapakRepository.Persiapan.HITUNG_SISA, repo.persiapanBesok(hariIni));
            repo.simpanBarang(jahe, besok, 5, 20_000L);
            assertEquals("masih draf", LapakRepository.Persiapan.HITUNG_SISA,
                    repo.persiapanBesok(hariIni));
            repo.simpanRencana(besok);
            assertEquals(LapakRepository.Persiapan.SIAP, repo.persiapanBesok(hariIni));
            repo.simpanStok(jahe, "2026-12-20", 7, 7);
            assertEquals("semua cukup", LapakRepository.Persiapan.SIAP,
                    repo.persiapanBesok("2026-12-20"));
        });
    }

    @Test
    public void alarmDipasangLagiSetelahHpDinyalakanUlang() {
        pengaturan.simpanAktif(true);
        assertNull(alarm());
        app.sendBroadcast(new Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(app.getPackageName()));
        shadowOf(Looper.getMainLooper()).idle();
        assertNotNull(alarm());
        assertNull("menyalakan HP bukan waktunya mengingatkan", notifikasi());
    }

    @Test
    @Config(sdk = 24)
    public void berjalanDiAndroid7TanpaIzin() throws Exception {
        jalankan(() -> repo.tambahSayuran("Jahe", "kg"));
        BerandaActivity beranda = buka(BerandaActivity.class, new Intent()).get();
        ketuk(beranda, R.id.tawaran_ya);
        bunyikan();
        assertNotNull(notifikasi());
        assertFalse(tampak(buka(PengaturanActivity.class, new Intent()).get(), R.id.terblokir));
    }

    private void nyalakan() {
        pengaturan.simpanAktif(true);
        JadwalPengingat.perbarui(app);
    }

    private ShadowAlarmManager.ScheduledAlarm alarm() {
        return shadowOf(app.getSystemService(AlarmManager.class)).peekNextScheduledAlarm();
    }

    private int semuaAlarm() {
        return shadowOf(app.getSystemService(AlarmManager.class)).getScheduledAlarms().size();
    }

    private Calendar waktuAlarm() {
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(alarm().getTriggerAtMs());
        return k;
    }

    private String tanggalAlarm() {
        Calendar k = waktuAlarm();
        return Tanggal.dari(k.get(Calendar.YEAR), k.get(Calendar.MONTH),
                k.get(Calendar.DAY_OF_MONTH));
    }

    /** Mengirim titipan alarm seperti yang dilakukan Android, lalu menunggu pemeriksaannya. */
    private void bunyikan() throws Exception {
        java.util.Set<Thread> sebelum = Thread.getAllStackTraces().keySet();
        alarm().operation.send();
        shadowOf(Looper.getMainLooper()).idle();
        for (Thread t : Thread.getAllStackTraces().keySet()) {
            if (!sebelum.contains(t) && t.getName().startsWith("Thread-")) {
                t.join(10_000);
            }
        }
    }

    private Notification notifikasi() {
        return shadowOf(app.getSystemService(NotificationManager.class)).getNotification(1);
    }

    private String judul() {
        return notifikasi().extras.getString(Notification.EXTRA_TITLE);
    }

    private void periksaTujuan(Class<?> layar, String tanggal) {
        Intent[] semua = shadowOf(notifikasi().contentIntent).getSavedIntents();
        Intent terakhir = semua[semua.length - 1];
        assertEquals(BerandaActivity.class.getName(), semua[0].getComponent().getClassName());
        assertEquals(layar.getName(), terakhir.getComponent().getClassName());
        assertEquals(tanggal, terakhir.getStringExtra(LayarDasar.TANGGAL));
    }

    private static void jalankan(Runnable kerja) throws InterruptedException {
        AtomicBoolean siap = new AtomicBoolean();
        Throwable[] salah = new Throwable[1];
        Latar.jalankan(() -> {
            try {
                kerja.run();
            } catch (Throwable t) {
                salah[0] = t;
            }
        }, () -> siap.set(true));
        tunggu(siap::get);
        if (salah[0] != null) {
            throw new AssertionError(salah[0]);
        }
    }
}
