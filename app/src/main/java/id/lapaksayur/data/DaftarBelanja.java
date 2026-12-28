package id.lapaksayur.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/** Kepala daftar belanja. Tanggalnya sama dengan tanggal penghitungan stok. */
@Entity(tableName = "daftar_belanja", indices = @Index(value = "tanggal", unique = true))
public class DaftarBelanja {

    /** Masih diperiksa di layar Rencana. */
    public static final String DRAF = "DRAF";
    /** Sudah disimpan dan sedang dipakai belanja. */
    public static final String BELANJA = "BELANJA";
    /** Sudah ditutup. Isinya terkunci sampai dibuka lagi. */
    public static final String SELESAI = "SELESAI";

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String tanggal = "";

    /** DRAF, BELANJA, atau SELESAI. */
    @NonNull
    @ColumnInfo(name = "status_daftar", defaultValue = DRAF)
    public String statusDaftar = DRAF;

    @Nullable
    public String catatan;
}
