package id.lapaksayur.pengingat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import id.lapaksayur.R;
import id.lapaksayur.ui.RencanaActivity;
import id.lapaksayur.ui.StokActivity;

/** Membuat dan menghapus notifikasi "Daftar belanja besok belum siap". */
public final class NotifikasiPengingat {

    static final int NOMOR = 1;
    private static final String SALURAN = "pengingat_belanja";

    private NotifikasiPengingat() {
    }

    /** Android 13 ke atas mewajibkan izin sebelum aplikasi boleh memberi notifikasi. */
    public static boolean perluIzin(Context context) {
        return Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED;
    }

    /** False bila pengguna menutup notifikasi aplikasi ini di setelan HP. */
    public static boolean bisaTampil(Context context) {
        if (perluIzin(context)
                || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false;
        }
        if (Build.VERSION.SDK_INT < 26) {
            return true;
        }
        NotificationChannel saluran = context.getSystemService(NotificationManager.class)
                .getNotificationChannel(SALURAN);
        return saluran == null
                || saluran.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    /** Ketukan membuka langkah yang belum selesai: hitung sisa, atau simpan daftar. */
    @SuppressLint("MissingPermission") // sudah diperiksa di perluIzin
    static void tampilkan(Context context, String tanggal, boolean sisaSudahDihitung) {
        if (perluIzin(context)) {
            return;
        }
        buatSaluran(context);
        Intent tujuan = sisaSudahDihitung ? RencanaActivity.buka(context, tanggal)
                : StokActivity.buka(context, tanggal);
        // Dengan layar induknya, tombol kembali menuju Beranda dan bukan keluar aplikasi.
        PendingIntent ketukan = TaskStackBuilder.create(context)
                .addNextIntentWithParentStack(tujuan)
                .getPendingIntent(0,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String isi = context.getString(sisaSudahDihitung ? R.string.notifikasi_simpan_daftar
                : R.string.notifikasi_hitung_sisa);
        NotificationManagerCompat.from(context).notify(NOMOR,
                new NotificationCompat.Builder(context, SALURAN)
                        .setSmallIcon(R.drawable.notif)
                        .setColor(ContextCompat.getColor(context, R.color.hijau))
                        .setContentTitle(context.getString(R.string.notifikasi_judul))
                        .setContentText(isi)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(isi))
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setContentIntent(ketukan)
                        .setAutoCancel(true)
                        .build());
    }

    public static void hapus(Context context) {
        NotificationManagerCompat.from(context).cancel(NOMOR);
    }

    /** Android 8 ke atas mengelompokkan notifikasi ke dalam saluran. */
    private static void buatSaluran(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel(SALURAN,
                            context.getString(R.string.pengingat_belanja),
                            NotificationManager.IMPORTANCE_DEFAULT));
        }
    }
}
