package id.lapaksayur.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface StokDao {

    String STOK = "SELECT s.id AS sayuran_id, s.nama, s.satuan, h.target_stok, h.stok_sisa,"
            + " (SELECT l.target_stok FROM stok_harian l"
            + "   WHERE l.sayuran_id = s.id AND l.tanggal < :tanggal"
            + "   ORDER BY l.tanggal DESC LIMIT 1) AS target_terakhir,"
            + " COALESCE((SELECT SUM(p.jumlah_aktual) FROM pembelian p"
            + "   JOIN detail_daftar_belanja d ON d.id = p.detail_id"
            + "   JOIN daftar_belanja b ON b.id = d.daftar_id"
            + "   WHERE d.sayuran_id = s.id AND b.tanggal = :tanggal), 0) AS dibeli"
            + " FROM sayuran s"
            + " LEFT JOIN stok_harian h ON h.sayuran_id = s.id AND h.tanggal = :tanggal"
            + " WHERE s.status_aktif = 1 ORDER BY s.nama";

    @Query(STOK)
    LiveData<List<BarisStok>> amati(String tanggal);

    @Query(STOK)
    List<BarisStok> daftar(String tanggal);

    /** Memuat juga sayuran yang sudah dihapus, supaya laporan lama tetap utuh. */
    String RIWAYAT = "SELECT h.id, h.tanggal, s.nama, s.satuan, h.target_stok, h.stok_sisa,"
            + " COALESCE((SELECT SUM(p.jumlah_aktual) FROM pembelian p"
            + "   JOIN detail_daftar_belanja d ON d.id = p.detail_id"
            + "   JOIN daftar_belanja b ON b.id = d.daftar_id"
            + "   WHERE d.sayuran_id = s.id AND b.tanggal = h.tanggal), 0) AS dibeli"
            + " FROM stok_harian h JOIN sayuran s ON s.id = h.sayuran_id"
            + " WHERE h.tanggal BETWEEN :mulai AND :akhir ORDER BY h.tanggal DESC, s.nama";

    @Query(RIWAYAT)
    LiveData<List<RiwayatStok>> amatiRiwayat(String mulai, String akhir);

    @Query(RIWAYAT)
    List<RiwayatStok> riwayat(String mulai, String akhir);

    @Query("SELECT * FROM stok_harian WHERE sayuran_id = :sayuranId AND tanggal = :tanggal")
    StokHarian cari(long sayuranId, String tanggal);

    @Insert
    void tambah(StokHarian stok);

    @Update
    void ubah(StokHarian stok);
}
