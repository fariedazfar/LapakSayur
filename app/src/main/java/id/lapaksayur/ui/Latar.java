package id.lapaksayur.ui;

import android.os.Handler;
import android.os.Looper;

import androidx.core.util.Consumer;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/** Menjalankan kerja database berurutan di luar thread utama. */
final class Latar {

    private static final ExecutorService PEKERJA = Executors.newSingleThreadExecutor();
    private static final Handler UTAMA = new Handler(Looper.getMainLooper());

    private Latar() {
    }

    static <T> void jalankan(Supplier<T> kerja, Consumer<T> selesai) {
        PEKERJA.execute(() -> {
            T hasil = kerja.get();
            UTAMA.post(() -> selesai.accept(hasil));
        });
    }

    static void jalankan(Runnable kerja, Runnable selesai) {
        jalankan(() -> {
            kerja.run();
            return null;
        }, abaikan -> selesai.run());
    }
}
