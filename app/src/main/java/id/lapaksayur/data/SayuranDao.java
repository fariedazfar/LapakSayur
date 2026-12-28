package id.lapaksayur.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SayuranDao {

    @Query("SELECT * FROM sayuran WHERE status_aktif = 1 ORDER BY nama")
    LiveData<List<Sayuran>> amatiAktif();

    @Query("SELECT * FROM sayuran WHERE id = :id")
    Sayuran cari(long id);

    /** Kolom nama memakai NOCASE, jadi besar kecil huruf tidak berpengaruh. */
    @Query("SELECT * FROM sayuran WHERE nama = :nama")
    Sayuran cariNama(String nama);

    @Query("SELECT EXISTS(SELECT 1 FROM stok_harian WHERE sayuran_id = :id)"
            + " OR EXISTS(SELECT 1 FROM detail_daftar_belanja WHERE sayuran_id = :id)")
    boolean punyaRiwayat(long id);

    @Insert
    long tambah(Sayuran sayuran);

    @Update
    void ubah(Sayuran sayuran);

    @Delete
    void hapus(Sayuran sayuran);
}
