package id.lapaksayur.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import id.lapaksayur.R;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.data.LapakRepository.HasilSimpan;
import id.lapaksayur.data.Sayuran;
import id.lapaksayur.databinding.DialogSayuranBinding;

/** Formulir tambah atau ubah sayuran. id 0 berarti sayuran baru. */
public class SayuranDialog extends DialogFragment {

    private DialogSayuranBinding b;
    private LapakRepository repo;
    private long id;

    static SayuranDialog buat(Sayuran s) {
        Bundle isi = new Bundle();
        isi.putLong("id", s.id);
        isi.putString("nama", s.nama);
        isi.putString("satuan", s.satuan);
        SayuranDialog dialog = new SayuranDialog();
        dialog.setArguments(isi);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle state) {
        Bundle isi = requireArguments();
        id = isi.getLong("id");
        repo = ((LayarDasar) requireActivity()).repo;
        b = DialogSayuranBinding.inflate(getLayoutInflater());
        b.satuan.setSimpleItems(R.array.pilihan_satuan);
        if (state == null) {
            b.nama.setText(isi.getString("nama"));
            b.satuan.setText(isi.getString("satuan"), false);
        }
        b.nama.addTextChangedListener(new SaatBerubah(() -> b.kotakNama.setError(null)));
        b.satuan.addTextChangedListener(new SaatBerubah(() -> b.kotakSatuan.setError(null)));

        MaterialAlertDialogBuilder pembuat = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(id == 0 ? R.string.tambah_sayuran : R.string.ubah_sayuran)
                .setView(b.getRoot())
                .setPositiveButton(R.string.simpan, null)
                .setNegativeButton(R.string.batal, null);
        if (id != 0) {
            pembuat.setNeutralButton(R.string.hapus, (d, w) -> tanyaHapus(isi.getString("nama")));
            Latar.jalankan(() -> repo.satuanTerkunci(id), terkunci -> {
                if (terkunci) {
                    b.kotakSatuan.setEnabled(false);
                    b.kotakSatuan.setHelperText(b.getRoot().getContext()
                            .getString(R.string.satuan_terkunci));
                }
            });
        }
        AlertDialog dialog = pembuat.create();
        // Dipasang di sini agar dialog tidak tertutup saat isian masih salah.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> simpan()));
        return dialog;
    }

    private void simpan() {
        String nama = String.valueOf(b.nama.getText()).trim();
        String satuan = String.valueOf(b.satuan.getText()).trim();
        if (nama.isEmpty()) {
            b.kotakNama.setError(getString(R.string.salah_nama));
        }
        if (satuan.isEmpty()) {
            b.kotakSatuan.setError(getString(R.string.salah_satuan));
        }
        if (nama.isEmpty() || satuan.isEmpty()) {
            return;
        }
        Latar.jalankan(() -> id == 0 ? repo.tambahSayuran(nama, satuan)
                : repo.ubahSayuran(id, nama, satuan), hasil -> selesai(hasil, nama));
    }

    private void selesai(HasilSimpan hasil, String nama) {
        if (!isAdded()) {
            return;
        }
        if (hasil == HasilSimpan.NAMA_SUDAH_ADA) {
            b.kotakNama.setError(getString(R.string.nama_sudah_ada));
        } else if (hasil == HasilSimpan.SATUAN_TERKUNCI) {
            b.kotakSatuan.setError(getString(R.string.satuan_terkunci));
        } else {
            if (hasil == HasilSimpan.DIAKTIFKAN_LAGI) {
                Toast.makeText(requireContext(), getString(R.string.diaktifkan_lagi, nama),
                        Toast.LENGTH_LONG).show();
            }
            dismissAllowingStateLoss();
        }
    }

    private void tanyaHapus(String nama) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.tanya_hapus, nama))
                .setMessage(R.string.penjelasan_hapus)
                .setPositiveButton(R.string.hapus, (d, w) ->
                        Latar.jalankan(() -> repo.hapusSayuran(id), () -> { }))
                .setNegativeButton(R.string.batal, null)
                .show();
    }
}
