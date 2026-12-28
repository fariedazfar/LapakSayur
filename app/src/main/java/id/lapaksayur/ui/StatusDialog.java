package id.lapaksayur.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.databinding.DialogStatusBinding;

/** Lembar bawah untuk memilih salah satu dari empat status barang (FR-07). */
public class StatusDialog extends BottomSheetDialogFragment {

    static StatusDialog buat(BarisBelanja x, String rincian) {
        Bundle isi = new Bundle();
        isi.putLong("id", x.detailId);
        isi.putString("nama", x.nama);
        isi.putString("rincian", rincian);
        isi.putString("status", x.statusBeli);
        isi.putBoolean("sudah_dicatat", x.kaliBeli > 0);
        StatusDialog dialog = new StatusDialog();
        dialog.setArguments(isi);
        return dialog;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup induk,
                             @Nullable Bundle state) {
        Bundle isi = requireArguments();
        boolean sudahDicatat = isi.getBoolean("sudah_dicatat");
        DialogStatusBinding b = DialogStatusBinding.inflate(inflater, induk, false);
        b.nama.setText(isi.getString("nama"));
        b.rincian.setText(isi.getString("rincian"));
        b.tidakAda.setEnabled(!sudahDicatat);
        // Sudah dibeli belum menambah stok, jadi langsung ajak mencatat harganya.
        b.pilihan.setOnCheckedChangeListener((grup, tombol) ->
                b.simpan.setText(tombol == R.id.sudah && !sudahDicatat
                        ? R.string.lanjut_catat : R.string.simpan_status));
        b.pilihan.check(StatusBarang.dariKode(isi.getString("status")).tombol);
        b.simpan.setOnClickListener(v -> {
            StatusBarang status = StatusBarang.dariTombol(b.pilihan.getCheckedRadioButtonId());
            simpan(isi.getLong("id"), status, status == StatusBarang.SUDAH && !sudahDicatat);
        });
        return b.getRoot();
    }

    private void simpan(long detailId, StatusBarang status, boolean lanjutCatat) {
        Context layar = requireActivity();
        LapakRepository repo = ((LayarDasar) layar).repo;
        Latar.jalankan(() -> repo.ubahStatus(detailId, status.kode), () -> {
            if (lanjutCatat) {
                layar.startActivity(PembelianActivity.buka(layar, detailId, 0));
            }
        });
        dismiss();
    }
}
