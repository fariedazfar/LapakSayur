package id.lapaksayur.data;

import java.util.List;

import id.lapaksayur.logika.HitungBelanja;

/** Angka stok dan rencana belanja untuk Beranda (FR-01). */
public class RingkasanBeranda {

    /** Banyaknya sayuran, dan berapa yang sisanya sudah dihitung. */
    public int sayuran;
    public int dihitung;
    /** Dari yang sudah dihitung: masih di bawah target, atau sudah cukup. */
    public int kurang;
    public int cukup;
    /** Banyaknya barang di rencana belanja, dan berapa yang belum ada harganya. */
    public int barang;
    public int tanpaHarga;
    public long perkiraan;
    /** True bila tidak ada lagi yang perlu disimpan ke daftar belanja. */
    public boolean daftarTersimpan;

    /** Daftar belanja sudah siap: tersimpan, atau semua stok memang sudah cukup. */
    public boolean daftarBeres() {
        return daftarTersimpan && (barang > 0 || dihitung == sayuran);
    }

    public static RingkasanBeranda dari(List<BarisStok> stok, List<BarisRencana> rencana) {
        RingkasanBeranda r = new RingkasanBeranda();
        r.sayuran = stok.size();
        for (BarisStok x : stok) {
            if (x.targetStok == null || x.stokSisa == null) {
                continue;
            }
            r.dihitung++;
            if (HitungBelanja.kebutuhan(x.targetStok, x.stokSetelahBelanja()) > 0) {
                r.kurang++;
            } else {
                r.cukup++;
            }
        }

        boolean semuaTersimpan = true;
        boolean selesai = false;
        for (BarisRencana x : rencana) {
            semuaTersimpan &= x.sudahTersimpan();
            selesai |= DaftarBelanja.SELESAI.equals(x.statusDaftar);
            if (x.jumlah() == 0) {
                continue;
            }
            r.barang++;
            Long biaya = x.estimasiBiaya();
            if (biaya == null) {
                r.tanpaHarga++;
            } else {
                r.perkiraan += biaya;
            }
        }
        r.daftarTersimpan = semuaTersimpan || selesai;
        return r;
    }
}
