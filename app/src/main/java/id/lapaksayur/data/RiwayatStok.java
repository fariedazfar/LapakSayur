package id.lapaksayur.data;

import androidx.room.ColumnInfo;

import id.lapaksayur.logika.HitungBelanja;

/** Satu catatan stok lama di layar Riwayat. */
public class RiwayatStok {
    public long id;
    public String tanggal;
    public String nama;
    public String satuan;
    @ColumnInfo(name = "target_stok")
    public double targetStok;
    @ColumnInfo(name = "stok_sisa")
    public double stokSisa;
    /** Pembelian dari daftar belanja tanggal ini. */
    public double dibeli;

    public double stokSetelahBelanja() {
        return HitungBelanja.tambah(stokSisa, dibeli);
    }
}
