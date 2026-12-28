package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import id.lapaksayur.R;
import id.lapaksayur.data.KeuanganHarian;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.databinding.DialogOmzetBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Tanggal;

/** Lembar bawah untuk mengisi total jualan satu hari (BR-06). */
public class OmzetDialog extends BottomSheetDialogFragment {

    private DialogOmzetBinding b;
    private String tanggal;

    /** lama null berarti omzet tanggal ini belum pernah diisi. */
    static OmzetDialog buat(String tanggal, @Nullable KeuanganHarian lama) {
        Bundle isi = new Bundle();
        isi.putString("tanggal", tanggal);
        isi.putBoolean("ada", lama != null);
        isi.putString("uang", lama == null ? "" : String.valueOf(lama.omzet));
        isi.putString("catatan", lama == null ? "" : lama.catatan);
        OmzetDialog dialog = new OmzetDialog();
        dialog.setArguments(isi);
        return dialog;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup induk,
                             @Nullable Bundle state) {
        Bundle isi = requireArguments();
        tanggal = isi.getString("tanggal");
        b = DialogOmzetBinding.inflate(inflater, induk, false);
        b.tanggal.setText(Tanggal.tampil(tanggal));
        IsianUang.pasang(b.kotakUang, b.uang);
        if (state == null) {
            b.uang.setText(isi.getString("uang"));
            b.catatan.setText(isi.getString("catatan"));
        }
        b.hapus.setVisibility(isi.getBoolean("ada") ? View.VISIBLE : View.GONE);
        b.hapus.setOnClickListener(v -> tanyaHapus());
        b.simpan.setOnClickListener(v -> simpan());
        return b.getRoot();
    }

    private void simpan() {
        Long omzet = Angka.bacaHarga(String.valueOf(b.uang.getText()));
        if (omzet == null) {
            b.kotakUang.setError(getString(R.string.salah_harga));
            return;
        }
        String catatan = String.valueOf(b.catatan.getText());
        LapakRepository repo = ((LayarDasar) requireActivity()).repo;
        Latar.jalankan(() -> repo.simpanOmzet(tanggal, omzet, catatan), () -> { });
        dismiss();
    }

    private void tanyaHapus() {
        LapakRepository repo = ((LayarDasar) requireActivity()).repo;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tanya_hapus_omzet)
                .setPositiveButton(R.string.hapus, (d, w) -> {
                    Latar.jalankan(() -> repo.hapusOmzet(tanggal), () -> { });
                    dismiss();
                })
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
