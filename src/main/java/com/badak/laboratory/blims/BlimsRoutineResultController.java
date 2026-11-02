package com.badak.laboratory.blims;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Overview > Routine Result (permintaan Lab 16 Okt 2026): daftar hasil analisa
 * RUTIN per jenis sampel (Water, Gas, Shipment, Amine, Lube Oil, Condensate),
 * meniru layar "Water Routine List" LIMS lama: saring Shift Date, Shift, Plant,
 * Unit, Sub Unit; satu baris per parameter (Analyzed Item, Min, Max, Value, Unit);
 * Export CSV (baris tercentang, atau semua bila tidak ada yang dicentang).
 *
 * <p>Jenis ditentukan dari Sample Type sample (kata kunci, lihat {@link #JENIS}).
 * Shift dari jam sampling mengikuti 3-shift Shift Report: 1 = 07-15, 2 = 15-23,
 * 3 = 23-07 (jam 00-07 dihitung shift 3 tanggal sebelumnya).
 */
@Controller
public class BlimsRoutineResultController {

    /** {slug, label menu, kata kunci Sample Type dipisah koma}. Urutan = urutan menu. */
    static final String[][] JENIS = {
        {"water", "Water", "water,air"},
        {"gas", "Gas", "gas"},
        {"shipment", "Shipment", "shipment,lng,lpg"},
        {"amine", "Amine", "amine,mdea"},
        {"lube-oil", "Lube Oil", "lube,lube oil,pelumas,oil"},
        {"condensate", "Condensate", "condensate,kondensat"},
    };
    /** Urutan pencocokan: yang lebih khusus dulu (mis. "LNG Shipment" bukan Gas). */
    private static final String[] URUT_COCOK = {"shipment", "lube-oil", "condensate", "amine", "gas", "water"};
    static final int PER_HALAMAN = 50;
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);

    private static final Logger LOG = LoggerFactory.getLogger(BlimsRoutineResultController.class);
    /** Batas garis pada grafik trend supaya tetap terbaca. */
    static final int MAKS_SERI_TREND = 12;

    private final BlimsService svc;
    private final BlimsSpecTitik specTitik;
    /** DataSource utama BLIMS (bukan HR) untuk tabel riwayat blims_lube_hist. */
    private final JdbcTemplate jdbc;

    public BlimsRoutineResultController(BlimsService svc, BlimsSpecTitik specTitik,
                                        @Qualifier("dataSource") DataSource ds) {
        this.svc = svc;
        this.specTitik = specTitik;
        this.jdbc = new JdbcTemplate(ds);
    }

    static String[] jenisDari(String slug) {
        for (String[] j : JENIS) if (j[0].equals(slug)) return j;
        return null;
    }

    /** Slug jenis untuk sebuah Sample Type, atau null bila tidak termasuk enam jenis. */
    static String jenisSample(String sampleType) {
        String t = sampleType == null ? "" : sampleType.toLowerCase(Locale.ROOT).trim();
        if (t.isEmpty()) return null;
        for (String slug : URUT_COCOK) {
            for (String kw : jenisDari(slug)[2].split(",")) {
                if (Pattern.compile("\\b" + Pattern.quote(kw.trim()) + "\\b").matcher(t).find()) return slug;
            }
        }
        return null;
    }

    /** {tanggal shift, nomor shift} dari tanggal + jam sampling; jam kosong = shift 1. */
    static Object[] shiftDari(LocalDate tgl, String jam) {
        LocalTime w = null;
        try {
            if (jam != null && jam.trim().length() >= 4) w = LocalTime.parse(jam.trim().length() == 4 ? "0" + jam.trim() : jam.trim().substring(0, 5));
        } catch (RuntimeException e) {
            w = null;
        }
        if (w == null) return new Object[]{tgl, 1};
        if (!w.isBefore(LocalTime.of(7, 0)) && w.isBefore(LocalTime.of(15, 0))) return new Object[]{tgl, 1};
        if (!w.isBefore(LocalTime.of(15, 0)) && w.isBefore(LocalTime.of(23, 0))) return new Object[]{tgl, 2};
        return new Object[]{w.isBefore(LocalTime.of(7, 0)) && tgl != null ? tgl.minusDays(1) : tgl, 3};
    }

    @GetMapping({"/laboratory/routine-result"})
    public String awal() {
        return "redirect:/laboratory/routine-result/" + JENIS[0][0];
    }

    @GetMapping({"/laboratory/routine-result/{jenis}"})
    public String daftar(@PathVariable String jenis,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         @RequestParam(required = false) String shift,
                         @RequestParam(required = false) String plant,
                         @RequestParam(required = false) String unit,
                         @RequestParam(required = false) String subUnit,
                         @RequestParam(defaultValue = "1") int page,
                         Model model) {
        String[] j = jenisDari(jenis);
        if (j == null) return "redirect:/laboratory/routine-result";
        LocalDate dari = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate sampai = to != null ? to : LocalDate.now();
        Map<String, Set<String>> opsi = new HashMap<>();
        List<Map<String, Object>> semua = baris(jenis, dari, sampai, shift, plant, unit, subUnit, opsi);

        int jmlHal = Math.max(1, (semua.size() + PER_HALAMAN - 1) / PER_HALAMAN);
        int hal = Math.min(Math.max(1, page), jmlHal);
        List<Map<String, Object>> rows = semua.subList((hal - 1) * PER_HALAMAN, Math.min(semua.size(), hal * PER_HALAMAN));

        model.addAttribute("active", "rr-" + jenis);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("jenis", jenis);
        model.addAttribute("jenisLabel", j[1]);
        model.addAttribute("rows", rows);
        model.addAttribute("total", semua.size());
        model.addAttribute("offset", (hal - 1) * PER_HALAMAN);
        model.addAttribute("page", hal);
        model.addAttribute("pages", jmlHal);
        model.addAttribute("fFrom", dari);
        model.addAttribute("fTo", sampai);
        model.addAttribute("fShift", shift == null ? "" : shift);
        model.addAttribute("fPlant", plant == null ? "" : plant);
        model.addAttribute("fUnit", unit == null ? "" : unit);
        model.addAttribute("fSubUnit", subUnit == null ? "" : subUnit);
        model.addAttribute("opsiPlant", opsi.getOrDefault("plant", new TreeSet<>()));
        model.addAttribute("opsiUnit", opsi.getOrDefault("unit", new TreeSet<>()));
        model.addAttribute("opsiSubUnit", opsi.getOrDefault("subUnit", new TreeSet<>()));
        /* {item, jumlah data}: terbanyak dulu, supaya pilihan bawaan trend = parameter yang datanya cukup */
        Map<String, Integer> hitung = new HashMap<>();
        for (Map<String, Object> r : semua) hitung.merge((String) r.get("item"), 1, Integer::sum);
        List<String[]> opsiItem = new ArrayList<>();
        for (Map.Entry<String, Integer> en : hitung.entrySet()) opsiItem.add(new String[]{en.getKey(), String.valueOf(en.getValue())});
        opsiItem.sort((a, b) -> Integer.parseInt(b[1]) != Integer.parseInt(a[1])
                ? Integer.parseInt(b[1]) - Integer.parseInt(a[1]) : a[0].compareToIgnoreCase(b[0]));
        model.addAttribute("opsiItem", opsiItem);
        return "blims/routine-result";
    }

    @GetMapping({"/laboratory/routine-result/{jenis}/export"})
    public ResponseEntity<byte[]> ekspor(@PathVariable String jenis,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                         @RequestParam(required = false) String shift,
                                         @RequestParam(required = false) String plant,
                                         @RequestParam(required = false) String unit,
                                         @RequestParam(required = false) String subUnit,
                                         @RequestParam(required = false) List<Long> ids) {
        String[] j = jenisDari(jenis);
        if (j == null) return ResponseEntity.notFound().build();
        LocalDate dari = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate sampai = to != null ? to : LocalDate.now();
        List<Map<String, Object>> semua = baris(jenis, dari, sampai, shift, plant, unit, subUnit, new HashMap<>());
        Set<Long> pilih = ids == null ? new HashSet<>() : new HashSet<>(ids);
        StringBuilder sb = new StringBuilder("﻿No,Shift Date,Shift,Sample Code,Plant,Unit,Sub Unit,Analyzed Item,Min,Max,Value,Unit,Status\n");
        int no = 0;
        for (Map<String, Object> r : semua) {
            if (!pilih.isEmpty() && !pilih.contains((Long) r.get("id"))) continue;
            no++;
            sb.append(no);
            for (String k : new String[]{"tgl", "shift", "kode", "plant", "unit", "subUnit", "item", "min", "max", "nilai", "satuan", "status"}) {
                Object v = r.get(k);
                if ("shift".equals(k) && Integer.valueOf(0).equals(v)) v = "-";
                sb.append(',').append(csv(String.valueOf(v == null ? "" : v)));
            }
            sb.append('\n');
        }
        String nama = j[1].replace(' ', '_') + "_Routine_" + dari + "_" + sampai + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nama + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Baris hasil (satu per parameter bernilai) untuk jenis + saringan; opsi = isi dropdown Plant/Unit/Sub Unit. */
    List<Map<String, Object>> baris(String jenis, LocalDate dari, LocalDate sampai, String shift,
                                    String plant, String unit, String subUnit, Map<String, Set<String>> opsi) {
        /* tanggal sampling diambil sehari lebih: shift 3 jam 00-07 milik tanggal sebelumnya */
        List<BlimsSample> samples = new ArrayList<>();
        for (BlimsSample s : this.svc.findSamples(null, null, null, null, null, dari, sampai.plusDays(1), null)) {
            if (s.isRutin() && jenis.equals(jenisSample(s.getSampleType()))) samples.add(s);
        }
        List<Long> idSample = new ArrayList<>();
        for (BlimsSample s : samples) idSample.add(s.getId());
        Map<Long, List<BlimsSampleTest>> tests = idSample.isEmpty() ? new HashMap<>() : this.svc.testsOfSamples(idSample);
        Map<String, BlimsMasterItem> testMaster = new HashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) if (m.getCode() != null) testMaster.put(m.getCode(), m);

        Set<String> oPlant = new TreeSet<>(String.CASE_INSENSITIVE_ORDER), oUnit = new TreeSet<>(String.CASE_INSENSITIVE_ORDER),
                oSub = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsSample s : samples) {
            Object[] sh = shiftDari(s.getDateOfSampling(), s.getTimeSampled());
            LocalDate tglShift = (LocalDate) sh[0];
            int noShift = (Integer) sh[1];
            if (tglShift == null || tglShift.isBefore(dari) || tglShift.isAfter(sampai)) continue;
            if (nz(s.getPlant()).length() > 0) oPlant.add(nz(s.getPlant()));
            if (!nz(plant).isEmpty() && !nz(plant).equalsIgnoreCase(nz(s.getPlant()))) continue;
            if (nz(s.getUnitName()).length() > 0) oUnit.add(nz(s.getUnitName()));
            if (!nz(unit).isEmpty() && !nz(unit).equalsIgnoreCase(nz(s.getUnitName()))) continue;
            if (nz(s.getSubUnit()).length() > 0) oSub.add(nz(s.getSubUnit()));
            if (!nz(subUnit).isEmpty() && !nz(subUnit).equalsIgnoreCase(nz(s.getSubUnit()))) continue;
            if (!nz(shift).isEmpty() && !nz(shift).equals(String.valueOf(noShift))) continue;
            for (BlimsSampleTest t : tests.getOrDefault(s.getId(), new ArrayList<>())) {
                if (nz(t.getResult()).isEmpty()) continue;
                BlimsMasterItem tm = this.specTitik.efektif(testMaster.get(t.getTestCode()), s.getSubstanceCode());
                Double min = tm == null ? null : tm.getNum1(), max = tm == null ? null : tm.getNum2();
                BlimsMasterItem tmUmum = testMaster.get(t.getTestCode());
                String satuan = tmUmum != null && !nz(tmUmum.getC4()).isEmpty() ? nz(tmUmum.getC4()) : nz(t.getResultUnits());
                Double v = angka(t.getResult());
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("id", t.getId());
                r.put("sampleId", s.getId());
                r.put("kode", s.getKodeTampil());
                r.put("tglD", tglShift);
                r.put("tgl", tglShift.format(TGL));
                r.put("shift", noShift);
                r.put("plant", nz(s.getPlant()));
                r.put("unit", nz(s.getUnitName()));
                r.put("subUnit", nz(s.getSubUnit()));
                r.put("item", nz(t.getDescription()).isEmpty() ? nz(t.getTestCode()) : nz(t.getDescription()));
                r.put("min", min == null ? "-" : fmt(min));
                r.put("max", max == null ? "-" : fmt(max));
                r.put("nilai", nz(t.getResult()));
                r.put("satuan", satuan);
                r.put("status", nz(t.getStatus()));
                r.put("off", v != null && ((min != null && v < min) || (max != null && v > max)));
                out.add(r);
            }
        }
        if ("lube-oil".equals(jenis)) {
            tambahRiwayatLube(out, dari, sampai, shift, plant, unit, subUnit, oPlant, oUnit, oSub);
        }
        out.sort(Comparator.comparing((Map<String, Object> r) -> (LocalDate) r.get("tglD")).reversed()
                .thenComparing(r -> (Integer) r.get("shift"))
                .thenComparing(r -> (String) r.get("plant"), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r -> (String) r.get("unit"), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r -> (String) r.get("subUnit"), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r -> (String) r.get("item"), String.CASE_INSENSITIVE_ORDER));
        opsi.put("plant", oPlant);
        opsi.put("unit", oUnit);
        opsi.put("subUnit", oSub);
        return out;
    }

    /**
     * Riwayat hasil rutin Lube Oil hasil impor Excel Lab (tabel blims_lube_hist,
     * sql/migration_20261102_lube_hist.sql). Kolom Excel: SAMPLE AREA = Plant,
     * CODE UNIT = Unit, DTE TYPE = Sub Unit. Tanpa jam sampling -> shift 0 ("-"),
     * jadi tidak ikut bila saringan Shift diisi. Id baris = negatif (beda dari id test).
     * Tabel belum ada (mis. H2 lokal) = diam-diam dilewati.
     */
    void tambahRiwayatLube(List<Map<String, Object>> out, LocalDate dari, LocalDate sampai, String shift,
                           String plant, String unit, String subUnit,
                           Set<String> oPlant, Set<String> oUnit, Set<String> oSub) {
        List<Map<String, Object>> hasil;
        try {
            hasil = this.jdbc.queryForList(
                "SELECT id, tgl, plant, unit, sub_unit, item, nilai, satuan, remark FROM blims_lube_hist"
                + " WHERE tgl >= ? AND tgl < ?",
                java.sql.Date.valueOf(dari), java.sql.Date.valueOf(sampai.plusDays(1)));
        } catch (DataAccessException e) {
            LOG.warn("[routine-result] riwayat Lube Oil tidak terbaca: {}", e.getMessage());
            return;
        }
        boolean adaShift = !nz(shift).isEmpty();
        for (Map<String, Object> h : hasil) {
            String hp = str(h.get("PLANT")), hu = str(h.get("UNIT")), hs = str(h.get("SUB_UNIT"));
            if (!hp.isEmpty()) oPlant.add(hp);
            if (!nz(plant).isEmpty() && !nz(plant).equalsIgnoreCase(hp)) continue;
            if (!hu.isEmpty()) oUnit.add(hu);
            if (!nz(unit).isEmpty() && !nz(unit).equalsIgnoreCase(hu)) continue;
            if (!hs.isEmpty()) oSub.add(hs);
            if (!nz(subUnit).isEmpty() && !nz(subUnit).equalsIgnoreCase(hs)) continue;
            if (adaShift) continue;
            Object tg = h.get("TGL");
            LocalDate tgl = tg instanceof java.sql.Timestamp ? ((java.sql.Timestamp) tg).toLocalDateTime().toLocalDate()
                    : tg instanceof java.sql.Date ? ((java.sql.Date) tg).toLocalDate() : null;
            if (tgl == null) continue;
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", -((Number) h.get("ID")).longValue());
            r.put("sampleId", null);
            r.put("kode", "Histori");
            r.put("tglD", tgl);
            r.put("tgl", tgl.format(TGL));
            r.put("shift", 0);
            r.put("plant", hp);
            r.put("unit", hu);
            r.put("subUnit", hs);
            r.put("item", str(h.get("ITEM")));
            r.put("min", "-");
            r.put("max", "-");
            r.put("nilai", str(h.get("NILAI")));
            r.put("satuan", str(h.get("SATUAN")));
            r.put("status", "HISTORI");
            r.put("off", false);
            r.put("remark", str(h.get("REMARK")));
            out.add(r);
        }
    }

    /**
     * Data grafik trend untuk satu Analyzed Item pada saringan yang sama dengan daftar:
     * satu garis per Unit (+ Sub Unit), titik = {x: epoch ms tanggal shift, y: nilai}.
     * Maks {@link #MAKS_SERI_TREND} garis (yang titiknya terbanyak).
     */
    @GetMapping({"/laboratory/routine-result/{jenis}/trend"})
    @ResponseBody
    public Map<String, Object> trend(@PathVariable String jenis,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                     @RequestParam(required = false) String shift,
                                     @RequestParam(required = false) String plant,
                                     @RequestParam(required = false) String unit,
                                     @RequestParam(required = false) String subUnit,
                                     @RequestParam(required = false) String item) {
        Map<String, Object> hasil = new LinkedHashMap<>();
        if (jenisDari(jenis) == null) return hasil;
        LocalDate dari = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate sampai = to != null ? to : LocalDate.now();
        List<Map<String, Object>> semua = baris(jenis, dari, sampai, shift, plant, unit, subUnit, new HashMap<>());
        Map<String, List<Map<String, Object>>> seri = new LinkedHashMap<>();
        String satuan = "";
        for (int i = semua.size() - 1; i >= 0; i--) {
            Map<String, Object> r = semua.get(i);
            if (!nz(item).equalsIgnoreCase((String) r.get("item"))) continue;
            Double v = angka((String) r.get("nilai"));
            if (v == null) continue;
            if (satuan.isEmpty()) satuan = (String) r.get("satuan");
            String sub = (String) r.get("subUnit");
            String label = r.get("unit") + (sub == null || sub.isEmpty() ? "" : " (" + sub + ")");
            Map<String, Object> p = new LinkedHashMap<>();
            p.put("x", ((LocalDate) r.get("tglD")).toEpochDay() * 86400000L);
            p.put("y", v);
            seri.computeIfAbsent(label, k -> new ArrayList<>()).add(p);
        }
        List<Map.Entry<String, List<Map<String, Object>>>> urut = new ArrayList<>(seri.entrySet());
        urut.sort((a, b) -> b.getValue().size() - a.getValue().size());
        List<Map<String, Object>> ds = new ArrayList<>();
        for (int i = 0; i < urut.size() && i < MAKS_SERI_TREND; i++) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("label", urut.get(i).getKey());
            List<Map<String, Object>> titik = urut.get(i).getValue();
            titik.sort(Comparator.comparing(p -> (Long) p.get("x")));
            d.put("data", titik);
            ds.add(d);
        }
        hasil.put("item", nz(item));
        hasil.put("satuan", satuan);
        hasil.put("jumlahSeri", seri.size());
        hasil.put("datasets", ds);
        return hasil;
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString().trim();
    }

    private static Double angka(String s) {
        java.util.regex.Matcher m = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+").matcher(s == null ? "" : s.replace(',', '.'));
        if (!m.find()) return null;
        try {
            return Double.parseDouble(m.group());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String fmt(Double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf(d.longValue());
        return String.valueOf(d);
    }

    private static String csv(String v) {
        if (v.contains(",") || v.contains("\"") || v.contains("\n")) return "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
