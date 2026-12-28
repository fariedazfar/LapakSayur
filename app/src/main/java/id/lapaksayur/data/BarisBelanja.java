package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;

import java.util.Objects;

import id.lapaksayur.logika.HitungBelanja;

/** Satu barang di layar Daftar belanja, beserta jumlah semua pembeliannya. */
public class BarisBelanja {
    @ColumnInfo(name = "detail_id")
    public long detailId;
    @ColumnInfo(name = "sayuran_id")
    public long sayuranId;
    @NonNull
    public String nama = "";
    @NonNull
    public String satuan = "";
    @ColumnInfo(name = "jumlah_rencana")
    public double jumlahRencana;
    @Nullable
    @ColumnInfo(name = "harga_estimasi")
    public Long hargaEstimasi;
    @NonNull
    @ColumnInfo(name = "status_beli")
    public String statusBeli = DetailDaftarBelanja.BELUM_DIBELI;
    /** Null bila sisa pada tanggal daftar ini belum dihitung. */
    @Nullable
    @ColumnInfo(name = "stok_sisa")
    public Double stokSisa;
    /** Berapa kali barang ini dibeli. 0 berarti belum ada pembelian yang dicatat. */
    @ColumnInfo(name = "kali_beli")
    public int kaliBeli;
    public double dibeli;
    @ColumnInfo(name = "total_dibayar")
    public long totalDibayar;

    /** Null bila harga perkiraan belum diisi. */
    @Nullable
    public Long estimasiBiaya() {
        return hargaEstimasi == null ? null
                : HitungBelanja.estimasiBiaya(jumlahRencana, hargaEstimasi);
    }

    public boolean sudahDibeli() {
        return DetailDaftarBelanja.SUDAH_DIBELI.equals(statusBeli);
    }

    /** Sudah dicentang, tetapi jumlah dan harganya belum dicatat (BR-04). */
    public boolean perluDicatat() {
        return sudahDibeli() && kaliBeli == 0;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof BarisBelanja)) {
            return false;
        }
        BarisBelanja x = (BarisBelanja) o;
        return detailId == x.detailId && nama.equals(x.nama) && satuan.equals(x.satuan)
                && jumlahRencana == x.jumlahRencana
                && Objects.equals(hargaEstimasi, x.hargaEstimasi)
                && statusBeli.equals(x.statusBeli) && Objects.equals(stokSisa, x.stokSisa)
                && kaliBeli == x.kaliBeli && dibeli == x.dibeli
                && totalDibayar == x.totalDibayar;
    }

    @Override
    public int hashCode() {
        return Objects.hash(detailId, statusBeli, jumlahRencana, kaliBeli);
    }
}
