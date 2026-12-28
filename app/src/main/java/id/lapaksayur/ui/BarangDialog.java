package id.lapaksayur.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisRencana;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.databinding.DialogBarangBinding;
import id.lapaksayur.logika.Angka;
import id.lapaksayur.logika.HitungBelanja;

/** Lembar bawah untuk mengisi jumlah rencana dan perkiraan harga satu barang. */
public class BarangDialog extends BottomSheetDialogFragment {

    private DialogBarangBinding b;
    private String satuan;

    static BarangDialog buat(BarisRencana x, String tanggal) {
        Bundle isi = new Bundle();
        isi.putLong("id", x.sayuranId);
        isi.putString("nama", x.nama);
        isi.putString("satuan", x.satuan);
        isi.putString("tanggal", tanggal);
        isi.putString("jumlah", x.jumlah() == 0 ? "" : Angka.jumlah(x.jumlah()));
        isi.putString("harga", x.harga() == null ? "" : String.valueOf(x.harga()));
        isi.putBoolean("bisa_keluar", x.jumlah() > 0 && x.kaliBeli == 0);
        BarangDialog dialog = new BarangDialog();
        dialog.setArguments(isi);
        return dialog;
    }

    @NonNull
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup induk,
                             @Nullable Bundle state) {
        Bundle isi = requireArguments();
        satuan = isi.getString("satuan");
        b = DialogBarangBinding.inflate(inflater, induk, false);
        b.nama.setText(isi.getString("nama"));
        b.labelJumlah.setText(getString(R.string.jumlah_akan_dibeli, satuan));
        b.kotakHarga.setHint(getString(R.string.harga_per_satuan, satuan));
        if (state == null) {
            b.jumlah.setText(isi.getString("jumlah"));
            b.harga.setText(isi.getString("harga"));
        }
        b.jumlah.addTextChangedListener(new SaatBerubah(() -> {
            b.jumlah.setError(null);
            hitung();
        }));
        b.harga.addTextChangedListener(new SaatBerubah(() -> {
            b.kotakHarga.setError(null);
            hitung();
        }));
        b.kurang.setOnClickListener(v -> IsianJumlah.geser(b.jumlah, satuan, -1));
        b.tambah.setOnClickListener(v -> IsianJumlah.geser(b.jumlah, satuan, 1));
        b.simpan.setOnClickListener(v -> simpan());
        b.keluarkan.setVisibility(isi.getBoolean("bisa_keluar") ? View.VISIBLE : View.GONE);
        b.keluarkan.setOnClickListener(v -> {
            LapakRepository repo = ((LayarDasar) requireActivity()).repo;
            Latar.jalankan(() -> repo.keluarkanBarang(isi.getLong("id"),
                    isi.getString("tanggal")), () -> { });
            dismiss();
        });
        hitung();
        return b.getRoot();
    }

    private void hitung() {
        Double jumlah = Angka.bacaJumlah(b.jumlah.getText().toString());
        Long harga = Angka.bacaHarga(String.valueOf(b.harga.getText()));
        if (jumlah == null || harga == null) {
            b.hitungan.setText("");
            return;
        }
        b.hitungan.setText(getString(R.string.rencana_hitung,
                getString(R.string.jumlah_satuan, Angka.jumlah(jumlah), satuan),
                Angka.rupiah(harga)) + " = "
                + Angka.rupiah(HitungBelanja.estimasiBiaya(jumlah, harga)));
    }

    private void simpan() {
        Double jumlah = Angka.bacaJumlah(b.jumlah.getText().toString());
        if (jumlah == null || jumlah == 0) {
            b.jumlah.setError(getString(R.string.salah_jumlah_nol));
            b.jumlah.requestFocus();
            return;
        }
        String teksHarga = String.valueOf(b.harga.getText()).trim();
        Long harga = Angka.bacaHarga(teksHarga);
        if (harga == null && !teksHarga.isEmpty()) {
            b.kotakHarga.setError(getString(R.string.salah_harga));
            return;
        }
        Bundle isi = requireArguments();
        LapakRepository repo = ((LayarDasar) requireActivity()).repo;
        Latar.jalankan(() -> repo.simpanBarang(isi.getLong("id"), isi.getString("tanggal"),
                jumlah, harga), () -> { });
        dismiss();
    }
}
