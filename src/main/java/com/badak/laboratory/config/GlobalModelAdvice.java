package com.badak.laboratory.config;

import com.badak.laboratory.blims.BlimsRfidService;
import javax.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {
    private final BlimsRfidService rfidService;

    public GlobalModelAdvice(BlimsRfidService rfidService) {
        this.rfidService = rfidService;
    }

    @ModelAttribute(value="requestUri")
    public String requestUri(HttpServletRequest request) {
        return request != null && request.getRequestURI() != null ? request.getRequestURI() : "";
    }

    /**
     * Jumlah alarm gerbang RFID yang belum ditindaklanjuti, untuk badge merah
     * di nav modul /rfid. Hanya dihitung saat halaman /rfid/** dirender (bukan
     * untuk request lain, apalagi endpoint gerbang yang dipanggil hardware
     * terus-menerus). Fail-safe: apa pun masalahnya, badge menampilkan 0 dan
     * halaman tetap tampil.
     */
    @ModelAttribute(value="rfidOpenAlarms")
    public long rfidOpenAlarms(HttpServletRequest request) {
        try {
            /* gerbang-stockout-29sep: modul Laboratory Inventory (/inv) ikut menampilkan
               badge alarm karena RFID kini bagian dari modul itu. */
            if (request == null || request.getServletPath() == null
                    || !(request.getServletPath().startsWith("/rfid")
                    || request.getServletPath().startsWith("/inv"))) {
                return 0L;
            }
            return this.rfidService.openAlarmCount();
        } catch (Exception ex) {
            return 0L;
        }
    }
}
