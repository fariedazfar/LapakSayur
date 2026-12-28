package id.lapaksayur.pengingat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.Nullable;

import java.util.Calendar;

import id.lapaksayur.logika.Tanggal;
import id.lapaksayur.logika.WaktuPengingat;

/**
 * Menitipkan satu alarm ke Android. Saat jamnya tiba, Android membangunkan
 * {@link PengingatReceiver} walaupun aplikasi sedang ditutup.
 */
public final class JadwalPengingat {

    private JadwalPengingat() {
    }

    /** Memasang alarm berikutnya, atau membatalkannya bila pengingat dimatikan. */
    public static void perbarui(Context context) {
        AlarmManager alarm = context.getSystemService(AlarmManager.class);
        PengaturanPengingat pengaturan = new PengaturanPengingat(context);
        if (!pengaturan.aktif()) {
            PendingIntent lama = titipan(context, null, PendingIntent.FLAG_NO_CREATE);
            if (lama != null) {
                alarm.cancel(lama);
                lama.cancel();
            }
            return;
        }
        Calendar waktu = WaktuPengingat.berikutnya(Calendar.getInstance(),
                pengaturan.jam(), pengaturan.menit());
        // Tidak memakai alarm tepat waktu karena Android baru meminta izin khusus untuk itu.
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu.getTimeInMillis(),
                titipan(context, Tanggal.dari(waktu.get(Calendar.YEAR),
                        waktu.get(Calendar.MONTH), waktu.get(Calendar.DAY_OF_MONTH)),
                        PendingIntent.FLAG_UPDATE_CURRENT));
    }

    /**
     * Android menghapus alarm saat aplikasi dihentikan paksa, jadi periksa lagi saat aplikasi
     * dibuka. Alarm yang masih ada dibiarkan, supaya yang sedikit terlambat tidak terlewat.
     */
    public static void pastikanAda(Context context) {
        if (titipan(context, null, PendingIntent.FLAG_NO_CREATE) == null) {
            perbarui(context);
        }
    }

    @Nullable
    private static PendingIntent titipan(Context context, @Nullable String tanggal, int cara) {
        Intent i = new Intent(context, PengingatReceiver.class)
                .setAction(PengingatReceiver.PERIKSA)
                .putExtra(PengingatReceiver.TANGGAL, tanggal);
        return PendingIntent.getBroadcast(context, 0, i, cara | PendingIntent.FLAG_IMMUTABLE);
    }
}
