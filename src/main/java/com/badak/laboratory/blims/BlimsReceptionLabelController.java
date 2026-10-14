package com.badak.laboratory.blims;

import com.badak.laboratory.service.BarcodeService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Reception & Allocation (permintaan Lab 14 Okt 2026):
 * <ul>
 *   <li>Print Labels = satu label barcode PER PARAMETER (5 parameter = 5 label),
 *       isinya barcode sample code, jenis sampel, sub unit, nama parameter;</li>
 *   <li>Edit Sample = hanya Jenis Sampel, Sub Unit, Size, Container.</li>
 * </ul>
 */
@Controller
public class BlimsReceptionLabelController {

    private final BlimsService svc;
    private final BarcodeService barcode;

    public BlimsReceptionLabelController(BlimsService svc, BarcodeService barcode) {
        this.svc = svc;
        this.barcode = barcode;
    }

    @GetMapping({"/laboratory/reception/labels"})
    public String labels(@RequestParam(required = false) List<Long> ids, Model model) {
        Map<String, String> namaTest = new LinkedHashMap<>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            if (t.getCode() != null) namaTest.put(t.getCode(), t.getName());
        }
        List<Map<String, String>> label = new ArrayList<>();
        List<String> dilewati = new ArrayList<>();
        if (ids != null) {
            for (Long id : ids) {
                BlimsSample s = this.svc.sample(id);
                if (s == null) continue;
                /* Sample code resmi baru ada setelah diterima lab; label dengan kode
                   sementara tidak berguna untuk dipindai. */
                if (s.isKodeSementara()) {
                    dilewati.add(nz(s.getBatchCode()) + (nz(s.getSubUnit()).isEmpty() ? "" : " (" + s.getSubUnit() + ")"));
                    continue;
                }
                String gambar = this.barcode.generateBarcodeBase64(s.getSampleCode());
                for (BlimsSampleTest t : this.svc.testsOf(id)) {
                    Map<String, String> l = new LinkedHashMap<>();
                    l.put("barcode", gambar);
                    l.put("kode", s.getSampleCode());
                    l.put("jenis", nz(s.getSampleType()));
                    l.put("subUnit", nz(s.getSubUnit()));
                    String nama = nz(t.getDescription());
                    if (nama.isEmpty()) nama = nz(namaTest.get(t.getTestCode()));
                    l.put("parameter", nama.isEmpty() ? nz(t.getTestCode()) : nama);
                    label.add(l);
                }
            }
        }
        model.addAttribute("label", label);
        model.addAttribute("dilewati", dilewati);
        return "blims/reception-labels";
    }

    @PostMapping({"/laboratory/reception/edit/{id}"})
    public String edit(@PathVariable Long id,
                       @RequestParam(required = false) String sampleType,
                       @RequestParam(required = false) String subUnit,
                       @RequestParam(required = false) String sampleSize,
                       @RequestParam(required = false) String sizeUnit,
                       @RequestParam(required = false) String containerType,
                       RedirectAttributes ra) {
        String back = "redirect:/laboratory/reception";
        BlimsSample s = this.svc.sample(id);
        if (s == null) {
            ra.addFlashAttribute("flashError", "Sample tidak ditemukan.");
            return back;
        }
        Double size = null;
        if (!nz(sampleSize).isEmpty()) {
            try {
                size = Double.valueOf(nz(sampleSize).replace(',', '.'));
            } catch (NumberFormatException e) {
                ra.addFlashAttribute("flashError", "Size harus berupa angka.");
                return back;
            }
        }
        s.setSampleType(kosongNull(sampleType));
        s.setSubUnit(kosongNull(subUnit));
        s.setSampleSize(size);
        s.setSizeUnit(kosongNull(sizeUnit));
        s.setContainerType(kosongNull(containerType));
        this.svc.save(s);
        ra.addFlashAttribute("flash", "Sample " + (s.isKodeSementara() ? nz(s.getBatchCode()) : s.getSampleCode())
                + " diperbarui.");
        return back;
    }

    private static String kosongNull(String s) {
        return nz(s).isEmpty() ? null : nz(s);
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
