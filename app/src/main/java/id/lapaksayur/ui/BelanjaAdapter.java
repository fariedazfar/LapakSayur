package id.lapaksayur.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.databinding.ItemBelanjaBinding;
import id.lapaksayur.logika.Angka;

/** Barang di daftar belanja. Setiap baris punya tombol status sendiri. */
final class BelanjaAdapter extends ListAdapter<BarisBelanja, BelanjaAdapter.Pemegang> {

    private static final DiffUtil.ItemCallback<BarisBelanja> BEDA =
            new DiffUtil.ItemCallback<BarisBelanja>() {
                @Override
                public boolean areItemsTheSame(@NonNull BarisBelanja a, @NonNull BarisBelanja b) {
                    return a.detailId == b.detailId;
                }

                @Override
                public boolean areContentsTheSame(@NonNull BarisBelanja a,
                                                  @NonNull BarisBelanja b) {
                    return a.equals(b);
                }
            };

    private final Consumer<BarisBelanja> saatBarisDiketuk;
    private final Consumer<BarisBelanja> saatStatusDiketuk;

    BelanjaAdapter(Consumer<BarisBelanja> saatBarisDiketuk,
                   Consumer<BarisBelanja> saatStatusDiketuk) {
        super(BEDA);
        this.saatBarisDiketuk = saatBarisDiketuk;
        this.saatStatusDiketuk = saatStatusDiketuk;
    }

    @NonNull
    @Override
    public Pemegang onCreateViewHolder(@NonNull ViewGroup induk, int jenis) {
        return new Pemegang(ItemBelanjaBinding.inflate(
                LayoutInflater.from(induk.getContext()), induk, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Pemegang pemegang, int posisi) {
        BarisBelanja x = getItem(posisi);
        ItemBelanjaBinding b = pemegang.b;
        Context c = b.getRoot().getContext();
        StatusBarang status = StatusBarang.dariKode(x.statusBeli);

        b.nama.setText(x.nama);
        b.rincian.setText(rincian(c, x));
        b.rincian.setTextColor(ContextCompat.getColor(c,
                x.perluDicatat() ? R.color.merah : R.color.teks_kedua));
        b.status.setText(status.teks);
        b.status.setTextColor(ContextCompat.getColor(c, status.warnaTeks));
        b.status.setBackgroundTintList(ContextCompat.getColorStateList(c, status.latar));
        b.status.setContentDescription(c.getString(R.string.ubah_status_untuk,
                x.nama, c.getString(status.teks)));
        b.getRoot().setOnClickListener(v -> saatBarisDiketuk.accept(x));
        b.status.setOnClickListener(v -> saatStatusDiketuk.accept(x));
    }

    static String rincian(Context c, BarisBelanja x) {
        if (x.kaliBeli > 0) {
            return c.getString(R.string.jumlah_uang, jumlah(c, x.dibeli, x.satuan),
                    Angka.rupiah(x.totalDibayar));
        }
        if (x.perluDicatat()) {
            return c.getString(R.string.catat_harga_beli);
        }
        String rencana = jumlah(c, x.jumlahRencana, x.satuan);
        Long biaya = x.estimasiBiaya();
        return biaya == null ? rencana
                : c.getString(R.string.jumlah_sekitar, rencana, Angka.rupiah(biaya));
    }

    private static String jumlah(Context c, double nilai, String satuan) {
        return c.getString(R.string.jumlah_satuan, Angka.jumlah(nilai), satuan);
    }

    static final class Pemegang extends RecyclerView.ViewHolder {
        final ItemBelanjaBinding b;

        Pemegang(ItemBelanjaBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
