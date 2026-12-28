package id.lapaksayur.data;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Data dari versi 0.1 dan 0.2 harus tetap ada setelah aplikasi diperbarui. */
@RunWith(RobolectricTestRunner.class)
public class MigrasiTest {

    private static final String TANGGAL = "2026-12-24";

    @Test
    public void dataVersi1TetapAda() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        File berkas = context.getDatabasePath("lama.db");
        berkas.getParentFile().mkdirs();
        try (SQLiteDatabase lama = SQLiteDatabase.openOrCreateDatabase(berkas, null)) {
            buatVersi(lama, 1);
            lama.execSQL("INSERT INTO sayuran (id, nama, satuan) VALUES (1, 'Jahe', 'kg')");
            lama.execSQL("INSERT INTO sayuran (id, nama, satuan) VALUES (2, 'Cabai', 'kg')");
            lama.execSQL("INSERT INTO stok_harian (sayuran_id, tanggal, target_stok, stok_sisa)"
                    + " VALUES (1, '" + TANGGAL + "', 7, 2), (2, '" + TANGGAL + "', 0.3, 0.1)");
            lama.execSQL("INSERT INTO daftar_belanja (id, tanggal) VALUES (1, '" + TANGGAL + "')");
            // Disimpan saat butuh 4 kg, lalu stoknya diubah. Versi 0.1 menampilkan 5 kg.
            lama.execSQL("INSERT INTO detail_daftar_belanja"
                    + " (daftar_id, sayuran_id, jumlah_rencana, harga_estimasi)"
                    + " VALUES (1, 1, 4, 20000), (1, 2, 0.2, NULL)");
        }

        LapakDatabase baru = LapakDatabase.pembuat(context, "lama.db")
                .allowMainThreadQueries().build();
        LapakRepository repo = new LapakRepository(baru);
        List<BarisRencana> rencana = baru.belanjaDao().rencana(TANGGAL);
        assertEquals("Cabai", rencana.get(0).nama);
        assertEquals(0.2, rencana.get(0).jumlah(), 0);
        assertEquals("Jahe", rencana.get(1).nama);
        assertEquals(5, rencana.get(1).jumlah(), 0);
        assertEquals(Long.valueOf(100_000), rencana.get(1).estimasiBiaya());

        repo.simpanRencana(TANGGAL);
        long detail = baru.belanjaDao().barang(TANGGAL).get(1).detailId;
        repo.simpanPembelian(0, detail, TANGGAL, 5, 21_000, 105_000);
        assertEquals(1, baru.belanjaDao().pembelian(detail).size());
        baru.close();
    }

    @Test
    public void dataVersi2TetapAda() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        File berkas = context.getDatabasePath("lama2.db");
        berkas.getParentFile().mkdirs();
        try (SQLiteDatabase lama = SQLiteDatabase.openOrCreateDatabase(berkas, null)) {
            buatVersi(lama, 2);
            lama.execSQL("INSERT INTO sayuran (id, nama, satuan) VALUES (1, 'Jahe', 'kg')");
            lama.execSQL("INSERT INTO stok_harian (sayuran_id, tanggal, target_stok, stok_sisa)"
                    + " VALUES (1, '" + TANGGAL + "', 7, 2)");
            lama.execSQL("INSERT INTO daftar_belanja (id, tanggal, status_daftar)"
                    + " VALUES (1, '" + TANGGAL + "', 'BELANJA')");
            // Sengaja 6 kg, bukan 5: migrasi ini tidak boleh menghitung ulang rencana.
            lama.execSQL("INSERT INTO detail_daftar_belanja"
                    + " (id, daftar_id, sayuran_id, jumlah_rencana, harga_estimasi, status_beli)"
                    + " VALUES (1, 1, 1, 6, 20000, 'SUDAH_DIBELI')");
            lama.execSQL("INSERT INTO pembelian"
                    + " (detail_id, tanggal, jumlah_aktual, harga_aktual, total_aktual)"
                    + " VALUES (1, '" + TANGGAL + "', 5, 21000, 105000)");
        }

        LapakDatabase baru = LapakDatabase.pembuat(context, "lama2.db")
                .allowMainThreadQueries().build();
        LapakRepository repo = new LapakRepository(baru);
        assertEquals(6, baru.belanjaDao().barang(TANGGAL).get(0).jumlahRencana, 0);
        repo.simpanOmzet(TANGGAL, 500_000, "");
        repo.simpanPengeluaran(0, TANGGAL, "Bensin", 25_000, "");
        assertEquals(370_000, baru.keuanganDao().ringkasan(TANGGAL, TANGGAL).selisih());
        baru.close();
    }

    /** Membuat tabel persis seperti yang dicatat Room untuk versi itu. */
    private static void buatVersi(SQLiteDatabase db, int versi) throws Exception {
        String isi = new String(Files.readAllBytes(
                new File("schemas/id.lapaksayur.data.LapakDatabase/" + versi + ".json").toPath()),
                StandardCharsets.UTF_8);
        JSONObject skema = new JSONObject(isi).getJSONObject("database");
        JSONArray tabel = skema.getJSONArray("entities");
        for (int i = 0; i < tabel.length(); i++) {
            JSONObject t = tabel.getJSONObject(i);
            String nama = t.getString("tableName");
            db.execSQL(t.getString("createSql").replace("${TABLE_NAME}", nama));
            JSONArray indeks = t.getJSONArray("indices");
            for (int j = 0; j < indeks.length(); j++) {
                db.execSQL(indeks.getJSONObject(j).getString("createSql")
                        .replace("${TABLE_NAME}", nama));
            }
        }
        JSONArray awal = skema.getJSONArray("setupQueries");
        for (int i = 0; i < awal.length(); i++) {
            db.execSQL(awal.getString(i));
        }
        db.setVersion(versi);
    }
}
