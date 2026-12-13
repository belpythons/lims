package com.lims.laboratory.lims;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Laboratory > Procedure (permintaan Lab 16 Okt 2026): salinan HANYA-LIHAT dari
 * QMS - Standar Acuan (/qms/p/standar-acuan) di atas, Metode Uji
 * (/qms/p/metode-uji) di bawah. Data dibaca langsung dari modul QMS yang sama
 * (QMS_ACUAN/QMS_ACUANFILE, QMS_METODE/QMS_METODEFILE/QMS_METODEREG), jadi
 * selalu sama dengan QMS; tidak ada tombol tambah/ubah/hapus di sini. Berkas
 * dibuka lewat /qms/docs/file/{id} (pratinjau / unduh).
 */
@Controller
public class LimsProcedureController {

    private final LimsService svc;

    public LimsProcedureController(LimsService svc) {
        this.svc = svc;
    }

    @GetMapping({"/laboratory/modules", "/laboratory/procedure"})
    public String procedure(Model model) {
        model.addAttribute("active", "modules");

        /* ---------- Standar Acuan ---------- */
        Map<Long, List<LimsMasterItem>> berkasAcuan = perInduk(this.svc.masters("QMS_ACUANFILE"));
        Map<String, List<Map<String, Object>>> acuan = new LinkedHashMap<>();
        for (String k : LimsQmsAcuanController.BADAN.keySet()) acuan.put(k, new ArrayList<>());
        List<LimsMasterItem> semuaAcuan = new ArrayList<>(this.svc.masters("QMS_ACUAN"));
        semuaAcuan.sort(Comparator.comparing((LimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        for (LimsMasterItem a : semuaAcuan) {
            List<Map<String, Object>> l = acuan.get(nz(a.getCode()).toUpperCase());
            if (l == null) continue;
            l.add(baris(nz(a.getC1()), nz(a.getName()), nz(a.getC2()), nz(a.getC4()), "", nz(a.getStatus()),
                    berkasAcuan.getOrDefault(a.getId(), new ArrayList<>())));
        }
        List<Map<String, Object>> kartuAcuan = new ArrayList<>();
        for (Map.Entry<String, String[]> b : LimsQmsAcuanController.BADAN.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kode", b.getKey());
            m.put("nama", b.getValue()[0]);
            m.put("ket", b.getValue()[1]);
            m.put("rows", acuan.get(b.getKey()));
            m.put("count", acuan.get(b.getKey()).size());
            m.put("satuan", "dokumen");
            kartuAcuan.add(m);
        }

        /* ---------- Metode Uji ---------- */
        List<LimsMasterItem> berkasMetodeSemua = this.svc.masters("QMS_METODEFILE");
        Map<Long, List<LimsMasterItem>> berkasMetode = perInduk(berkasMetodeSemua);
        List<LimsMasterItem> semuaMetode = new ArrayList<>(this.svc.masters("QMS_METODE"));
        semuaMetode.sort(Comparator.comparing((LimsMasterItem x) -> nz(x.getC2()))
                .thenComparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        List<Map<String, Object>> kartuMetode = new ArrayList<>();
        for (Map.Entry<String, String> j : LimsQmsMetodeController.JENIS.entrySet()) {
            List<Map<String, Object>> rows = new ArrayList<>();
            if ("TKO".equals(j.getKey())) {
                /* TKO = berkas lepas tanpa entri register */
                for (LimsMasterItem f : berkasMetodeSemua) {
                    if (!"TKO".equalsIgnoreCase(nz(f.getCode())) || f.getParentId() != null) continue;
                    List<LimsMasterItem> satu = new ArrayList<>();
                    satu.add(f);
                    rows.add(baris("", nz(f.getName()), "", nz(f.getC4()), "", nz(f.getDescription()), satu));
                }
            } else {
                for (LimsMasterItem d : semuaMetode) {
                    if (!j.getKey().equalsIgnoreCase(nz(d.getC1()))) continue;
                    rows.add(baris(nz(d.getCode()), nz(d.getName()), nz(d.getC3()), nz(d.getC4()), nz(d.getC2()),
                            nz(d.getDescription()), berkasMetode.getOrDefault(d.getId(), new ArrayList<>())));
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kode", j.getKey());
            m.put("nama", j.getValue());
            m.put("rows", rows);
            m.put("count", rows.size());
            m.put("satuan", "TKO".equals(j.getKey()) ? "berkas" : "dokumen");
            kartuMetode.add(m);
        }
        List<Map<String, Object>> reg = new ArrayList<>();
        for (LimsMasterItem r : this.svc.masters("QMS_METODEREG")) {
            if (!"Y".equalsIgnoreCase(nz(r.getC6())) && !"Active".equalsIgnoreCase(nz(r.getStatus()))) continue;
            List<LimsMasterItem> satu = new ArrayList<>();
            satu.add(r);
            reg.add(baris(nz(r.getCode()), nz(r.getName()), "", nz(r.getC4()), nz(r.getC2()), "", satu));
        }
        Map<String, Object> mr = new LinkedHashMap<>();
        mr.put("kode", "REGISTER");
        mr.put("nama", "PDF register yang sudah ditandatangani (signed) per jenis & laboratorium");
        mr.put("rows", reg);
        mr.put("count", reg.size());
        mr.put("satuan", "berkas");
        kartuMetode.add(mr);

        model.addAttribute("kartuAcuan", kartuAcuan);
        model.addAttribute("kartuMetode", kartuMetode);
        return "lims/modules";
    }

    private static Map<Long, List<LimsMasterItem>> perInduk(List<LimsMasterItem> berkas) {
        Map<Long, List<LimsMasterItem>> out = new HashMap<>();
        for (LimsMasterItem f : berkas) {
            if (f.getParentId() == null || "Superseded".equalsIgnoreCase(nz(f.getStatus()))) continue;
            out.computeIfAbsent(f.getParentId(), k -> new ArrayList<>()).add(f);
        }
        for (List<LimsMasterItem> l : out.values()) l.sort(Comparator.comparing((LimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    private static Map<String, Object> baris(String no, String judul, String rev, String tgl, String lab, String ket,
                                             List<LimsMasterItem> berkas) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("no", no.isEmpty() ? "-" : no);
        m.put("judul", judul.isEmpty() ? "-" : judul);
        m.put("rev", rev.isEmpty() ? "-" : rev);
        m.put("tgl", tgl.isEmpty() ? "-" : tgl);
        m.put("lab", lab);
        m.put("ket", ket);
        List<Map<String, Object>> f = new ArrayList<>();
        for (LimsMasterItem b : berkas) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", b.getId());
            x.put("nama", nz(b.getName()));
            f.add(x);
        }
        m.put("berkas", f);
        return m;
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
