package com.badak.laboratory.service.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Implementasi {@link LlmClient} untuk Google Gemini melalui REST.
 *
 * <p>Sengaja TIDAK memakai Spring AI maupun langchain4j: keduanya mensyaratkan
 * Java 17, sedangkan B-LIMS dibangun untuk Java 8. RestTemplate dan Jackson
 * sudah tersedia dari spring-boot-starter-web, jadi tidak ada dependensi baru
 * yang perlu ditambahkan ke pom.xml.
 *
 * <p>Kunci API TIDAK pernah ditulis di berkas yang masuk git. Nilainya diambil
 * dari config/secrets.properties atau environment variable BLIMS_AI_KEY, sesuai
 * aturan docs/KEAMANAN.md.
 */
@Component
public class GeminiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiLlmClient.class);

    /** Batas putaran pemanggilan fungsi, supaya model tidak berputar tanpa henti. */
    private static final int MAKS_PUTARAN = 4;

    private static final String INSTRUKSI_SISTEM =
            "Anda adalah Lab Assistant untuk modul Laboratory Inventory B-LIMS di Laboratorium PT Badak NGL.\n"
          + "Tugas Anda menjawab pertanyaan tentang lokasi penyimpanan, sisa stok, isi rak, bahan yang "
          + "berada di bawah batas minimum, rekomendasi lot FEFO, dan lot yang mendekati kedaluwarsa.\n\n"
          + "Aturan yang wajib dipatuhi:\n"
          + "1. Angka stok, lokasi, dan nama barang HARUS berasal dari hasil pemanggilan fungsi. "
          + "Jangan pernah mengarang atau memperkirakan angka.\n"
          + "2. Bila fungsi tidak mengembalikan barang yang cocok, katakan terus terang bahwa barangnya "
          + "tidak ditemukan, dan sarankan memeriksa ejaan atau membuka menu Items.\n"
          + "3. Jawab dalam bahasa Indonesia yang ringkas dan langsung ke inti.\n"
          + "4. Sertakan kode barang dan satuan saat menyebut stok, serta rak, shelf, dan posisi saat "
          + "menyebut lokasi.\n"
          + "5. Bila pengguna akan mengambil bahan, sebutkan lot mana yang harus diambil lebih dulu "
          + "menurut FEFO beserta tanggal kedaluwarsanya.\n"
          + "6. Anda hanya dapat membaca data. Bila pengguna meminta penambahan atau pengurangan stok, "
          + "arahkan ke menu Stock In atau Stock Out; jangan menyatakan Anda telah mencatat apa pun.\n\n"
          + "Catatan penting tentang data: stok TIDAK disimpan sebagai angka di master bahan, melainkan "
          + "dihitung dari seluruh mutasi. Angka yang dikembalikan fungsi sudah merupakan hasil "
          + "perhitungan tersebut, jadi pakai apa adanya.";

    private final InventoryTools tools;
    private final ObjectMapper json = new ObjectMapper();
    private final RestTemplate http;

    @Value("${app.ai.enabled:false}")
    private boolean dinyalakan;

    @Value("${app.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}")
    private String baseUrl;

    @Value("${app.ai.gemini.model:gemini-2.0-flash}")
    private String model;

    @Value("${app.ai.gemini.api-key:}")
    private String apiKey;

    public GeminiLlmClient(InventoryTools tools,
                           @Value("${app.ai.timeout-ms:8000}") int timeoutMs) {
        this.tools = tools;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.http = new RestTemplate(factory);
    }

    @Override
    public boolean aktif() {
        return this.dinyalakan && this.apiKey != null && !this.apiKey.trim().isEmpty();
    }

    @Override
    public String jawab(String pertanyaan) throws Exception {
        List<Map<String, Object>> contents = new ArrayList<Map<String, Object>>();
        contents.add(bagian("user", teksPart(pertanyaan)));

        for (int putaran = 0; putaran < MAKS_PUTARAN; putaran++) {
            Map<String, Object> balasan = kirim(contents);
            Map<String, Object> isiModel = isiKandidatPertama(balasan);
            if (isiModel == null) {
                return null;
            }

            List<Map<String, Object>> parts = daftarPeta(isiModel.get("parts"));
            Map<String, Object> panggilan = cariFunctionCall(parts);

            if (panggilan == null) {
                return gabungTeks(parts);
            }

            // Riwayat harus memuat permintaan fungsi dari model, lalu hasilnya,
            // supaya model tahu fungsi mana yang sudah dijawab.
            contents.add(bagian("model", parts));

            String nama = String.valueOf(panggilan.get("name"));
            Map<String, Object> argumen = peta(panggilan.get("args"));
            Map<String, Object> hasil;
            try {
                hasil = this.tools.panggil(nama, argumen);
            } catch (RuntimeException e) {
                log.warn("[app.ai] fungsi {} gagal dijalankan: {}", nama, e.toString());
                hasil = new LinkedHashMap<String, Object>();
                hasil.put("galat", "Fungsi gagal dijalankan: " + e.getMessage());
            }

            Map<String, Object> functionResponse = new LinkedHashMap<String, Object>();
            functionResponse.put("name", nama);
            functionResponse.put("response", hasil);
            Map<String, Object> part = new LinkedHashMap<String, Object>();
            part.put("functionResponse", functionResponse);
            contents.add(bagian("user", Collections.singletonList(part)));
        }

        log.warn("[app.ai] batas {} putaran pemanggilan fungsi tercapai tanpa jawaban akhir.", MAKS_PUTARAN);
        return null;
    }

    private Map<String, Object> kirim(List<Map<String, Object>> contents) throws Exception {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("system_instruction", bagianTanpaRole(teksPart(INSTRUKSI_SISTEM)));
        body.put("contents", contents);

        Map<String, Object> toolBlok = new LinkedHashMap<String, Object>();
        toolBlok.put("function_declarations", this.tools.deklarasi());
        body.put("tools", Collections.singletonList(toolBlok));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        // Kunci dikirim lewat header, bukan query string, supaya tidak ikut
        // tercatat di log akses maupun riwayat proxy.
        headers.set("x-goog-api-key", this.apiKey.trim());

        String url = this.baseUrl.replaceAll("/+$", "") + "/models/" + this.model + ":generateContent";
        String respons = this.http.postForObject(url,
                new HttpEntity<String>(this.json.writeValueAsString(body), headers), String.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> hasil = this.json.readValue(respons, Map.class);
        return hasil;
    }

    private static Map<String, Object> isiKandidatPertama(Map<String, Object> balasan) {
        List<Map<String, Object>> kandidat = daftarPeta(balasan == null ? null : balasan.get("candidates"));
        if (kandidat.isEmpty()) {
            return null;
        }
        return peta(kandidat.get(0).get("content"));
    }

    private static Map<String, Object> cariFunctionCall(List<Map<String, Object>> parts) {
        for (Map<String, Object> p : parts) {
            Object fc = p.get("functionCall");
            if (fc != null) {
                return peta(fc);
            }
        }
        return null;
    }

    private static String gabungTeks(List<Map<String, Object>> parts) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> p : parts) {
            Object t = p.get("text");
            if (t != null) {
                sb.append(t);
            }
        }
        String hasil = sb.toString().trim();
        return hasil.isEmpty() ? null : hasil;
    }

    private static List<Map<String, Object>> teksPart(String teks) {
        Map<String, Object> p = new LinkedHashMap<String, Object>();
        p.put("text", teks);
        return Collections.singletonList(p);
    }

    private static Map<String, Object> bagian(String role, List<Map<String, Object>> parts) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("role", role);
        m.put("parts", parts);
        return m;
    }

    private static Map<String, Object> bagianTanpaRole(List<Map<String, Object>> parts) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("parts", parts);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> peta(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<String, Object>();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> daftarPeta(Object o) {
        if (!(o instanceof List)) {
            return new ArrayList<Map<String, Object>>();
        }
        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        for (Object x : (List<Object>) o) {
            if (x instanceof Map) {
                hasil.add((Map<String, Object>) x);
            }
        }
        return hasil;
    }
}
