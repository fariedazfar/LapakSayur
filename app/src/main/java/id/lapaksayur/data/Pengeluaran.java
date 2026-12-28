package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Biaya usaha seperti bensin. Belanja sayur tidak dicatat di sini (BR-07). */
@Entity(tableName = "pengeluaran", indices = @Index("tanggal"))
public class Pengeluaran {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** yyyy-MM-dd. Satu tanggal boleh punya beberapa biaya. */
    @NonNull
    public String tanggal = "";

    @NonNull
    public String kategori = "";

    /** Rupiah, selalu lebih dari 0. */
    public long nominal;

    @Nullable
    public String catatan;
}
