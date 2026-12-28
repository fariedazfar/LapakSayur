package id.lapaksayur.data;

import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;

import id.lapaksayur.logika.HitungBelanja;

/** Satu baris di layar Stok. Target dan sisa null bila tanggal itu belum diisi. */
public class BarisStok {
    @ColumnInfo(name = "sayuran_id")
    public long sayuranId;
    public String nama;
    public String satuan;
    @Nullable
    @ColumnInfo(name = "target_stok")
    public Double targetStok;
    @Nullable
    @ColumnInfo(name = "stok_sisa")
    public Double stokSisa;
    /** Target dari tanggal sebelumnya, dipakai sebagai isian awal. */
    @Nullable
    @ColumnInfo(name = "target_terakhir")
    public Double targetTerakhir;
    /** Jumlah pembelian yang dicatat dari daftar belanja tanggal ini. */
    public double dibeli;

    /** Sisa ditambah pembelian (BR-05). Null bila sisa belum dihitung. */
    @Nullable
    public Double stokSetelahBelanja() {
        return stokSisa == null ? null : HitungBelanja.tambah(stokSisa, dibeli);
    }
}
