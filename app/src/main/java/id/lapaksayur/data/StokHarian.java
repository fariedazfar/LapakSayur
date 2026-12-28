package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Satu catatan per sayuran per tanggal penghitungan. */
@Entity(tableName = "stok_harian",
        indices = {
                @Index(value = {"sayuran_id", "tanggal"}, unique = true),
                @Index("tanggal")
        },
        foreignKeys = @ForeignKey(entity = Sayuran.class, parentColumns = "id",
                childColumns = "sayuran_id", onDelete = ForeignKey.RESTRICT))
public class StokHarian {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "sayuran_id")
    public long sayuranId;

    /** yyyy-MM-dd */
    @NonNull
    public String tanggal = "";

    @ColumnInfo(name = "target_stok")
    public double targetStok;

    @ColumnInfo(name = "stok_sisa")
    public double stokSisa;
}
