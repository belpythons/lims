/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import com.badak.laboratory.blims.BlimsMasterItem;
import com.badak.laboratory.blims.BlimsSample;
import com.badak.laboratory.blims.BlimsSampleTest;
import com.badak.laboratory.blims.BlimsService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(value=50)
public class BlimsDataInitializer
implements CommandLineRunner {
    private final BlimsService svc;

    @Override
    @Transactional
    public void run(String ... args) {
        if (this.svc.countMasters() > 0L) {
            return;
        }
        this.test("ABAMECTIN", "Abamectin", "Main Lab", null, null);
        this.test("ALDRIN", "Alrdin", "Main Lab", null, null);
        this.test("ALLETHRIN", "Allethrin", "Main Lab", null, null);
        this.test("APC", "Aerobic Plate Count", "Main Lab", null, null);
        this.test("APPEARANCE", "Appearance", "Manual", "manual appearance", "MANUAL_ANALYSIS");
        this.test("BALVERIFY", "Balance Verification", "Manual", "Balance #1", "BALANCE");
        this.test("BLOOD-CBC", "Complete Blood Count", "Chemistry", null, null);
        this.test("BOILING_RANGE", "Boiling Range", "Mechanical", null, "SIMDIS_ANALYZER");
        this.test("CALCULATION", "CALCULATION", "Demo", null, null);
        this.test("CANNABINOIDS", "Cannabinoid Profile Analysis", "Main Lab", null, null);
        this.test("CAPTAN", "Captan", "Main Lab", null, null);
        this.test("CARBOFURAN", "Carbofuran", "Main Lab", null, null);
        this.test("CHLORATE", "Chlorate", "Main Lab", null, null);
        this.test("CHLORIDE PROC", "Chloride Proc", "Main Lab", null, null);
        this.test("COLOUR_HAZEN", "Colour (Hazen)", "Chemistry", null, "COLOURIMETER_HAZEN");
        this.test("COND_QUALIFY", "Conditional qualifier", "Demo", null, null);
        this.test("CROSS TEST SOURCE", "Cross Test Source", "Main Lab", null, null);
        this.test("CROSS_TEST_DEST", "Cross Test Destination", "Demo", null, null);
        this.test("CYPROCONAZOLE", "Cyproconazole", "Main Lab", null, null);
        this.test("DIELDRIN", "Dieldrin", "Main Lab", null, null);
        this.test("DILUTION", "Dilution calculation", "Demo", null, null);
        this.test("E_COLI", "e.coliform", "Main Lab", null, null);
        /* BARIS test("GC", ...) DIBUANG (26 Agu 2026, koreksi client:
           "GC itu instrument, bukan parameter").

           GC adalah alatnya; yang diukur GC adalah Methane, Ethane, HHV,
           dan seterusnya -- itulah parameternya, dan semuanya sudah ada
           sebagai G-*. Sebagai parameter, "GC" muncul di daftar pilihan
           Register dan bisa dicentang untuk sebuah sample, menghasilkan
           baris hasil uji bernama GC yang tidak pernah bisa diisi angka
           apa pun -- dan pada tiga sample di 8103 itu memang terjadi,
           dua di antaranya bahkan sempat ditetapkan alat "Balance #2".

           GC yang benar tetap ada sebagai INSTRUMENT di bawah. */
        this.test("HEAVY METALS", "Heavy Metals", "Main Lab", null, null);
        this.test("MALAOXON", "Malaoxon", "Main Lab", null, null);
        this.test("MALATHION", "Malathion", "Main Lab", null, null);
        this.test("MASTITIS", "Mastitis microorganisms and Beta-lactamase", "Main Lab", null, null);
        this.test("PH", "pH Measurement", "Chemistry", "pH Meter 3", "PH_METER");
        this.test("TEMPERATURE", "Temperature", "Main Lab", null, null);
        this.test("WEIGH", "Weigh", "Manual", "Balance #1", "BALANCE");
        this.instr("Analytical GC 001", "GC for Analytical use", "GC");
        this.instr("Balance #1", "Balance #1", "BALANCE");
        this.instr("Balance #2", "Balance #2", "BALANCE");
        this.instr("MG_LABSTAR PH111 02", "MG Orion Lab Star PH111 bench pH/mV meter", "PH_METER");
        this.instr("pH Meter 3", "Calibrated pH Meter", "PH_METER");
        this.substance("FP0005", "Finished Product 0005", "Liquid", "HEAVY METALS");
        /* BARIS substance("GC", ...) juga DIBUANG, alasan yang sama: GC bukan
           jenis sample. Baris ini sudah tidak ada di 8103 (ikut terhapus waktu
           master SUBSTANCE dibangun ulang dari gambar di Gelombang B), tapi
           masih akan lahir lagi di basis data baru mana pun kalau dibiarkan. */
        this.substance("RAW-W01", "Raw Water Plant 1", "Liquid", "PH,APPEARANCE");
        this.substance("MILK01", "Raw Milk", "Liquid", "APC,E_COLI,TEMPERATURE");
        this.submitter("Autoscribe", "Autoscribe");
        this.submitter("John Doe", "John Doe");
        this.submitter("Reading Cattery", "Reading Cattery");
        this.supplier("CDW", "CDW supply", null);
        this.supplier("CHEM_INC", "Chemicals Inc", null);
        this.supplier("Fischer", "Fischer Scientific", null);
        this.supplier("In-House", "In House Supplier", "Raw Materials");
        this.supplier("MG_Merck", "Merck / Sigma Aldrich", "Reagents");
        this.supplier("MG_ThermoFisher", "ThermoFisher Scientific", "Reagents");
        this.material("Abamectin", "Chemicals Inc", 0.0, "g");
        this.material("ICP Minerals Reference Material", "Fischer Scientific", 0.0, "ml");
        this.material("pH 10.0 Standard Buffer", "ThermoFisher Scientific", 0.0, "ml");
        this.material("pH 4.0 Standard Buffer", "ThermoFisher Scientific", 0.0, "ml");
        this.material("Generic reagent", "CDW supply", 0.0, "ml");
        Long extLab = this.location("External Lab", null, "Site");
        this.location("Subcontractor", null, "Site");
        this.location("MG_Headquarters", null, "Site");
        Long autoscribe = this.location("Autoscribe Informatics USA", null, "Site");
        this.location("Aldermaston", null, "Site");
        this.location("Texas", autoscribe, "Building");
        this.location("Main Lab", extLab, "Laboratory");
        this.resource("AgriyaA", "Agriya Analitika", "");
        this.resource("aroy", "Anuradha Roy", "");
        this.resource("bfriedman", "Bob Friedman", "");
        this.resource("bradmin", "Maria Silva", "Autoscribe Informatics USA > Texas");
        this.resource("BSCRE1", "Ben Screen", "");
        this.resource("chrisl", "Chris Lambert", "");
        this.resource("DASHT1", "Dave Ashton", "Aldermaston");
        this.resource("esadmin", "Hugo Garcia", "");
        this.resource("fradmin", "Emma Martin", "");
        this.resource("HBOYL1", "Helen Boyle", "Aldermaston");
        this.resource("hradmin", "hradmin", "");
        this.resource("InfoWiz", "InfoWiz InfoWiz", "");
        this.resource("JABBO1", "Jon Abbott", "");
        this.resource("JackB", "Jack Boother", "Aldermaston");
        this.resource("JasonJ", "Jason Jones", "Autoscribe Informatics USA");
        this.resource("jcastonguay", "James Castonguay", "");
        this.resource("JodieP", "Jodie Poole", "");
        this.resource("jpwoods", "JP Woods", "");
        Long bsr = this.workflow("BSR Sample Registration", "1", "Sample Registration", "True");
        this.wfStep(bsr, 1, "Create BSR Samples", "CreateSamplesBSR", "No", "No", "True", "True", "True");
        this.wfStep(bsr, 2, "Aliquot Samples", "AliquotTemplate", "Yes", "Yes", "True", "True", "False");
        this.workflow("Dry Samples", "2", "Preparation", "False");
        this.workflow("Pico Green", "1", "Example", "True");
        this.workflow("Preparation Example", "2", "Preparation", "False");
        this.workflow("Single Sample Registration", "1", "Sample Registration", "True");
        this.workflow("Test Example", "1", "Example", "False");
        this.item("SUBCONTRACTOR", "SC1", "Demo Subcontractor", null, "SubConType 1", null, null, null, "Active");
        this.plate("PICO_GREEN_2", "Pico Green Fluorescence", 12, 8);
        this.plate("PICO_GREEN_1", "Stock DNA Plate", 12, 8);
        this.price("AUS 5Pc", "AUS 5% general discount", "5.2", "AUD", "$");
        this.price("AUS Base", "AUS Base level", "7.1", "AUD", "$");
        this.price("UK Preferred Clients", "UK Best Rates for selected items (Tests -30, Subs - 20)", "5.1", "GBP", "\u00a3");
        this.price("UK Regular Clients", "UK preferential rates for regular clients (7.5%)", "5.1", "GBP", "\u00a3");
        this.price("UK Standard", "UK Standard rates", "5.1", "GBP", "\u00a3");
        this.counter("Action", "\"Action\"00000000007");
        this.counter("AdHocQuerySaveCode", "\"AHQS\"00000000012");
        this.counter("AdHocQuerySourceCode", "\"AHQ\"00000000021");
        this.counter("AliquotCode", "\"AL\"00000000155");
        this.counter("AllowedConditionID", "00000000044");
        this.counter("AllowedTypesID", "00000000031");
        this.counter("AnalyticalBatch", "\"AB\"00000000068");
        this.counter("AnalyticalBatchQC", "\"ABQC\"00000000012");
        this.counter("BatchCode", "\"B\"00000000241");
        this.counter("InvoiceCode", "\"INV\"00000000087");
        this.counter("QuoteCode", "\"Q\"00000000102");
        this.counter("RunCode", "\"RUN\"00000000033");
        this.counter("SampleCode", "00000000037");
        this.statusDef("1", "No Action", "No Action", "Limit");
        this.statusDef("1", "Source", "Source", "WorkflowPlate");
        this.statusDef("2", "Destination", "Destination", "WorkflowPlate");
        this.statusDef("2", "Notify", "Notify Result", "Limit");
        this.statusDef("3", "Reject", "Reject Result", "Limit");
        this.statusDef("4", "Warning", "Warning Result", "Limit");
        this.statusDef("5", "Failed", "Failed Result", "Limit");
        this.statusDef("5", "User Dialog", "", "WorkflowActions");
        this.statusDef("6", "Apply", "Apply Limit", "Limit");
        this.statusDef("10", "Created", "Created", "PlateItemStatus");
        this.statusDef("10", "Created", "Created", "PlateStatus");
        this.statusDef("10", "Draft", "Draft", "Quote");
        this.statusDef("10", "Draft", "Draft", "Invoice");
        this.statusDef("10", "Not Started", "", "WorkflowRun");
        this.statusDef("10", "Not Started", "", "WorkflowSample");
        this.statusDef("10", "Not Started", "", "WorkflowStep");
        this.statusDef("10", "Unapproved", "", "Doc");
        this.statusDef("15", "Pending Revision", "Pending Revision", "Quote");
        this.assign("Reading Cattery", "APPEARANCE", "Appearance");
        this.assign("Reading Cattery", "E_COLI", "e.coliform");
        this.assign("Reading Cattery", "MALAOXON", "Malaoxon");
        this.assign("Reading Cattery", "MALATHION", "Malathion");
        this.assign("Reading Cattery", "MASTITIS", "Mastitis microorganisms and Beta-lactamase ge");
        this.assign("Reading Cattery", "TEMPERATURE", "Temperature");
        this.assign("Reading Cattery", "WEIGH", "Weigh");
        this.item("SAMPLETYPE", null, "Liquid", null, null, null, null, null, "Active");
        this.item("SAMPLETYPE", null, "Solid", null, null, null, null, null, "Active");
        this.item("SAMPLETYPE", null, "Gas", null, null, null, null, null, "Active");
        this.item("SAMPLETYPE", null, "Powder", null, null, null, null, null, "Active");
        this.item("CONTAINER", null, "Bottle", null, null, null, null, null, "Active");
        this.item("CONTAINER", null, "Vial", null, null, null, null, null, "Active");
        this.item("CONTAINER", null, "Bag", null, null, null, null, null, "Active");
        this.item("CONTAINER", null, "Tube", null, null, null, null, null, "Active");
        this.item("SITE", null, "Lakeville", null, null, null, null, null, "Active");
        this.item("SITE", null, "Aldermaston", null, null, null, null, null, "Active");
        this.item("SITE", null, "MG_Headquarters", null, null, null, null, null, "Active");
        this.item("TESTSUITE", "WATER_FULL", "Full Water Analysis Suite", null, null, null, null, null, "Active");
        this.item("TESTSUITE", "PESTICIDES", "Pesticide Screen", null, null, null, null, null, "Active");
        /* seedSamples() DIHAPUS. Dulu memasukkan 7 sample karangan
           (2107-0003..2107-0007 atas nama "Autoscribe", 2108-0033/0034 atas nama
           "John Doe") yang bercampur dengan sample uji sungguhan dan menyulitkan
           pembacaan daftar. Master data di atas TIDAK diubah -- yang dibuang hanya
           sample contohnya. Untuk menghapus sample contoh yang terlanjur ada di
           basis data, lihat BlimsSampleCleanup + properti blims.hapus-sample. */
    }

    /** Tidak dipakai lagi sejak seedSamples() dihapus; disimpan agar mudah dihidupkan
     *  kembali di lingkungan demo/kosong bila memang dibutuhkan. */
    @SuppressWarnings("unused")
    private void sample(String code, String submitter, String substance, String testCode, String sampleStatus, String testStatus, String result) {
        BlimsSample s = BlimsSample.builder().sampleCode(code).batchCode("B-" + code.substring(0, 4)).substanceCode(substance).sampleType("Liquid").submitterCode(submitter).sampleSize(100.0).sizeUnit("ml").containerType("Bottle").site("Lakeville").dateOfSampling(LocalDate.now().minusDays(3L)).dueDate(LocalDate.now().plusDays(7L)).availableDate(LocalDate.now().minusDays(1L)).targetCompletionDate(LocalDate.now().plusDays(5L)).status(sampleStatus).registeredAt(LocalDateTime.now().minusDays(3L)).registeredBy("admin").source("Manual").location("Main Lab").build();
        if (!"Registered".equals(sampleStatus)) {
            s.setReceivedAt(LocalDateTime.now().minusDays(2L));
        }
        if ("Prepared".equals(sampleStatus) || "Tested".equals(sampleStatus) || "Validated".equals(sampleStatus)) {
            s.setPreparedAt(LocalDateTime.now().minusDays(1L));
        }
        s = this.svc.save(s);
        BlimsSampleTest t = BlimsSampleTest.builder().sample(s).testCode(testCode).description(testCode).orderNo(1).status(testStatus).result(result).build();
        if (result != null) {
            t.setEnteredBy("admin");
            t.setEnteredAt(LocalDateTime.now().minusHours(20L));
        }
        if ("Validated".equals(testStatus)) {
            t.setValidatedBy("manager");
            t.setValidatedAt(LocalDateTime.now().minusHours(4L));
        }
        this.svc.save(t);
    }

    private void test(String code, String desc, String lab, String defInstr, String instType) {
        this.item("TEST", code, desc, null, lab, defInstr, instType, null, "Active");
    }

    private void instr(String code, String desc, String type) {
        this.item("INSTRUMENT", code, desc, null, type, null, null, null, "Out of Service");
    }

    private void substance(String code, String desc, String sampleType, String defaultTests) {
        this.item("SUBSTANCE", code, desc, null, sampleType, defaultTests, null, null, "Active");
    }

    private void submitter(String code, String name) {
        this.item("SUBMITTER", code, name, null, null, null, null, null, "Active");
    }

    private void supplier(String code, String name, String type) {
        this.item("SUPPLIER", code, name, null, type, null, null, null, "Active");
    }

    private void material(String name, String supplierName, Double amount, String units) {
        BlimsMasterItem m = this.base("MATERIAL", null, name, null);
        m.setC1(supplierName);
        m.setNum1(amount);
        m.setC2(units);
        m.setStatus("Re-Order");
        this.svc.save(m);
    }

    private Long location(String name, Long parentId, String type) {
        BlimsMasterItem m = this.base("LOCATION", null, name, null);
        m.setParentId(parentId);
        m.setC1(type);
        return this.svc.save(m).getId();
    }

    private void resource(String code, String name, String location) {
        BlimsMasterItem m = this.base("RESOURCE", code, name, null);
        m.setC1(location);
        m.setC2("Administrators");
        m.setStatus("Approved");
        this.svc.save(m);
    }

    private Long workflow(String name, String version, String category, String autoApprove) {
        BlimsMasterItem m = this.base("WORKFLOW", null, name, null);
        m.setC1(version);
        m.setC2(category);
        m.setC3(autoApprove);
        return this.svc.save(m).getId();
    }

    private void wfStep(Long wfId, int order, String desc, String action, String allowInstr, String allowInv, String autoStart, String autoExec, String autoAppr) {
        BlimsMasterItem m = this.base("WFSTEP", null, desc, null);
        m.setParentId(wfId);
        m.setOrderNo(order);
        m.setC1(action);
        m.setC2(allowInstr);
        m.setC3(allowInv);
        m.setC4(autoStart);
        m.setC5(autoExec);
        m.setC6(autoAppr);
        this.svc.save(m);
    }

    private void plate(String code, String desc, int cols, int rows) {
        BlimsMasterItem m = this.base("PLATE", code, desc, null);
        m.setNum1(Double.valueOf(cols));
        m.setNum2(Double.valueOf(rows));
        m.setC1("False");
        this.svc.save(m);
    }

    private void price(String code, String desc, String ver, String currency, String symbol) {
        BlimsMasterItem m = this.base("PRICELIST", code, desc, null);
        m.setC1(ver);
        m.setC2(currency);
        m.setC3(symbol);
        this.svc.save(m);
    }

    private void counter(String code, String value) {
        BlimsMasterItem m = this.base("COUNTER", code, code, null);
        m.setC1(value);
        this.svc.save(m);
    }

    private void statusDef(String code, String name, String desc, String group) {
        BlimsMasterItem m = this.base("STATUSDEF", code, name, desc);
        m.setC1(group);
        try {
            m.setOrderNo(Integer.parseInt(code));
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        this.svc.save(m);
    }

    private void assign(String submitter, String testCode, String testDesc) {
        BlimsMasterItem m = this.base("TESTASSIGN", submitter, submitter, null);
        m.setC1(testCode);
        m.setC2(testDesc);
        this.svc.save(m);
    }

    private void item(String module, String code, String name, String desc, String c1, String c2, String c3, String c4, String status) {
        BlimsMasterItem m = this.base(module, code, name, desc);
        m.setC1(c1);
        m.setC2(c2);
        m.setC3(c3);
        m.setC4(c4);
        m.setStatus(status);
        this.svc.save(m);
    }

    private BlimsMasterItem base(String module, String code, String name, String desc) {
        return BlimsMasterItem.builder().module(module).code(code).name(name).description(desc).build();
    }

    public BlimsDataInitializer(BlimsService svc) {
        this.svc = svc;
    }
}

