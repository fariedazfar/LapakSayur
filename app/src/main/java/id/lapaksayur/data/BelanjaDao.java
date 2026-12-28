package id.lapaksayur.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface BelanjaDao {

    // Rencana: semua sayuran aktif, digabung dengan stok dan daftar belanja tanggal itu.

    String RENCANA = "SELECT s.id AS sayuran_id, s.nama, s.satuan, h.target_stok, h.stok_sisa,"
            + " b.status_daftar,"
            + " d.jumlah_rencana AS jumlah_tersimpan, d.harga_estimasi AS harga_tersimpan,"
            + " COALESCE("
            + "   (SELECT p.harga_aktual FROM pembelian p"
            + "     JOIN detail_daftar_belanja dp ON dp.id = p.detail_id"
            + "     JOIN daftar_belanja bp ON bp.id = dp.daftar_id"
            + "     WHERE dp.sayuran_id = s.id AND bp.tanggal < :tanggal"
            + "     ORDER BY p.tanggal DESC, p.id DESC LIMIT 1),"
            + "   (SELECT dl.harga_estimasi FROM detail_daftar_belanja dl"
            + "     JOIN daftar_belanja bl ON bl.id = dl.daftar_id"
            + "     WHERE dl.sayuran_id = s.id AND dl.harga_estimasi IS NOT NULL"
            + "     AND bl.tanggal < :tanggal"
            + "     ORDER BY bl.tanggal DESC LIMIT 1)) AS harga_terakhir,"
            + " (SELECT COUNT(*) FROM pembelian p WHERE p.detail_id = d.id) AS kali_beli"
            + " FROM sayuran s"
            + " LEFT JOIN stok_harian h ON h.sayuran_id = s.id AND h.tanggal = :tanggal"
            + " LEFT JOIN daftar_belanja b ON b.tanggal = :tanggal"
            + " LEFT JOIN detail_daftar_belanja d ON d.daftar_id = b.id AND d.sayuran_id = s.id"
            + " WHERE s.status_aktif = 1 ORDER BY s.nama";

    @Query(RENCANA)
    LiveData<List<BarisRencana>> amatiRencana(String tanggal);

    @Query(RENCANA)
    List<BarisRencana> rencana(String tanggal);

    // Daftar belanja dan barangnya

    @Query("SELECT * FROM daftar_belanja WHERE tanggal = :tanggal")
    LiveData<DaftarBelanja> amatiDaftar(String tanggal);

    @Query("SELECT * FROM daftar_belanja WHERE tanggal = :tanggal")
    DaftarBelanja cariDaftar(String tanggal);

    @Query("SELECT * FROM daftar_belanja WHERE id = :id")
    DaftarBelanja daftarDenganId(long id);

    @Query("SELECT tanggal FROM daftar_belanja WHERE status_daftar <> 'DRAF'"
            + " ORDER BY tanggal DESC LIMIT 1")
    String tanggalTerbaru();

    @Insert
    long tambahDaftar(DaftarBelanja daftar);

    @Update
    void ubahDaftar(DaftarBelanja daftar);

    String BARANG = "SELECT d.id AS detail_id, d.sayuran_id, s.nama, s.satuan,"
            + " d.jumlah_rencana, d.harga_estimasi, d.status_beli, h.stok_sisa,"
            + " COUNT(p.id) AS kali_beli,"
            + " COALESCE(SUM(p.jumlah_aktual), 0) AS dibeli,"
            + " COALESCE(SUM(p.total_aktual), 0) AS total_dibayar"
            + " FROM detail_daftar_belanja d"
            + " JOIN daftar_belanja b ON b.id = d.daftar_id"
            + " JOIN sayuran s ON s.id = d.sayuran_id"
            + " LEFT JOIN stok_harian h ON h.sayuran_id = s.id AND h.tanggal = b.tanggal"
            + " LEFT JOIN pembelian p ON p.detail_id = d.id";

    /** Barang yang belum dicatat pembeliannya tampil lebih dulu. */
    String BARANG_TANGGAL = BARANG + " WHERE b.tanggal = :tanggal GROUP BY d.id"
            + " HAVING kali_beli > 0 OR (d.jumlah_rencana > 0 AND s.status_aktif = 1)"
            + " ORDER BY kali_beli > 0, s.nama";

    @Query(BARANG_TANGGAL)
    LiveData<List<BarisBelanja>> amatiBarang(String tanggal);

    @Query(BARANG_TANGGAL)
    List<BarisBelanja> barang(String tanggal);

    @Query(BARANG + " WHERE d.id = :detailId GROUP BY d.id")
    BarisBelanja satuBarang(long detailId);

    @Query("SELECT * FROM detail_daftar_belanja WHERE id = :id")
    DetailDaftarBelanja detailDenganId(long id);

    @Query("SELECT * FROM detail_daftar_belanja"
            + " WHERE daftar_id = :daftarId AND sayuran_id = :sayuranId")
    DetailDaftarBelanja cariDetail(long daftarId, long sayuranId);

    @Insert
    void tambahDetail(DetailDaftarBelanja detail);

    @Update
    void ubahDetail(DetailDaftarBelanja detail);

    // Pembelian aktual

    @Query("SELECT * FROM pembelian WHERE detail_id = :detailId ORDER BY tanggal, id")
    List<Pembelian> pembelian(long detailId);

    String RIWAYAT = "SELECT p.id, p.tanggal, s.nama, s.satuan,"
            + " p.jumlah_aktual, p.harga_aktual, p.total_aktual"
            + " FROM pembelian p"
            + " JOIN detail_daftar_belanja d ON d.id = p.detail_id"
            + " JOIN sayuran s ON s.id = d.sayuran_id"
            + " WHERE p.tanggal BETWEEN :mulai AND :akhir ORDER BY p.tanggal DESC, s.nama, p.id";

    @Query(RIWAYAT)
    LiveData<List<RiwayatPembelian>> amatiRiwayat(String mulai, String akhir);

    @Query(RIWAYAT)
    List<RiwayatPembelian> riwayat(String mulai, String akhir);

    @Query("SELECT * FROM pembelian WHERE id = :id")
    Pembelian cariPembelian(long id);

    @Insert
    void tambahPembelian(Pembelian pembelian);

    @Update
    void ubahPembelian(Pembelian pembelian);

    @Delete
    void hapusPembelian(Pembelian pembelian);
}
