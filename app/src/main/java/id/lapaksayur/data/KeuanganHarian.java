package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Total penjualan satu hari, bukan rincian per pembeli (BR-06). */
@Entity(tableName = "keuangan_harian", indices = @Index(value = "tanggal", unique = true))
public class KeuanganHarian {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** yyyy-MM-dd. Unik, jadi satu tanggal hanya punya satu omzet. */
    @NonNull
    public String tanggal = "";

    public long omzet;

    @Nullable
    public String catatan;
}
