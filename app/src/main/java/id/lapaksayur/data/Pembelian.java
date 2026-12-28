package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Uang yang benar-benar dibayar. Satu barang boleh dibeli beberapa kali. */
@Entity(tableName = "pembelian", indices = @Index("detail_id"),
        foreignKeys = @ForeignKey(entity = DetailDaftarBelanja.class, parentColumns = "id",
                childColumns = "detail_id", onDelete = ForeignKey.RESTRICT))
public class Pembelian {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "detail_id")
    public long detailId;

    /** Tanggal membayar, yyyy-MM-dd. Boleh berbeda dari tanggal daftar belanja. */
    @NonNull
    public String tanggal = "";

    @ColumnInfo(name = "jumlah_aktual")
    public double jumlahAktual;

    /** Rupiah per satuan. */
    @ColumnInfo(name = "harga_aktual")
    public long hargaAktual;

    /** Awalnya jumlah x harga, tetapi boleh dikoreksi, misalnya karena ditawar. */
    @ColumnInfo(name = "total_aktual")
    public long totalAktual;
}
