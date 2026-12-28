package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "detail_daftar_belanja",
        indices = {
                @Index(value = {"daftar_id", "sayuran_id"}, unique = true),
                @Index("sayuran_id")
        },
        foreignKeys = {
                @ForeignKey(entity = DaftarBelanja.class, parentColumns = "id",
                        childColumns = "daftar_id", onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Sayuran.class, parentColumns = "id",
                        childColumns = "sayuran_id", onDelete = ForeignKey.RESTRICT)
        })
public class DetailDaftarBelanja {

    public static final String BELUM_DIBELI = "BELUM_DIBELI";
    public static final String SEDANG_DICARI = "SEDANG_DICARI";
    public static final String SUDAH_DIBELI = "SUDAH_DIBELI";
    public static final String TIDAK_TERSEDIA = "TIDAK_TERSEDIA";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "daftar_id")
    public long daftarId;

    @ColumnInfo(name = "sayuran_id")
    public long sayuranId;

    /** 0 berarti barang tidak perlu dibeli. */
    @ColumnInfo(name = "jumlah_rencana")
    public double jumlahRencana;

    /** Rupiah per satuan; null berarti belum diisi. */
    @Nullable
    @ColumnInfo(name = "harga_estimasi")
    public Long hargaEstimasi;

    /** BELUM_DIBELI, SEDANG_DICARI, SUDAH_DIBELI, atau TIDAK_TERSEDIA. */
    @NonNull
    @ColumnInfo(name = "status_beli", defaultValue = BELUM_DIBELI)
    public String statusBeli = BELUM_DIBELI;
}
