package id.lapaksayur.ui;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.util.Consumer;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Calendar;

import id.lapaksayur.R;
import id.lapaksayur.data.LapakDatabase;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.logika.Tanggal;

/** Hal yang sama di semua layar: repository, toolbar, menu bawah, dan jarak dari tepi. */
abstract class LayarDasar extends AppCompatActivity {

    static final String TANGGAL = "tanggal";

    LapakRepository repo;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        // Toolbar hijau sampai ke belakang jam dan baterai, jadi ikonnya dibuat putih.
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.argb(0x80, 0, 0, 0)));
        super.onCreate(state);
        repo = new LapakRepository(LapakDatabase.ambil(this));
    }

    void pasang(View akar) {
        setContentView(akar);
        Toolbar toolbar = akar.findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        int tinggiToolbar = toolbar.getLayoutParams().height;
        BottomNavigationView menu = akar.findViewById(R.id.menu_bawah);
        if (menu != null) {
            MenuBawah.pasang(this, menu);
        }
        ViewCompat.setOnApplyWindowInsetsListener(akar, (v, insets) -> {
            Insets tepi = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            boolean keyboard = insets.isVisible(WindowInsetsCompat.Type.ime());
            toolbar.setPadding(0, tepi.top, 0, 0);
            toolbar.getLayoutParams().height = tinggiToolbar + tepi.top;
            v.setPadding(tepi.left, 0, tepi.right, menu == null || keyboard ? tepi.bottom : 0);
            if (menu != null) {
                menu.setPadding(0, 0, 0, tepi.bottom);
                // Menu menyingkir supaya hasil pencarian tetap terlihat di atas keyboard.
                menu.setVisibility(keyboard ? View.GONE : View.VISIBLE);
            }
            saatKeyboard(keyboard);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    /** Diganti di layar yang perlu menyembunyikan sesuatu selama keyboard terbuka. */
    void saatKeyboard(boolean terbuka) {
    }

    /** Membuka kalender pada tanggal awal, lalu mengirim tanggal yang dipilih. */
    void pilihDariKalender(String awal, Consumer<String> saatDipilih) {
        Calendar k = Tanggal.kalender(awal);
        new DatePickerDialog(this, (v, tahun, bulan, hari) ->
                saatDipilih.accept(Tanggal.dari(tahun, bulan, hari)),
                k.get(Calendar.YEAR), k.get(Calendar.MONTH), k.get(Calendar.DAY_OF_MONTH)).show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
