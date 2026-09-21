/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.model.Category;
import com.badak.laboratory.model.Equipment;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Procedure;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.Supplier;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.CategoryRepository;
import com.badak.laboratory.repository.EquipmentRepository;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.ProcedureRepository;
import com.badak.laboratory.repository.RackRepository;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.repository.SupplierRepository;
import com.badak.laboratory.repository.UserRepository;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer
implements CommandLineRunner {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CategoryRepository categoryRepository;
    private final RackRepository rackRepository;
    private final SupplierRepository supplierRepository;
    private final ItemRepository itemRepository;
    private final EquipmentRepository equipmentRepository;
    private final ProcedureRepository procedureRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, RoleRepository roleRepository, CategoryRepository categoryRepository, RackRepository rackRepository, SupplierRepository supplierRepository, ItemRepository itemRepository, EquipmentRepository equipmentRepository, ProcedureRepository procedureRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.categoryRepository = categoryRepository;
        this.rackRepository = rackRepository;
        this.supplierRepository = supplierRepository;
        this.itemRepository = itemRepository;
        this.equipmentRepository = equipmentRepository;
        this.procedureRepository = procedureRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String ... args) {
        if (this.userRepository.count() > 0L) {
            return;
        }
        Role roleAdmin = this.roleRepository.save(Role.builder().name("ADMIN").description("Administrator sistem, akses penuh").build());
        Role roleAnalyst = this.roleRepository.save(Role.builder().name("ANALYST").description("Analis laboratorium, input stok & LHU").build());
        Role roleReviewer = this.roleRepository.save(Role.builder().name("REVIEWER").description("Reviewer LHU, approval hasil uji").build());
        Role roleManager = this.roleRepository.save(Role.builder().name("MANAGER").description("Manajer lab, laporan & monitoring").build());
        Role roleViewer = this.roleRepository.save(Role.builder().name("VIEWER").description("Read-only, akses dashboard & laporan").build());
        User admin = User.builder().username("admin").password(this.passwordEncoder.encode("admin123")).fullName("Administrator Lab").email("admin@badakngl.co.id").employeeId("EMP-001").department("Laboratory Management").phone("0812-0000-0001").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAdmin))).build();
        User analyst1 = User.builder().username("analyst1").password(this.passwordEncoder.encode("analyst123")).fullName("Dr. Andi Pratama").email("andi.pratama@badakngl.co.id").employeeId("EMP-002").department("Chemical Analysis").phone("0812-0000-0002").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst))).build();
        User analyst2 = User.builder().username("analyst2").password(this.passwordEncoder.encode("analyst123")).fullName("Siti Rahayu, M.Si").email("siti.rahayu@badakngl.co.id").employeeId("EMP-003").department("Physical Testing").phone("0812-0000-0003").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst))).build();
        User reviewer = User.builder().username("reviewer").password(this.passwordEncoder.encode("reviewer123")).fullName("Budi Santoso, MT").email("budi.santoso@badakngl.co.id").employeeId("EMP-004").department("Quality Assurance").phone("0812-0000-0004").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst, roleReviewer))).build();
        User manager = User.builder().username("manager").password(this.passwordEncoder.encode("manager123")).fullName("Dr. Ir. Hendra Wijaya").email("hendra.wijaya@badakngl.co.id").employeeId("EMP-005").department("Laboratory Operations").phone("0812-0000-0005").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleManager, roleReviewer))).build();
        this.userRepository.saveAll(Arrays.asList(admin, analyst1, analyst2, reviewer, manager));
        Category cat1 = this.categoryRepository.save(Category.builder().name("Bahan Kimia").description("Reagen dan bahan kimia untuk pengujian laboratorium").build());
        Category cat2 = this.categoryRepository.save(Category.builder().name("Glassware").description("Peralatan gelas laboratorium").build());
        Category cat3 = this.categoryRepository.save(Category.builder().name("Alat Keselamatan").description("Peralatan K3 dan APD laboratorium").build());
        Category cat4 = this.categoryRepository.save(Category.builder().name("Bahan Referensi").description("Certified Reference Materials (CRM)").build());
        Category cat5 = this.categoryRepository.save(Category.builder().name("Kertas Saring & Filter").description("Media filtrasi untuk pengujian").build());
        Category cat6 = this.categoryRepository.save(Category.builder().name("Peralatan Sampling").description("Peralatan pengambilan sampel di lapangan").build());
        Rack rackA1 = this.rackRepository.save(Rack.builder().rackCode("R-A1").rackName("Rak Bahan Kimia Asam").room("Ruang Penyimpanan A").shelfCount(5).build());
        Rack rackA2 = this.rackRepository.save(Rack.builder().rackCode("R-A2").rackName("Rak Bahan Kimia Basa").room("Ruang Penyimpanan A").shelfCount(5).build());
        Rack rackB1 = this.rackRepository.save(Rack.builder().rackCode("R-B1").rackName("Rak CRM & Standar").room("Ruang Referensi").shelfCount(4).build());
        Rack rackC1 = this.rackRepository.save(Rack.builder().rackCode("R-C1").rackName("Rak Glassware").room("Ruang Preparasi").shelfCount(6).build());
        Rack rackD1 = this.rackRepository.save(Rack.builder().rackCode("R-D1").rackName("Rak APD & Safety").room("Ruang Keselamatan").shelfCount(3).build());
        Supplier sup1 = this.supplierRepository.save(Supplier.builder().supplierCode("SUP-MRK").supplierName("PT Merck Indonesia").contactPerson("Sales Merck").phone("021-8888-1001").email("sales@merck.co.id").address("Jakarta").build());
        Supplier sup2 = this.supplierRepository.save(Supplier.builder().supplierCode("SUP-SIG").supplierName("PT Sigma-Aldrich Indonesia").contactPerson("Sales Sigma").phone("021-8888-1002").email("sales@sigma.co.id").address("Jakarta").build());
        Supplier sup3 = this.supplierRepository.save(Supplier.builder().supplierCode("SUP-PYR").supplierName("PT Pyrex Indonesia").contactPerson("Sales Pyrex").phone("021-8888-1003").email("sales@pyrex.co.id").address("Surabaya").build());
        Supplier sup4 = this.supplierRepository.save(Supplier.builder().supplierCode("SUP-SAF").supplierName("PT Safety First Indonesia").contactPerson("Sales Safety").phone("021-8888-1004").email("sales@safety.co.id").address("Bandung").build());
        Item item1 = Item.builder().itemCode("CHM-000001").barcode("BNG-CHM-000001").itemName("Asam Sulfat (H2SO4) 98%").description("Asam sulfat pekat untuk analisis").specification("PA Grade, 2.5L").unit("Botol").currentStock(15).minimumStock(3).maximumStock(30).pricePerUnit(450000.0).category(cat1).rack(rackA1).shelfNumber("1").positionNumber("A").supplier(sup1).storageCondition("Suhu ruang, wadah tertutup rapat").certificateNumber("COA-MRK-2024-001").isActive(true).build();
        Item item2 = Item.builder().itemCode("CHM-000002").barcode("BNG-CHM-000002").itemName("Asam Klorida (HCl) 37%").description("Asam klorida untuk analisis").specification("PA Grade, 2.5L").unit("Botol").currentStock(8).minimumStock(2).maximumStock(20).pricePerUnit(380000.0).category(cat1).rack(rackA1).shelfNumber("1").positionNumber("B").supplier(sup1).storageCondition("Suhu ruang, lemari asam").certificateNumber("COA-MRK-2024-002").isActive(true).build();
        Item item3 = Item.builder().itemCode("CHM-000003").barcode("BNG-CHM-000003").itemName("Natrium Hidroksida (NaOH) Pellet").description("NaOH pellet untuk analisis").specification("PA Grade, 1Kg").unit("Botol").currentStock(4).minimumStock(2).maximumStock(15).pricePerUnit(320000.0).category(cat1).rack(rackA2).shelfNumber("1").positionNumber("A").supplier(sup2).storageCondition("Suhu ruang, wadah kering").certificateNumber("COA-SIG-2024-001").isActive(true).build();
        Item item4 = Item.builder().itemCode("CHM-000004").barcode("BNG-CHM-000004").itemName("Indikator Phenolphthalein").description("Larutan indikator PP 1%").specification("100mL").unit("Botol").currentStock(1).minimumStock(2).maximumStock(10).pricePerUnit(85000.0).category(cat1).rack(rackA2).shelfNumber("2").positionNumber("C").supplier(sup1).storageCondition("Suhu ruang, hindari cahaya langsung").build();
        Item item5 = Item.builder().itemCode("CRM-000001").barcode("BNG-CRM-000001").itemName("CRM pH Buffer 7.00").description("Certified Reference Material pH 7.00").specification("500mL").unit("Botol").currentStock(3).minimumStock(1).maximumStock(5).pricePerUnit(650000.0).category(cat4).rack(rackB1).shelfNumber("1").positionNumber("A").supplier(sup2).storageCondition("Suhu 4-8\u00b0C").certificateNumber("CRM-ISO-2024-001").isActive(true).build();
        Item item6 = Item.builder().itemCode("CRM-000002").barcode("BNG-CRM-000002").itemName("CRM pH Buffer 4.01").description("Certified Reference Material pH 4.01").specification("500mL").unit("Botol").currentStock(2).minimumStock(1).maximumStock(5).pricePerUnit(650000.0).category(cat4).rack(rackB1).shelfNumber("1").positionNumber("B").supplier(sup2).storageCondition("Suhu 4-8\u00b0C").certificateNumber("CRM-ISO-2024-002").build();
        Item item7 = Item.builder().itemCode("GLW-000001").barcode("BNG-GLW-000001").itemName("Beaker Glass 250mL").description("Beaker glass Pyrex 250mL").specification("Pyrex, Low Form").unit("Buah").currentStock(25).minimumStock(5).maximumStock(50).pricePerUnit(120000.0).category(cat2).rack(rackC1).shelfNumber("3").positionNumber("A").supplier(sup3).build();
        Item item8 = Item.builder().itemCode("GLW-000002").barcode("BNG-GLW-000002").itemName("Erlenmeyer 250mL").description("Erlenmeyer flask Pyrex 250mL").specification("Pyrex, Narrow Mouth").unit("Buah").currentStock(20).minimumStock(5).maximumStock(40).pricePerUnit(135000.0).category(cat2).rack(rackC1).shelfNumber("3").positionNumber("B").supplier(sup3).build();
        Item item9 = Item.builder().itemCode("SAF-000001").barcode("BNG-SAF-000001").itemName("Safety Glasses").description("Kacamata keselamatan laboratorium").specification("Anti-fog, UV Protection").unit("Buah").currentStock(30).minimumStock(5).maximumStock(50).pricePerUnit(75000.0).category(cat3).rack(rackD1).shelfNumber("1").positionNumber("A").supplier(sup4).build();
        Item item10 = Item.builder().itemCode("SAF-000002").barcode("BNG-SAF-000002").itemName("Sarung Tangan Nitril - Size L").description("Sarung tangan nitril disposable").specification("Box/100pcs, Size L").unit("Box").currentStock(2).minimumStock(3).maximumStock(20).pricePerUnit(180000.0).category(cat3).rack(rackD1).shelfNumber("2").positionNumber("A").supplier(sup4).build();
        Item item11 = Item.builder().itemCode("CHM-000005").barcode("BNG-CHM-000005").itemName("Aseton (CH3COCH3)").description("Aseton teknis untuk pembersihan").specification("Technical Grade, 5L").unit("Jerigen").currentStock(6).minimumStock(2).maximumStock(15).pricePerUnit(250000.0).category(cat1).rack(rackA1).shelfNumber("2").positionNumber("D").supplier(sup1).storageCondition("Suhu ruang, jauhkan dari api").build();
        Item item12 = Item.builder().itemCode("FLT-000001").barcode("BNG-FLT-000001").itemName("Kertas Saring Whatman No.42").description("Kertas saring ashless untuk analisis gravimetri").specification("Diameter 125mm, Box/100pcs").unit("Box").currentStock(0).minimumStock(2).maximumStock(10).pricePerUnit(850000.0).category(cat5).rack(rackC1).shelfNumber("5").positionNumber("A").supplier(sup2).build();
        this.itemRepository.saveAll(Arrays.asList(item1, item2, item3, item4, item5, item6, item7, item8, item9, item10, item11, item12));
        Equipment eq1 = this.equipmentRepository.save(Equipment.builder().equipmentCode("EQ-GCMS-001").equipmentName("Gas Chromatograph-Mass Spectrometer").brand("Agilent").model("7890B/5977A").serialNumber("US12345678").assetNumber("AST-BLK-001").location("Ruang Instrumen A").status(Equipment.EquipmentStatus.ACTIVE).calibrationDate(LocalDate.of(2025, 1, 15)).nextCalibrationDate(LocalDate.of(2026, 1, 15)).calibrationCertificate("CAL-GCMS-2025-001").build());
        Equipment eq2 = this.equipmentRepository.save(Equipment.builder().equipmentCode("EQ-AAS-001").equipmentName("Atomic Absorption Spectrophotometer").brand("PerkinElmer").model("PinAAcle 900T").serialNumber("AA98765432").assetNumber("AST-BLK-002").location("Ruang Instrumen A").status(Equipment.EquipmentStatus.ACTIVE).calibrationDate(LocalDate.of(2025, 3, 20)).nextCalibrationDate(LocalDate.of(2025, 8, 20)).calibrationCertificate("CAL-AAS-2025-001").build());
        Equipment eq3 = this.equipmentRepository.save(Equipment.builder().equipmentCode("EQ-BAL-001").equipmentName("Analytical Balance").brand("Mettler Toledo").model("XPR205").serialNumber("MT11223344").assetNumber("AST-BLK-003").location("Ruang Timbang").status(Equipment.EquipmentStatus.ACTIVE).calibrationDate(LocalDate.of(2025, 6, 1)).nextCalibrationDate(LocalDate.of(2026, 6, 1)).calibrationCertificate("CAL-BAL-2025-001").build());
        this.procedureRepository.save(Procedure.builder().docNumber("SOP-LAB-001").title("Prosedur Penerimaan dan Pengelolaan Sampel").docType(Procedure.DocType.SOP).revision("2").effectiveDate(LocalDate.of(2024, 1, 1)).reviewDate(LocalDate.of(2025, 1, 1)).description("SOP penerimaan sampel dari plant ke laboratorium sesuai ISO 17025").isActive(true).createdBy(admin).build());
        this.procedureRepository.save(Procedure.builder().docNumber("SOP-LAB-002").title("Prosedur Pengendalian Mutu Hasil Uji").docType(Procedure.DocType.SOP).revision("1").effectiveDate(LocalDate.of(2024, 3, 15)).reviewDate(LocalDate.of(2025, 3, 15)).description("Quality control untuk hasil pengujian laboratorium").isActive(true).createdBy(admin).build());
        this.procedureRepository.save(Procedure.builder().docNumber("WI-LAB-001").title("Instruksi Kerja GC-MS untuk Analisis Gas").docType(Procedure.DocType.WORK_INSTRUCTION).revision("3").effectiveDate(LocalDate.of(2023, 6, 1)).reviewDate(LocalDate.of(2024, 6, 1)).description("Petunjuk operasional GC-MS untuk analisis komposisi gas").isActive(true).createdBy(admin).build());
        this.procedureRepository.save(Procedure.builder().docNumber("QM-ISO-001").title("Quality Manual Laboratorium ISO 17025:2017").docType(Procedure.DocType.QUALITY_MANUAL).revision("1").effectiveDate(LocalDate.of(2024, 1, 1)).reviewDate(LocalDate.of(2025, 1, 1)).description("Dokumen mutu laboratorium sesuai persyaratan akreditasi KAN").isActive(true).createdBy(admin).build());
        System.out.println("=========================================================");
        System.out.println("  LAB INFORMATION MANAGEMENT SYSTEM - PT BADAK NGL - DATA INITIALIZED");
        System.out.println("=========================================================");
        System.out.println("  Roles     : ADMIN, ANALYST, REVIEWER, MANAGER, VIEWER");
        System.out.println("  Admin     : admin / admin123     [ADMIN]");
        System.out.println("  Analyst   : analyst1 / analyst123 [ANALYST]");
        System.out.println("  Reviewer  : reviewer / reviewer123 [ANALYST, REVIEWER]");
        System.out.println("  Manager   : manager / manager123   [MANAGER, REVIEWER]");
        System.out.println("  Items seeded: 12 items | Equipment: 3 | Procedures: 4");
        System.out.println("=========================================================");
    }
}

