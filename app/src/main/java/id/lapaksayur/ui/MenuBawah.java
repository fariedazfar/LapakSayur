package id.lapaksayur.ui;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import id.lapaksayur.R;

/** Menu bawah yang sama di lima layar utama. */
final class MenuBawah {

    private MenuBawah() {
    }

    static void pasang(Activity layar, BottomNavigationView menu) {
        // Nyalakan tombol milik layar ini, sebelum pendengar ketukan dipasang.
        menu.setSelectedItemId(tombolUntuk(layar));
        menu.setOnItemReselectedListener(item -> { });
        menu.setOnItemSelectedListener(item -> {
            buka(layar, layarUntuk(item.getItemId()));
            return false; // tombol yang menyala tetap milik layar ini
        });
    }

    /**
     * Beranda selalu berada paling bawah di tumpukan layar, jadi tombol kembali
     * dari menu mana pun menuju Beranda.
     */
    static void buka(Activity layar, Class<? extends Activity> tujuan) {
        Intent beranda = new Intent(layar, BerandaActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        if (tujuan == BerandaActivity.class) {
            layar.startActivity(beranda);
        } else {
            Intent berikutnya = new Intent(layar, tujuan)
                    .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            layar.startActivities(new Intent[] {beranda, berikutnya});
        }
    }

    private static int tombolUntuk(Activity layar) {
        if (layar instanceof StokActivity) {
            return R.id.menu_stok;
        } else if (layar instanceof BelanjaActivity) {
            return R.id.menu_belanja;
        } else if (layar instanceof KeuanganActivity) {
            return R.id.menu_keuangan;
        } else if (layar instanceof LaporanActivity) {
            return R.id.menu_laporan;
        }
        return R.id.menu_beranda;
    }

    private static Class<? extends Activity> layarUntuk(int tombol) {
        if (tombol == R.id.menu_stok) {
            return StokActivity.class;
        } else if (tombol == R.id.menu_belanja) {
            return BelanjaActivity.class;
        } else if (tombol == R.id.menu_keuangan) {
            return KeuanganActivity.class;
        } else if (tombol == R.id.menu_laporan) {
            return LaporanActivity.class;
        }
        return BerandaActivity.class;
    }
}
