package id.lapaksayur.ui;

import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;

/** Menyimpan gambar layar uji ke app/build/tangkapan-layar. */
final class Gambar {

    private Gambar() {
    }

    static void simpan(Activity a, String nama) throws IOException {
        simpan(a.getWindow().getDecorView(), nama);
    }

    static void simpan(Dialog d, String nama) throws IOException {
        simpan(d.getWindow().getDecorView(), nama);
    }

    private static void simpan(View akar, String nama) throws IOException {
        // Tunggu animasi selesai, misalnya label isian yang sedang bergeser.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1));
        Bitmap gambar = Bitmap.createBitmap(akar.getWidth(), akar.getHeight(),
                Bitmap.Config.ARGB_8888);
        akar.draw(new Canvas(gambar));
        File folder = new File("build/tangkapan-layar");
        folder.mkdirs();
        try (FileOutputStream keluar = new FileOutputStream(new File(folder, nama + ".png"))) {
            gambar.compress(Bitmap.CompressFormat.PNG, 100, keluar);
        }
    }
}
