package id.lapaksayur.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

/** Query keuangan. Periode selalu ditulis dari tanggal mulai sampai tanggal akhir. */
@Dao
public interface KeuanganDao {

    // COALESCE mengubah hasil kosong (NULL) menjadi 0.
    String RINGKASAN = "SELECT"
            + " (SELECT COALESCE(SUM(omzet), 0) FROM keuangan_harian"
            + "   WHERE tanggal BETWEEN :mulai AND :akhir) AS omzet,"
            + " (SELECT COUNT(*) FROM keuangan_harian"
            + "   WHERE tanggal BETWEEN :mulai AND :akhir) AS hari_omzet,"
            + " (SELECT COALESCE(SUM(total_aktual), 0) FROM pembelian"
            + "   WHERE tanggal BETWEEN :mulai AND :akhir) AS belanja,"
            + " (SELECT COALESCE(SUM(nominal), 0) FROM pengeluaran"
            + "   WHERE tanggal BETWEEN :mulai AND :akhir) AS biaya,"
            + " (SELECT COUNT(*) FROM pengeluaran"
            + "   WHERE tanggal BETWEEN :mulai AND :akhir) AS jumlah_biaya";

    @Query(RINGKASAN)
    LiveData<RingkasanKeuangan> amatiRingkasan(String mulai, String akhir);

    @Query(RINGKASAN)
    RingkasanKeuangan ringkasan(String mulai, String akhir);

    // Omzet

    String OMZET = "SELECT * FROM keuangan_harian"
            + " WHERE tanggal BETWEEN :mulai AND :akhir ORDER BY tanggal DESC";

    @Query(OMZET)
    LiveData<List<KeuanganHarian>> amatiOmzet(String mulai, String akhir);

    @Query(OMZET)
    List<KeuanganHarian> omzet(String mulai, String akhir);

    @Query("SELECT * FROM keuangan_harian WHERE tanggal = :tanggal")
    KeuanganHarian cariOmzet(String tanggal);

    @Insert
    void tambahOmzet(KeuanganHarian keuangan);

    @Update
    void ubahOmzet(KeuanganHarian keuangan);

    @Query("DELETE FROM keuangan_harian WHERE tanggal = :tanggal")
    void hapusOmzet(String tanggal);

    // Biaya usaha

    String PENGELUARAN = "SELECT * FROM pengeluaran"
            + " WHERE tanggal BETWEEN :mulai AND :akhir ORDER BY tanggal DESC, id";

    @Query(PENGELUARAN)
    LiveData<List<Pengeluaran>> amatiPengeluaran(String mulai, String akhir);

    @Query(PENGELUARAN)
    List<Pengeluaran> pengeluaran(String mulai, String akhir);

    @Insert
    void tambahPengeluaran(Pengeluaran pengeluaran);

    @Update
    void ubahPengeluaran(Pengeluaran pengeluaran);

    @Query("DELETE FROM pengeluaran WHERE id = :id")
    void hapusPengeluaran(long id);
}
