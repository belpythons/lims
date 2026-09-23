package com.badak.laboratory.config;

import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.repository.CategoryRepository;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.RackRepository;
import com.badak.laboratory.repository.SupplierRepository;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder data contoh modul Laboratory Inventory.
 *
 * <p>Isinya disalin apa adanya dari DataInitializer aplikasi referensi yang
 * berjalan di 10.10.1.190:8094 (lihat legacy-archive/java/.../config/
 * DataInitializer.java): 6 kategori, 5 rak, 4 pemasok, dan 12 barang dengan
 * kode, barcode, stok, batas minimum/maksimum, harga, dan nomor sertifikat
 * yang sama persis. Tujuannya supaya angka di layar dapat dibandingkan
 * langsung dengan aplikasi referensi: total 12 barang, 3 di bawah stok
 * minimum, dan 1 habis.
 *
 * <p>Berbeda dengan DataInitializer referensi, seeder ini TIDAK membuat role
 * maupun pengguna: B-LIMS sudah punya AuthAccountInitializer sendiri, dan
 * menambah pengguna di sini akan menduplikasi akun. Equipment dan Procedure
 * juga tidak ikut karena kedua entity itu tidak ada di B-LIMS.
 *
 * <p>Menerapkan proteksi ganda seperti seeder B-LIMS lainnya: hanya berjalan
 * jika blims.seed-inventory=true DAN basis datanya H2. Idempoten: melewati
 * seluruh proses bila tabel items sudah terisi.
 */
@Component
@Order(value = 75)
public class InventorySeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final RackRepository rackRepository;
    private final SupplierRepository supplierRepository;
    private final ItemRepository itemRepository;

    @Value("${blims.seed-inventory:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public InventorySeeder(CategoryRepository categoryRepository,
                           RackRepository rackRepository,
                           SupplierRepository supplierRepository,
                           ItemRepository itemRepository) {
        this.categoryRepository = categoryRepository;
        this.rackRepository = rackRepository;
        this.supplierRepository = supplierRepository;
        this.itemRepository = itemRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-inventory] DILEWATI: basis datanya bukan H2 ("
                    + this.urlBasisData + ").");
            return;
        }
        if (this.itemRepository.count() > 0L) {
            System.out.println("[blims.seed-inventory] DILEWATI: tabel items sudah terisi.");
            return;
        }

        Category kimia = this.categoryRepository.save(Category.builder()
                .name("Bahan Kimia").description("Reagen dan bahan kimia untuk pengujian laboratorium").build());
        Category glassware = this.categoryRepository.save(Category.builder()
                .name("Glassware").description("Peralatan gelas laboratorium").build());
        Category keselamatan = this.categoryRepository.save(Category.builder()
                .name("Alat Keselamatan").description("Peralatan K3 dan APD laboratorium").build());
        Category referensi = this.categoryRepository.save(Category.builder()
                .name("Bahan Referensi").description("Certified Reference Materials (CRM)").build());
        Category filter = this.categoryRepository.save(Category.builder()
                .name("Kertas Saring & Filter").description("Media filtrasi untuk pengujian").build());
        this.categoryRepository.save(Category.builder()
                .name("Peralatan Sampling").description("Peralatan pengambilan sampel di lapangan").build());

        Rack rakA1 = this.rackRepository.save(Rack.builder()
                .rackCode("R-A1").rackName("Rak Bahan Kimia Asam").room("Ruang Penyimpanan A").shelfCount(5).build());
        Rack rakA2 = this.rackRepository.save(Rack.builder()
                .rackCode("R-A2").rackName("Rak Bahan Kimia Basa").room("Ruang Penyimpanan A").shelfCount(5).build());
        Rack rakB1 = this.rackRepository.save(Rack.builder()
                .rackCode("R-B1").rackName("Rak CRM & Standar").room("Ruang Referensi").shelfCount(4).build());
        Rack rakC1 = this.rackRepository.save(Rack.builder()
                .rackCode("R-C1").rackName("Rak Glassware").room("Ruang Preparasi").shelfCount(6).build());
        Rack rakD1 = this.rackRepository.save(Rack.builder()
                .rackCode("R-D1").rackName("Rak APD & Safety").room("Ruang Keselamatan").shelfCount(3).build());

        Supplier merck = this.supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-MRK").supplierName("PT Merck Indonesia").contactPerson("Sales Merck")
                .phone("021-8888-1001").email("sales@merck.co.id").address("Jakarta").build());
        Supplier sigma = this.supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-SIG").supplierName("PT Sigma-Aldrich Indonesia").contactPerson("Sales Sigma")
                .phone("021-8888-1002").email("sales@sigma.co.id").address("Jakarta").build());
        Supplier pyrex = this.supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-PYR").supplierName("PT Pyrex Indonesia").contactPerson("Sales Pyrex")
                .phone("021-8888-1003").email("sales@pyrex.co.id").address("Surabaya").build());
        Supplier safety = this.supplierRepository.save(Supplier.builder()
                .supplierCode("SUP-SAF").supplierName("PT Safety First Indonesia").contactPerson("Sales Safety")
                .phone("021-8888-1004").email("sales@safety.co.id").address("Bandung").build());

        this.itemRepository.saveAll(Arrays.asList(
            Item.builder().itemCode("CHM-000001").barcode("BNG-CHM-000001")
                .itemName("Asam Sulfat (H2SO4) 98%").description("Asam sulfat pekat untuk analisis")
                .specification("PA Grade, 2.5L").unit("Botol")
                .currentStock(15).minimumStock(3).maximumStock(30).pricePerUnit(450000.0)
                .category(kimia).rack(rakA1).shelfNumber("1").positionNumber("A").supplier(merck)
                .storageCondition("Suhu ruang, wadah tertutup rapat")
                .certificateNumber("COA-MRK-2024-001").isActive(true).build(),

            Item.builder().itemCode("CHM-000002").barcode("BNG-CHM-000002")
                .itemName("Asam Klorida (HCl) 37%").description("Asam klorida untuk analisis")
                .specification("PA Grade, 2.5L").unit("Botol")
                .currentStock(8).minimumStock(2).maximumStock(20).pricePerUnit(380000.0)
                .category(kimia).rack(rakA1).shelfNumber("1").positionNumber("B").supplier(merck)
                .storageCondition("Suhu ruang, lemari asam")
                .certificateNumber("COA-MRK-2024-002").isActive(true).build(),

            Item.builder().itemCode("CHM-000003").barcode("BNG-CHM-000003")
                .itemName("Natrium Hidroksida (NaOH) Pellet").description("NaOH pellet untuk analisis")
                .specification("PA Grade, 1Kg").unit("Botol")
                .currentStock(4).minimumStock(2).maximumStock(15).pricePerUnit(320000.0)
                .category(kimia).rack(rakA2).shelfNumber("1").positionNumber("A").supplier(sigma)
                .storageCondition("Suhu ruang, wadah kering")
                .certificateNumber("COA-SIG-2024-001").isActive(true).build(),

            Item.builder().itemCode("CHM-000004").barcode("BNG-CHM-000004")
                .itemName("Indikator Phenolphthalein").description("Larutan indikator PP 1%")
                .specification("100mL").unit("Botol")
                .currentStock(1).minimumStock(2).maximumStock(10).pricePerUnit(85000.0)
                .category(kimia).rack(rakA2).shelfNumber("2").positionNumber("C").supplier(merck)
                .storageCondition("Suhu ruang, hindari cahaya langsung").build(),

            Item.builder().itemCode("CHM-000005").barcode("BNG-CHM-000005")
                .itemName("Aseton (CH3COCH3)").description("Aseton teknis untuk pembersihan")
                .specification("Technical Grade, 5L").unit("Jerigen")
                .currentStock(6).minimumStock(2).maximumStock(15).pricePerUnit(250000.0)
                .category(kimia).rack(rakA1).shelfNumber("2").positionNumber("D").supplier(merck)
                .storageCondition("Suhu ruang, jauhkan dari api").build(),

            Item.builder().itemCode("CRM-000001").barcode("BNG-CRM-000001")
                .itemName("CRM pH Buffer 7.00").description("Certified Reference Material pH 7.00")
                .specification("500mL").unit("Botol")
                .currentStock(3).minimumStock(1).maximumStock(5).pricePerUnit(650000.0)
                .category(referensi).rack(rakB1).shelfNumber("1").positionNumber("A").supplier(sigma)
                .storageCondition("Suhu 4-8°C").certificateNumber("CRM-ISO-2024-001").isActive(true).build(),

            Item.builder().itemCode("CRM-000002").barcode("BNG-CRM-000002")
                .itemName("CRM pH Buffer 4.01").description("Certified Reference Material pH 4.01")
                .specification("500mL").unit("Botol")
                .currentStock(2).minimumStock(1).maximumStock(5).pricePerUnit(650000.0)
                .category(referensi).rack(rakB1).shelfNumber("1").positionNumber("B").supplier(sigma)
                .storageCondition("Suhu 4-8°C").certificateNumber("CRM-ISO-2024-002").build(),

            Item.builder().itemCode("GLW-000001").barcode("BNG-GLW-000001")
                .itemName("Beaker Glass 250mL").description("Beaker glass Pyrex 250mL")
                .specification("Pyrex, Low Form").unit("Buah")
                .currentStock(25).minimumStock(5).maximumStock(50).pricePerUnit(120000.0)
                .category(glassware).rack(rakC1).shelfNumber("3").positionNumber("A").supplier(pyrex).build(),

            Item.builder().itemCode("GLW-000002").barcode("BNG-GLW-000002")
                .itemName("Erlenmeyer 250mL").description("Erlenmeyer flask Pyrex 250mL")
                .specification("Pyrex, Narrow Mouth").unit("Buah")
                .currentStock(20).minimumStock(5).maximumStock(40).pricePerUnit(135000.0)
                .category(glassware).rack(rakC1).shelfNumber("3").positionNumber("B").supplier(pyrex).build(),

            Item.builder().itemCode("SAF-000001").barcode("BNG-SAF-000001")
                .itemName("Safety Glasses").description("Kacamata keselamatan laboratorium")
                .specification("Anti-fog, UV Protection").unit("Buah")
                .currentStock(30).minimumStock(5).maximumStock(50).pricePerUnit(75000.0)
                .category(keselamatan).rack(rakD1).shelfNumber("1").positionNumber("A").supplier(safety).build(),

            Item.builder().itemCode("SAF-000002").barcode("BNG-SAF-000002")
                .itemName("Sarung Tangan Nitril - Size L").description("Sarung tangan nitril disposable")
                .specification("Box/100pcs, Size L").unit("Box")
                .currentStock(2).minimumStock(3).maximumStock(20).pricePerUnit(180000.0)
                .category(keselamatan).rack(rakD1).shelfNumber("2").positionNumber("A").supplier(safety).build(),

            Item.builder().itemCode("FLT-000001").barcode("BNG-FLT-000001")
                .itemName("Kertas Saring Whatman No.42")
                .description("Kertas saring ashless untuk analisis gravimetri")
                .specification("Diameter 125mm, Box/100pcs").unit("Box")
                .currentStock(0).minimumStock(2).maximumStock(10).pricePerUnit(850000.0)
                .category(filter).rack(rakC1).shelfNumber("5").positionNumber("A").supplier(sigma).build()
        ));

        System.out.println("[blims.seed-inventory] Selesai: 6 kategori, 5 rak, 4 pemasok, 12 barang"
                + " (3 di bawah stok minimum, 1 habis) - sama dengan aplikasi referensi 8094.");
    }
}
