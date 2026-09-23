package com.badak.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.badak.laboratory.dto.StockInRequest;
import com.badak.laboratory.dto.StockOutRequest;
import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.StockTransaction;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.CategoryRepository;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.RackRepository;
import com.badak.laboratory.repository.StockTransactionRepository;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.service.StockService;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Penjaga invarian terpenting modul inventory: items.current_stock HARUS selalu
 * sama dengan jumlah bertanda seluruh baris stock_transactions milik barang itu.
 *
 * <p>Invarian ini yang membuat dua tabel tidak menjadi dua sumber kebenaran.
 * docs/RENCANA-INVENTORY-BARCODE-CHATBOT.md bagian 6.3 dulu menolak tabel
 * relasional justru karena risiko itu; keputusan tersebut dicabut dengan syarat
 * uji ini ada dan tetap hijau. Kalau ada yang menambahkan jalur penulisan stok
 * di luar StockService, uji inilah yang jatuh lebih dulu, bukan produksi.
 */
@SpringBootTest
@ActiveProfiles("test")
class InventoryStockConsistencyTest {

    @Autowired private StockService stockService;
    @Autowired private ItemRepository itemRepository;
    @Autowired private StockTransactionRepository transactionRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private RackRepository rackRepository;
    @Autowired private UserRepository userRepository;

    private static final String BARCODE = "UJI-BNG-CHM-000999";

    private User petugas;

    @BeforeEach
    void siapkan() {
        this.petugas = this.userRepository.findByUsername("uji-inventory").orElseGet(() ->
                this.userRepository.save(User.builder()
                        .username("uji-inventory")
                        .password("{noop}tidak-dipakai")
                        .fullName("Petugas Uji Inventory")
                        .enabled(true)
                        .roles(Collections.emptySet())
                        .build()));

        if (!this.itemRepository.findByBarcode(BARCODE).isPresent()) {
            Category kategori = this.categoryRepository.save(
                    Category.builder().name("UJI-Bahan Kimia").build());
            Rack rak = this.rackRepository.save(
                    Rack.builder().rackCode("UJI-R1").rackName("Rak Uji").room("Ruang Uji").shelfCount(1).build());
            this.itemRepository.save(Item.builder()
                    .itemCode("UJI-CHM-000999").barcode(BARCODE)
                    .itemName("Bahan Uji Konsistensi Stok").unit("Botol")
                    .currentStock(0).minimumStock(2).maximumStock(50)
                    .category(kategori).rack(rak).shelfNumber("1").positionNumber("A")
                    .isActive(true).build());
        }
    }

    @Test
    void stokMasterSelaluSamaDenganJumlahMutasinya() {
        // Diukur RELATIF terhadap stok awal, bukan terhadap angka tetap: profil
        // uji memakai H2 in-memory dengan DB_CLOSE_DELAY=-1, sehingga seluruh
        // metode di kelas ini berbagi satu basis data dan urutan jalannya tidak
        // dijamin JUnit. Menetapkan angka mutlak membuat uji ini gagal hanya
        // karena metode lain kebetulan berjalan lebih dulu.
        int stokAwal = stokSekarang();

        stockIn(10);
        stockOut(4);
        stockIn(5);

        Item barang = this.itemRepository.findByBarcode(BARCODE).orElseThrow(
                () -> new IllegalStateException("Barang uji hilang"));

        assertEquals(stokAwal + 11, barang.getCurrentStock().intValue(),
                "Stok master harus bertambah +10 -4 +5 = +11 dari stok awal");
        assertEquals(barang.getCurrentStock().intValue(), jumlahMutasi(barang.getId()),
                "Jumlah bertanda seluruh transaksi harus sama dengan stok master");
    }

    private int stokSekarang() {
        return this.itemRepository.findByBarcode(BARCODE)
                .orElseThrow(() -> new IllegalStateException("Barang uji hilang"))
                .getCurrentStock();
    }

    @Test
    void setiapTransaksiMencatatStokSebelumDanSesudah() {
        Item barang = this.itemRepository.findByBarcode(BARCODE).orElseThrow(
                () -> new IllegalStateException("Barang uji hilang"));
        int sebelum = barang.getCurrentStock();

        StockTransaction trx = stockIn(7);

        assertEquals(sebelum, trx.getStockBefore().intValue(), "stock_before harus stok sebelum mutasi");
        assertEquals(sebelum + 7, trx.getStockAfter().intValue(), "stock_after harus stok sesudah mutasi");
    }

    @Test
    void stokTidakBolehMenjadiNegatif() {
        stockIn(3);
        // Permintaan melebihi stok harus ditolak, bukan menghasilkan stok negatif
        // yang diam-diam merusak keselarasan dengan tabel mutasi.
        assertThrows(RuntimeException.class, () -> stockOut(9999),
                "Stock out melebihi stok tersedia harus ditolak");

        Item barang = this.itemRepository.findByBarcode(BARCODE).orElseThrow(
                () -> new IllegalStateException("Barang uji hilang"));
        assertEquals(jumlahMutasi(barang.getId()), barang.getCurrentStock().intValue(),
                "Penolakan tidak boleh meninggalkan selisih antara stok master dan mutasi");
    }

    private int jumlahMutasi(Long itemId) {
        List<StockTransaction> mutasi = this.transactionRepository.findByItemIdOrderByTransactionDateDesc(itemId);
        int total = 0;
        for (StockTransaction t : mutasi) {
            int qty = t.getQuantity() == null ? 0 : t.getQuantity();
            total += t.getTransactionType() == StockTransaction.TransactionType.IN ? qty : -qty;
        }
        return total;
    }

    private StockTransaction stockIn(int qty) {
        StockInRequest req = new StockInRequest();
        req.setBarcode(BARCODE);
        req.setQuantity(qty);
        return this.stockService.stockIn(req, this.petugas);
    }

    private StockTransaction stockOut(int qty) {
        StockOutRequest req = new StockOutRequest();
        req.setBarcode(BARCODE);
        req.setQuantity(qty);
        return this.stockService.stockOut(req, this.petugas);
    }
}
