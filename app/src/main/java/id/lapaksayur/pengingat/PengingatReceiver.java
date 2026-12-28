package id.lapaksayur.pengingat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import id.lapaksayur.data.LapakDatabase;
import id.lapaksayur.data.LapakRepository;

/**
 * Dibangunkan Android pada jam pengingat. Juga dibangunkan setelah HP dinyalakan ulang,
 * jamnya diubah, atau aplikasinya diperbarui, karena alarmnya perlu dipasang lagi.
 */
public class PengingatReceiver extends BroadcastReceiver {

    static final String PERIKSA = "id.lapaksayur.PERIKSA_DAFTAR";
    /** Tanggal alarm dijadwalkan. Alarm bisa terlambat sampai lewat tengah malam. */
    static final String TANGGAL = "tanggal";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Satu alarm hanya berbunyi sekali, jadi langsung pasang untuk malam berikutnya.
        JadwalPengingat.perbarui(context);
        String tanggal = intent.getStringExtra(TANGGAL);
        if (!PERIKSA.equals(intent.getAction()) || tanggal == null
                || !new PengaturanPengingat(context).aktif()) {
            return;
        }
        // Database dibaca di luar thread utama; goAsync meminta Android menunggu sebentar.
        PendingResult tunggu = goAsync();
        new Thread(() -> {
            try {
                periksa(context, tanggal);
            } finally {
                tunggu.finish();
            }
        }).start();
    }

    private static void periksa(Context context, String tanggal) {
        LapakRepository repo = new LapakRepository(LapakDatabase.ambil(context));
        switch (repo.persiapanBesok(tanggal)) {
            case HITUNG_SISA:
                NotifikasiPengingat.tampilkan(context, tanggal, false);
                break;
            case SIMPAN_DAFTAR:
                NotifikasiPengingat.tampilkan(context, tanggal, true);
                break;
            default:
                NotifikasiPengingat.hapus(context); // pengingat kemarin sudah tidak berlaku
                break;
        }
    }
}
