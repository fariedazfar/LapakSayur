package id.lapaksayur.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * Database lokal. Setiap perubahan tabel harus menaikkan version dan menambah Migration
 * agar data pengguna tidak hilang; skema tiap versi tersimpan di app/schemas.
 */
@Database(version = 3, entities = {Sayuran.class, StokHarian.class, DaftarBelanja.class,
        DetailDaftarBelanja.class, Pembelian.class, KeuanganHarian.class,
        Pengeluaran.class})
public abstract class LapakDatabase extends RoomDatabase {

    /** Dari aplikasi 0.1 ke 0.2: menambah tabel pembelian tanpa menghapus data lama. */
    static final Migration MIGRASI_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `pembelian` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,"
                    + " `detail_id` INTEGER NOT NULL, `tanggal` TEXT NOT NULL,"
                    + " `jumlah_aktual` REAL NOT NULL, `harga_aktual` INTEGER NOT NULL,"
                    + " `total_aktual` INTEGER NOT NULL,"
                    + " FOREIGN KEY(`detail_id`) REFERENCES `detail_daftar_belanja`(`id`)"
                    + " ON UPDATE NO ACTION ON DELETE RESTRICT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pembelian_detail_id`"
                    + " ON `pembelian` (`detail_id`)");
            // Versi 0.1 selalu menampilkan hitungan stok terbaru, sedangkan versi 0.2
            // menampilkan jumlah tersimpan. Samakan dulu agar angkanya tidak berubah.
            db.execSQL("UPDATE detail_daftar_belanja SET jumlah_rencana = COALESCE(("
                    + "SELECT ROUND(MAX(0, h.target_stok - h.stok_sisa), 3)"
                    + " FROM stok_harian h JOIN daftar_belanja b ON b.tanggal = h.tanggal"
                    + " WHERE b.id = daftar_id"
                    + " AND h.sayuran_id = detail_daftar_belanja.sayuran_id), jumlah_rencana)");
        }
    };

    /** Dari aplikasi 0.2 ke 0.3: menambah tabel omzet dan biaya usaha. Data lama tidak disentuh. */
    static final Migration MIGRASI_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `keuangan_harian` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,"
                    + " `tanggal` TEXT NOT NULL, `omzet` INTEGER NOT NULL, `catatan` TEXT)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_keuangan_harian_tanggal`"
                    + " ON `keuangan_harian` (`tanggal`)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `pengeluaran` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,"
                    + " `tanggal` TEXT NOT NULL, `kategori` TEXT NOT NULL,"
                    + " `nominal` INTEGER NOT NULL, `catatan` TEXT)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_pengeluaran_tanggal`"
                    + " ON `pengeluaran` (`tanggal`)");
        }
    };

    private static volatile LapakDatabase instance;

    public abstract SayuranDao sayuranDao();

    public abstract StokDao stokDao();

    public abstract BelanjaDao belanjaDao();

    public abstract KeuanganDao keuanganDao();

    static RoomDatabase.Builder<LapakDatabase> pembuat(Context context, String namaBerkas) {
        return Room.databaseBuilder(context.getApplicationContext(), LapakDatabase.class,
                namaBerkas).addMigrations(MIGRASI_1_2, MIGRASI_2_3);
    }

    public static LapakDatabase ambil(Context context) {
        if (instance == null) {
            synchronized (LapakDatabase.class) {
                if (instance == null) {
                    instance = pembuat(context, "lapaksayur.db").build();
                }
            }
        }
        return instance;
    }
}
