package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import id.lapaksayur.R;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.data.Pengeluaran;
import id.lapaksayur.databinding.DialogBiayaBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.Tanggal;

/** Lembar bawah untuk mencatat atau memperbaiki satu biaya usaha. */
public class BiayaDialog extends BottomSheetDialogFragment {

    private DialogBiayaBinding b;
    private String tanggal;
    /** 0 berarti biaya baru. */
    private long id;

    static BiayaDialog buat(String tanggal, @Nullable Pengeluaran lama) {
        Bundle isi = new Bundle();
        isi.putString("tanggal", tanggal);
        if (lama != null) {
            isi.putLong("id", lama.id);
            isi.putString("kategori", lama.kategori);
            isi.putString("uang", String.valueOf(lama.nominal));
            isi.putString("catatan", lama.catatan);
        }
        BiayaDialog dialog = new BiayaDialog();
        dialog.setArguments(isi);
        return dialog;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup induk,
                             @Nullable Bundle state) {
        Bundle isi = requireArguments();
        id = isi.getLong("id");
        tanggal = isi.getString("tanggal");
        b = DialogBiayaBinding.inflate(inflater, induk, false);
        b.tanggal.setText(Tanggal.tampil(tanggal));
        IsianUang.pasang(b.kotakUang, b.uang);
        if (state == null && id != 0) {
            pilihKategori(isi.getString("kategori"));
            b.uang.setText(isi.getString("uang"));
            b.catatan.setText(isi.getString("catatan"));
        }
        b.hapus.setVisibility(id == 0 ? View.GONE : View.VISIBLE);
        b.hapus.setOnClickListener(v -> tanyaHapus());
        b.simpan.setOnClickListener(v -> simpan());
        return b.getRoot();
    }

    private void pilihKategori(String kategori) {
        for (int i = 0; i < b.kategori.getChildCount(); i++) {
            Chip chip = (Chip) b.kategori.getChildAt(i);
            if (chip.getText().toString().equals(kategori)) {
                b.kategori.check(chip.getId());
            }
        }
    }

    private void simpan() {
        Long nominal = Angka.bacaHarga(String.valueOf(b.uang.getText()));
        if (nominal == null || nominal == 0) {
            b.kotakUang.setError(getString(nominal == null ? R.string.salah_harga
                    : R.string.salah_biaya_nol));
            return;
        }
        Chip dipilih = b.kategori.findViewById(b.kategori.getCheckedChipId());
        String kategori = dipilih.getText().toString();
        String catatan = String.valueOf(b.catatan.getText());
        LapakRepository repo = ((LayarDasar) requireActivity()).repo;
        Latar.jalankan(() -> repo.simpanPengeluaran(id, tanggal, kategori, nominal, catatan),
                () -> { });
        dismiss();
    }

    private void tanyaHapus() {
        LapakRepository repo = ((LayarDasar) requireActivity()).repo;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tanya_hapus_biaya)
                .setPositiveButton(R.string.hapus, (d, w) -> {
                    Latar.jalankan(() -> repo.hapusPengeluaran(id), () -> { });
                    dismiss();
                })
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
