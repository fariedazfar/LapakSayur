package id.lapaksayur.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import id.lapaksayur.databinding.ItemKartuBinding;

final class KartuAdapter extends ListAdapter<Kartu, KartuAdapter.Pemegang> {

    private static final DiffUtil.ItemCallback<Kartu> BEDA = new DiffUtil.ItemCallback<Kartu>() {
        @Override
        public boolean areItemsTheSame(@NonNull Kartu a, @NonNull Kartu b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Kartu a, @NonNull Kartu b) {
            return a.equals(b);
        }
    };

    private final Consumer<Long> saatDiketuk;

    /** saatDiketuk null berarti kartu hanya untuk dibaca. */
    KartuAdapter(@Nullable Consumer<Long> saatDiketuk) {
        super(BEDA);
        this.saatDiketuk = saatDiketuk;
    }

    @NonNull
    @Override
    public Pemegang onCreateViewHolder(@NonNull ViewGroup induk, int jenis) {
        return new Pemegang(ItemKartuBinding.inflate(
                LayoutInflater.from(induk.getContext()), induk, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Pemegang pemegang, int posisi) {
        Kartu kartu = getItem(posisi);
        pemegang.b.judul.setText(kartu.judul);
        pemegang.b.rincian.setText(kartu.rincian);
        pemegang.b.rincian.setVisibility(kartu.rincian.isEmpty() ? View.GONE : View.VISIBLE);
        pemegang.b.label.setText(kartu.label);
        pemegang.b.label.setVisibility(kartu.label.isEmpty() ? View.GONE : View.VISIBLE);
        if (saatDiketuk == null) {
            pemegang.b.getRoot().setClickable(false);
            pemegang.b.getRoot().setFocusable(false);
        } else {
            pemegang.b.getRoot().setOnClickListener(v -> saatDiketuk.accept(kartu.id));
        }
    }

    static final class Pemegang extends RecyclerView.ViewHolder {
        final ItemKartuBinding b;

        Pemegang(ItemKartuBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}
