package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "sayuran", indices = @Index(value = "nama", unique = true))
public class Sayuran {

    @PrimaryKey(autoGenerate = true)
    public long id;

    /** NOCASE: "Jahe" dan "jahe" dianggap nama yang sama. */
    @NonNull
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    public String nama = "";

    @NonNull
    public String satuan = "";

    /** false berarti dihapus dari daftar, tetapi riwayatnya tetap disimpan. */
    @ColumnInfo(name = "status_aktif", defaultValue = "1")
    public boolean statusAktif = true;
}
