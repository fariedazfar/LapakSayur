package id.lapaksayur.data;

import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;

import id.lapaksayur.logika.HitungBelanja;

/** Satu sayuran di layar Rencana, termasuk yang tidak perlu dibeli. */
public class BarisRencana {
    @ColumnInfo(name = "sayuran_id")
    public long sayuranId;
    public String nama;
    public String satuan;
    /** Target dan sisa null bila stok tanggal ini belum diisi. */
    @Nullable
    @ColumnInfo(name = "target_stok")
    public Double targetStok;
    @Nullable
    @ColumnInfo(name = "stok_sisa")
    public Double stokSisa;
    /** Null bila daftar belanja tanggal ini belum dibuat. */
    @Nullable
    @ColumnInfo(name = "status_daftar")
    public String statusDaftar;
    /** Isi daftar belanja yang sudah tersimpan untuk tanggal ini. */
    @Nullable
    @ColumnInfo(name = "jumlah_tersimpan")
    public Double jumlahTersimpan;
    @Nullable
    @ColumnInfo(name = "harga_tersimpan")
    public Long hargaTersimpan;
    /** Harga pembelian terakhir, atau perkiraan terakhir bila belum pernah dibeli. */
    @Nullable
    @ColumnInfo(name = "harga_terakhir")
    public Long hargaTerakhir;
    @ColumnInfo(name = "kali_beli")
    public int kaliBeli;

    /** Hasil hitungan dari stok: maksimum(0, target - sisa). */
    public double kebutuhan() {
        return targetStok == null || stokSisa == null ? 0
                : HitungBelanja.kebutuhan(targetStok, stokSisa);
    }

    /** Yang akan dibeli: jumlah tersimpan bila ada, selain itu hasil hitungan. */
    public double jumlah() {
        return jumlahTersimpan != null ? jumlahTersimpan : kebutuhan();
    }

    /** Null bila harga belum pernah diisi. */
    @Nullable
    public Long harga() {
        return hargaTersimpan != null ? hargaTersimpan : hargaTerakhir;
    }

    /** Null bila perlu dibeli tetapi harganya belum diisi. */
    @Nullable
    public Long estimasiBiaya() {
        if (jumlah() == 0) {
            return 0L;
        }
        Long harga = harga();
        return harga == null ? null : HitungBelanja.estimasiBiaya(jumlah(), harga);
    }

    public boolean adaDiDaftar() {
        return jumlah() > 0 || kaliBeli > 0;
    }

    /** True bila tidak ada lagi yang perlu disalin ke daftar belanja. */
    public boolean sudahTersimpan() {
        if (jumlah() == 0) {
            return true;
        }
        return statusDaftar != null && !DaftarBelanja.DRAF.equals(statusDaftar)
                && jumlahTersimpan != null && (harga() == null || hargaTersimpan != null);
    }
}
