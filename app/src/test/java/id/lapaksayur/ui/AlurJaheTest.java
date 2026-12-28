package id.lapaksayur.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;
import static id.lapaksayur.ui.Uji.baris;
import static id.lapaksayur.ui.Uji.buka;
import static id.lapaksayur.ui.Uji.bukaBerikutnya;
import static id.lapaksayur.ui.Uji.isi;
import static id.lapaksayur.ui.Uji.isiDaftar;
import static id.lapaksayur.ui.Uji.kartuPertama;
import static id.lapaksayur.ui.Uji.ketuk;
import static id.lapaksayur.ui.Uji.tampak;
import static id.lapaksayur.ui.Uji.teks;
import static id.lapaksayur.ui.Uji.tunggu;

import android.app.Dialog;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.util.concurrent.atomic.AtomicBoolean;

import id.lapaksayur.R;
import id.lapaksayur.data.BarisBelanja;
import id.lapaksayur.data.BarisStok;
import id.lapaksayur.data.DetailDaftarBelanja;
import id.lapaksayur.data.LapakRepository;
import id.lapaksayur.logika.Tanggal;

/** Menjalankan layar sungguhan dari menambah jahe sampai stoknya bertambah setelah belanja. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
public class AlurJaheTest {

    @Before
    public void databaseBaru() throws Exception {
        Uji.databaseBaru();
    }

    @Test
    public void jaheDariTambahSampaiStokBertambah() throws Exception {
        // AC-01: tambah sayuran
        SayuranActivity sayuran = buka(SayuranActivity.class, new Intent()).get();
        tunggu(() -> tampak(sayuran, R.id.kosong));
        ketuk(sayuran, R.id.tambah);
        AlertDialog form = (AlertDialog) ShadowDialog.getLatestDialog();
        form.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertTrue("isian kosong tidak boleh menutup dialog", form.isShowing());
        isi(form, R.id.nama, "Jahe");
        isi(form, R.id.satuan, "kg");
        form.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        tunggu(() -> isiDaftar(sayuran).equals("Jahe|kg|"));
        Gambar.simpan(sayuran, "sayuran");

        // AC-02: target 7, sisa 2
        StokActivity stok = buka(StokActivity.class, new Intent()).get();
        tunggu(() -> isiDaftar(stok).equals("Jahe|Belum diisi|Isi"));
        kartuPertama(stok).performClick();
        Intent keHitung = shadowOf(stok).getNextStartedActivity();
        HitungSisaActivity hitung = buka(HitungSisaActivity.class, keHitung).get();
        tunggu(() -> hitung.findViewById(R.id.simpan).isEnabled());
        ketuk(hitung, R.id.simpan);
        assertNotNull("isian kosong ditandai",
                ((TextView) hitung.findViewById(R.id.sisa)).getError());
        teks(hitung, R.id.target, "7");
        for (int i = 0; i < 4; i++) {
            ketuk(hitung, R.id.sisa_tambah); // 0,5 kg per ketukan
        }
        assertEquals("5 kg", teks(hitung, R.id.hasil));
        assertFalse(tampak(hitung, R.id.peringatan));
        Gambar.simpan(hitung, "hitung_sisa");
        ketuk(hitung, R.id.simpan);
        tunggu(hitung::isFinishing);
        tunggu(() -> isiDaftar(stok).equals("Jahe|Sisa 2 kg, target 7 kg|Beli 5 kg"));
        Gambar.simpan(stok, "stok");

        // AC-03: harga 20.000
        ketuk(stok, R.id.rencana);
        ActivityController<RencanaActivity> layarRencana =
                buka(RencanaActivity.class, shadowOf(stok).getNextStartedActivity());
        RencanaActivity rencana = layarRencana.get();
        tunggu(() -> isiDaftar(rencana).equals("Jahe|5 kg, harga belum diisi|Isi harga"));
        kartuPertama(rencana).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        Dialog harga = ShadowDialog.getLatestDialog();
        isi(harga, R.id.harga, "20000");
        assertEquals("5 kg × Rp20.000 = Rp100.000",
                ((TextView) harga.findViewById(R.id.hitungan)).getText().toString());
        harga.findViewById(R.id.simpan).performClick();
        tunggu(() -> teks(rencana, R.id.total).equals("Rp100.000"));
        assertEquals("Jahe|5 kg × Rp20.000|Rp100.000", isiDaftar(rencana));
        Gambar.simpan(rencana, "rencana");

        // FR-06: ubah jumlah secara manual, lalu simpan daftar
        kartuPertama(rencana).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        Dialog barang = ShadowDialog.getLatestDialog();
        barang.findViewById(R.id.tambah).performClick();
        Gambar.simpan(barang, "ubah_barang");
        barang.findViewById(R.id.simpan).performClick();
        tunggu(() -> isiDaftar(rencana).equals(
                "Jahe|5,5 kg × Rp20.000\nHitungan stok: 5 kg|Rp110.000"));
        assertEquals("Simpan daftar belanja", teks(rencana, R.id.simpan));
        ketuk(rencana, R.id.simpan);
        tunggu(() -> teks(rencana, R.id.simpan).equals("Buka daftar belanja"));
        BelanjaActivity belanja = buka(BelanjaActivity.class, bukaBerikutnya(rencana)).get();
        tunggu(() -> baris(belanja).equals("Jahe|5,5 kg, sekitar Rp110.000|Belum dibeli"));

        // AC-04: status Sudah dibeli belum menambah stok
        View status = kartuPertama(belanja).findViewById(R.id.status);
        assertTrue(status.performClick());
        shadowOf(Looper.getMainLooper()).idle();
        Dialog pilih = ShadowDialog.getLatestDialog();
        assertEquals("Simpan status", teks(pilih, R.id.simpan));
        ((RadioGroup) pilih.findViewById(R.id.pilihan)).check(R.id.sudah);
        assertEquals("Lanjut catat harga beli", teks(pilih, R.id.simpan));
        Gambar.simpan(pilih, "status");
        pilih.findViewById(R.id.simpan).performClick();
        tunggu(() -> baris(belanja).equals("Jahe|Catat harga beli|Sudah dibeli"));
        assertEquals("1 dari 1 sudah dibeli", teks(belanja, R.id.kemajuan));
        assertEquals("Jahe|Sisa 2 kg, target 7 kg|Beli 5 kg", isiDaftar(stok));

        // AC-05: jumlah dan harga sebenarnya, total dikoreksi, stok bertambah
        PembelianActivity beli = buka(PembelianActivity.class, bukaBerikutnya(belanja)).get();
        tunggu(() -> beli.findViewById(R.id.simpan).isEnabled());
        assertEquals("5,5", teks(beli, R.id.jumlah));
        assertEquals("harga perkiraan tidak diisikan (BR-03)", "", teks(beli, R.id.harga));
        ketuk(beli, R.id.simpan);
        assertFalse("harga kosong tidak boleh disimpan", beli.isFinishing());
        ketuk(beli, R.id.kurang);
        teks(beli, R.id.harga, "21000");
        assertEquals("105000", teks(beli, R.id.total));
        assertEquals("7 kg", teks(beli, R.id.stok));
        teks(beli, R.id.total, "100000");
        Gambar.simpan(beli, "pembelian");
        ketuk(beli, R.id.simpan);
        tunggu(beli::isFinishing);
        tunggu(() -> baris(belanja).equals("Jahe|5 kg, Rp100.000|Sudah dibeli"));
        assertEquals("Tercatat Rp100.000", teks(belanja, R.id.tercatat));
        tunggu(() -> isiDaftar(stok).equals("Jahe|Sisa 2 kg, beli 5 kg|Stok 7 kg"));

        // Mengoreksi sisa setelah belanja memunculkan peringatan
        HitungSisaActivity koreksi = buka(HitungSisaActivity.class, keHitung).get();
        tunggu(() -> koreksi.findViewById(R.id.simpan).isEnabled());
        assertTrue(tampak(koreksi, R.id.peringatan));
        Gambar.simpan(koreksi, "koreksi_sisa");

        // Pembelian lama dibuka lagi: total hasil koreksi tidak boleh dihitung ulang
        kartuPertama(belanja).performClick();
        tunggu(() -> ShadowDialog.getLatestDialog() instanceof AlertDialog
                && ShadowDialog.getLatestDialog().isShowing()
                && ((AlertDialog) ShadowDialog.getLatestDialog()).getListView() != null);
        AlertDialog riwayat = (AlertDialog) ShadowDialog.getLatestDialog();
        shadowOf(riwayat.getListView()).performItemClick(0);
        ActivityController<PembelianActivity> layarUbah =
                buka(PembelianActivity.class, bukaBerikutnya(belanja));
        PembelianActivity ubah = layarUbah.get();
        tunggu(() -> ubah.findViewById(R.id.simpan).isEnabled());
        assertEquals("100000", teks(ubah, R.id.total));
        assertEquals("tidak terhitung dua kali", "7 kg", teks(ubah, R.id.stok));

        // Layar diputar: koreksi yang belum disimpan tetap ada
        teks(ubah, R.id.total, "99000");
        layarUbah.recreate();
        PembelianActivity diputar = layarUbah.get();
        tunggu(() -> diputar.findViewById(R.id.simpan).isEnabled());
        assertEquals("99000", teks(diputar, R.id.total));

        // Selesai belanja mengunci daftar dan membuka stok tanggal itu
        ketuk(belanja, R.id.selesai);
        tunggu(belanja::isFinishing);
        Intent keStok = bukaBerikutnya(belanja);
        assertEquals(StokActivity.class.getName(), keStok.getComponent().getClassName());
        BelanjaActivity terkunci = buka(BelanjaActivity.class, new Intent()).get();
        tunggu(() -> teks(terkunci, R.id.selesai).equals("Buka lagi daftar ini"));
        assertFalse(tampak(terkunci, R.id.tambah));
        Gambar.simpan(stok, "stok_setelah_belanja");
        periksaEmpatStatus(terkunci.repo);
    }

    /** Keempat status tampil dengan tulisannya, dan yang belum dicatat ada di atas. */
    private static void periksaEmpatStatus(LapakRepository repo) throws Exception {
        String besok = Tanggal.geser(Tanggal.hariIni(), 1);
        AtomicBoolean siap = new AtomicBoolean();
        Latar.jalankan(() -> {
            for (String nama : new String[] {"Bayam", "Cabai merah", "Kangkung", "Tomat"}) {
                repo.tambahSayuran(nama, "kg");
            }
            for (BarisStok x : repo.daftarStok(besok)) {
                repo.simpanBarang(x.sayuranId, besok, 2, 12_000L);
            }
            repo.simpanRencana(besok);
        }, () -> siap.set(true));
        tunggu(siap::get);
        BelanjaActivity layar = buka(BelanjaActivity.class, new Intent()).get();
        tunggu(() -> ((RecyclerView) layar.findViewById(R.id.daftar)).getChildCount() == 5);
        BelanjaAdapter adapter = (BelanjaAdapter)
                ((RecyclerView) layar.findViewById(R.id.daftar)).getAdapter();
        for (BarisBelanja x : adapter.getCurrentList()) {
            Latar.jalankan(() -> {
                switch (x.nama) {
                    case "Bayam":
                        repo.ubahStatus(x.detailId, DetailDaftarBelanja.TIDAK_TERSEDIA);
                        break;
                    case "Cabai merah":
                        repo.ubahStatus(x.detailId, DetailDaftarBelanja.SEDANG_DICARI);
                        break;
                    case "Jahe":
                        repo.simpanPembelian(0, x.detailId, besok, 2, 11_000, 22_000);
                        break;
                    case "Tomat":
                        repo.ubahStatus(x.detailId, DetailDaftarBelanja.SUDAH_DIBELI);
                        break;
                    default:
                        break;
                }
            }, () -> { });
        }
        tunggu(() -> baris(layar).equals("Bayam|2 kg, sekitar Rp24.000|Tidak tersedia\n"
                + "Cabai merah|2 kg, sekitar Rp24.000|Sedang dicari\n"
                + "Kangkung|2 kg, sekitar Rp24.000|Belum dibeli\n"
                + "Tomat|Catat harga beli|Sudah dibeli\n"
                + "Jahe|2 kg, Rp22.000|Sudah dibeli"));
        Gambar.simpan(layar, "daftar_belanja");

        // Tomat belum dicatat harganya, jadi aplikasi bertanya dulu
        ketuk(layar, R.id.selesai);
        assertFalse(layar.isFinishing());
        assertTrue(ShadowDialog.getLatestDialog().isShowing());
    }
}
