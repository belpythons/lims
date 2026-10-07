package com.badak.laboratory.blims;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Halaman "belum tersedia" untuk modul yang dikosongkan sementara (lihat {@link BlimsModulKosongFilter}). */
@Controller
public class BlimsModulKosongController {

    @GetMapping({BlimsModulKosongFilter.HALAMAN})
    public String belumTersedia(@RequestParam(required = false) String nama, Model model) {
        /* hanya nama yang dikenal yang ditampilkan: parameter bebas tidak dipantulkan ke halaman */
        String tampil = "Environment Control".equals(nama) ? "Environment Control"
                : ("Library".equals(nama) ? "Library" : "Modul ini");
        model.addAttribute("nama", tampil);
        return "blims/modul-belum-tersedia";
    }
}
