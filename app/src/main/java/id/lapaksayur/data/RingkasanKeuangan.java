package id.lapaksayur.data;

import androidx.room.ColumnInfo;

/** Jumlah uang masuk dan keluar pada satu periode. */
public class RingkasanKeuangan {
    public long omzet;
    /** Berapa hari yang omzetnya sudah diisi. 0 berarti belum ada. */
    @ColumnInfo(name = "hari_omzet")
    public int hariOmzet;
    /** Pembelian sayur, menurut tanggal dibayar. */
    public long belanja;
    public long biaya;
    @ColumnInfo(name = "jumlah_biaya")
    public int jumlahBiaya;

    /** Uang masuk dikurangi uang keluar. Bukan keuntungan (PRD 7.4). */
    public long selisih() {
        return omzet - belanja - biaya;
    }
}
