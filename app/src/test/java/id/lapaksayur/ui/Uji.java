package id.lapaksayur.ui;

import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.robolectric.Robolectric;
import org.robolectric.android.controller.ActivityController;

import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;

import id.lapaksayur.R;
import id.lapaksayur.data.LapakDatabase;

/** Alat bantu untuk uji yang membuka layar sungguhan. */
final class Uji {

    private Uji() {
    }

    /** Berkas database dihapus di antara uji, jadi koneksi yang lama tidak boleh dipakai lagi. */
    static void databaseBaru() throws ReflectiveOperationException {
        Field f = LapakDatabase.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, null);
    }

    /** Menunggu layar berikutnya dibuka, lalu mengembalikan perintah bukanya. */
    static Intent bukaBerikutnya(Activity a) throws InterruptedException {
        tunggu(() -> shadowOf(a).peekNextStartedActivity() != null);
        return shadowOf(a).getNextStartedActivity();
    }

    static <T extends Activity> ActivityController<T> buka(Class<T> layar, Intent i) {
        return Robolectric.buildActivity(layar, i).setup();
    }

    /** Database bekerja di thread lain, jadi tunggu sampai layar berubah. */
    static void tunggu(BooleanSupplier syarat) throws InterruptedException {
        long batas = System.nanoTime() + 10_000_000_000L;
        while (true) {
            shadowOf(Looper.getMainLooper()).idle();
            if (syarat.getAsBoolean()) {
                return;
            }
            assertTrue("layar tidak berubah sesuai harapan", System.nanoTime() < batas);
            Thread.sleep(20);
        }
    }

    static boolean tampak(Activity a, int id) {
        return a.findViewById(id).getVisibility() == View.VISIBLE;
    }

    static void ketuk(Activity a, int id) {
        assertTrue(a.findViewById(id).performClick());
        shadowOf(Looper.getMainLooper()).idle();
    }

    static String teks(Activity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    static void teks(Activity a, int id, String isi) {
        ((TextView) a.findViewById(id)).setText(isi);
    }

    static String teks(Dialog d, int id) {
        return ((TextView) d.findViewById(id)).getText().toString();
    }

    static void isi(Dialog d, int id, String isi) {
        ((TextView) d.findViewById(id)).setText(isi);
    }

    static View kartuPertama(Activity a) {
        return ((RecyclerView) a.findViewById(R.id.daftar)).getChildAt(0);
    }

    /** "judul|rincian|label" dari kartu yang tampil, dipisah baris baru. */
    static String isiDaftar(Activity a) {
        return isiDaftar(a, R.id.judul, R.id.rincian, R.id.label);
    }

    /** "nama|rincian|status" dari daftar belanja. */
    static String baris(Activity a) {
        return isiDaftar(a, R.id.nama, R.id.rincian, R.id.status);
    }

    static String isiDaftar(Activity a, int judul, int rincian, int label) {
        ViewGroup daftar = a.findViewById(R.id.daftar);
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < daftar.getChildCount(); i++) {
            View k = daftar.getChildAt(i);
            s.append(s.length() == 0 ? "" : "\n")
                    .append(((TextView) k.findViewById(judul)).getText()).append('|')
                    .append(((TextView) k.findViewById(rincian)).getText()).append('|')
                    .append(((TextView) k.findViewById(label)).getText());
        }
        return s.toString();
    }
}
