package com.badak.laboratory.blims;

import com.badak.laboratory.blims.BlimsRfidGateEvent.Arah;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint REST yang dipanggil reader gerbang RFID setiap kali membaca tag.
 * Porting dari GateApiController aplikasi warehouse RFID (.190:8093) dengan
 * kontrak JSON yang SAMA supaya firmware/konfigurasi reader tidak berubah:
 *
 *   POST /blims/api/gate/scan
 *   Header: X-Gate-Key: <shared key>   (hanya dicek bila app.gate.api-key diisi)
 *   Body  : {"tag":"E2801160...","direction":"EXIT","readerId":"GATE-01"}
 *   Reply : {"alarm":true,"result":"ALARM_UNAUTHORIZED","message":"...",
 *            "eventId":42,"assetTag":"ALAT","assetName":"GC-01 -- Gas Chromatograph"}
 *
 * Reader menyalakan sirene/strobo bila alarm=true. Endpoint ini dibuka tanpa
 * sesi login (permitAll di SecurityConfig); satu-satunya pengaman X-Gate-Key.
 * Segmen /api sudah ada di BlimsOnlyFilter.ALLOWED_PREFIXES.
 *
 * Catatan Java 8: ScanRequest/ScanResponse kelas POJO biasa (bukan record).
 */
@RestController
@RequestMapping("/api/gate")
public class BlimsRfidGateApiController {

    private final BlimsRfidService svc;

    @Value("${app.gate.api-key:}")
    private String configuredKey;

    public BlimsRfidGateApiController(BlimsRfidService svc) {
        this.svc = svc;
    }

    public static class ScanRequest {
        private String tag;
        private String direction;
        private String readerId;

        public String getTag() { return tag; }
        public void setTag(String tag) { this.tag = tag; }
        public String getDirection() { return direction; }
        public void setDirection(String direction) { this.direction = direction; }
        public String getReaderId() { return readerId; }
        public void setReaderId(String readerId) { this.readerId = readerId; }
    }

    public static class ScanResponse {
        private boolean alarm;
        private String result;
        private String message;
        private Long eventId;
        private String assetTag;
        private String assetName;

        public ScanResponse(boolean alarm, String result, String message, Long eventId,
                            String assetTag, String assetName) {
            this.alarm = alarm;
            this.result = result;
            this.message = message;
            this.eventId = eventId;
            this.assetTag = assetTag;
            this.assetName = assetName;
        }

        public boolean isAlarm() { return alarm; }
        public String getResult() { return result; }
        public String getMessage() { return message; }
        public Long getEventId() { return eventId; }
        public String getAssetTag() { return assetTag; }
        public String getAssetName() { return assetName; }
    }

    @PostMapping("/scan")
    public ResponseEntity<ScanResponse> scan(@RequestBody ScanRequest req,
            @RequestHeader(value = "X-Gate-Key", required = false) String key) {
        if (configuredKey != null && !configuredKey.trim().isEmpty() && !configuredKey.equals(key)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ScanResponse(false, "UNAUTHORIZED", "Invalid gate key", null, null, null));
        }

        Arah arah;
        try {
            arah = req.getDirection() == null
                    ? Arah.EXIT
                    : Arah.valueOf(req.getDirection().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest()
                    .body(new ScanResponse(false, "BAD_DIRECTION",
                            "direction must be EXIT or ENTRY", null, null, null));
        }

        BlimsRfidGateEvent e = svc.scan(req.getTag(), arah, req.getReaderId());
        return ResponseEntity.ok(new ScanResponse(
                e.isAlarm(),
                e.getResult().name(),
                e.getResult().getLabel(),
                e.getId(),
                e.getTag() != null ? e.getTag().getObjectType().name() : null,
                e.getTag() != null ? e.getTag().getLabel() : null));
    }
}
