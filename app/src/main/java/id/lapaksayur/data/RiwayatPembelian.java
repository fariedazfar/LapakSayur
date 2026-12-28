package id.lapaksayur.data;

import androidx.room.ColumnInfo;

/** Satu pembelian di layar Riwayat. */
public class RiwayatPembelian {
    public long id;
    /** Tanggal dibayar. */
    public String tanggal;
    public String nama;
    public String satuan;
    @ColumnInfo(name = "jumlah_aktual")
    public double jumlahAktual;
    @ColumnInfo(name = "harga_aktual")
    public long hargaAktual;
    @ColumnInfo(name = "total_aktual")
    public long totalAktual;
}
