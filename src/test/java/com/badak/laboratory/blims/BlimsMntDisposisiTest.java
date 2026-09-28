package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * Disposisi Berita Acara Kerusakan Alat (#54, 28 Sep 2026): hanya bila evidence
 * lengkap, tiga posisi wajib, penerima dipastikan ulang ke LDAP di server.
 */
class BlimsMntDisposisiTest {

    private static final Long ALAT = Long.valueOf(4101L);
    private static final Long RUSAK = Long.valueOf(4201L);

    private static UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private static BlimsService svc(boolean adaTtd, List<BlimsMasterItem> dispo) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem alat = BlimsMasterItem.builder().id(ALAT).module("MNT_ASSET")
                .code("GC-58").name("Gas Chromatography").c1("Agilent").c2("SN-1").c3("Gas Lab").build();
        BlimsMasterItem rusak = BlimsMasterItem.builder().id(RUSAK).module("MNT_DAMAGE").parentId(ALAT)
                .code("BA/KRS/2026/020").name("Detektor FID tidak menyala")
                .c1("2026-09-27").c3("Terbuka").c4("Sekar Afifah").build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_ASSET")).thenReturn(Collections.singletonList(alat));
        when(svc.masters("MNT_DAMAGE")).thenReturn(Collections.singletonList(rusak));
        if (adaTtd) {
            when(svc.masters("MNT_FILE")).thenReturn(Collections.singletonList(
                    BlimsMasterItem.builder().id(Long.valueOf(4301L)).module("MNT_FILE").parentId(RUSAK)
                            .code("DAMAGE").c2("TTD").c1("tidak-ada.pdf").name("ba-ttd.pdf")
                            .c4("2026-09-27 10:00").build()));
        }
        when(svc.master(ALAT)).thenReturn(alat);
        when(svc.master(RUSAK)).thenReturn(rusak);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("MNT_DISPO", RUSAK)).thenReturn(dispo);
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(i -> i.getArgument(0));
        return svc;
    }

    private static String render(BlimsService svc) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svc).dmgList(null, null, m, admin());
        return QmsRenderUji.render(view, m);
    }

    private static Map<String, String> orang(String uid, String nama, String mail) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("uid", uid); m.put("nama", nama); m.put("email", mail); m.put("nik", "1234");
        return m;
    }

    @Test
    void evidenceLengkapHanyaBilaBeritaAcaraBertandaTanganAda() {
        BlimsMasterItem d = BlimsMasterItem.builder().name("x").c1("2026-09-27").c4("p").build();
        assertTrue(BlimsMntController.evidenceDmg(d, true).stream().allMatch(e -> Boolean.TRUE.equals(e.get("ok"))));
        assertFalse(BlimsMntController.evidenceDmg(d, false).stream().allMatch(e -> Boolean.TRUE.equals(e.get("ok"))));
        BlimsMasterItem tanpaPelapor = BlimsMasterItem.builder().name("x").c1("2026-09-27").build();
        assertFalse(BlimsMntController.evidenceDmg(tanpaPelapor, true).stream().allMatch(e -> Boolean.TRUE.equals(e.get("ok"))));
    }

    @Test
    void filterLdapPerKataDanAmanDariInjeksi() {
        String f = BlimsLdapDirektori.filterCari("iskandar sob*(");
        assertTrue(f.contains("(uid=*iskandar*)"));
        assertTrue(f.contains("(givenName=*sob\\2a\\28*)"), f);
        assertFalse(f.contains("cn="), "cn meracuni filter eDirectory");
    }

    @Test
    void halamanMenampilkanTombolDisposisiSaatEvidenceLengkap() {
        String html = render(svc(true, Collections.<BlimsMasterItem>emptyList()));
        assertTrue(html.contains("Siap didisposisi"));
        assertTrue(html.contains("onclick=\"dspBuka(this)\""));
        for (String k : new String[]{"uid_ANALYST_DAILY", "uid_SUPERVISOR", "uid_CHEMIST"}) {
            assertTrue(html.contains(k), "slot posisi hilang: " + k);
        }
    }

    @Test
    void tombolDisposisiTerkunciSaatEvidenceBelumLengkap() {
        String html = render(svc(false, Collections.<BlimsMasterItem>emptyList()));
        assertTrue(html.contains("Evidence belum lengkap"));
        assertFalse(html.contains("onclick=\"dspBuka(this)\""));
    }

    @Test
    void penerimaDisposisiTampilDiTabel() {
        List<BlimsMasterItem> dispo = Arrays.asList(
                BlimsMasterItem.builder().id(1L).module("MNT_DISPO").parentId(RUSAK).code("SUPERVISOR")
                        .name("Yuniar Febrianto").c1("Supervisor").c2("matersupv").c3("m@x").c7("TERKIRIM").build(),
                BlimsMasterItem.builder().id(2L).module("MNT_DISPO").parentId(RUSAK).code("ANALYST_DAILY")
                        .name("Iskandar Sobirin").c1("Analyst Daily").c2("sobirin").c3("s@x").c7("GAGAL: x").build());
        String html = render(svc(true, dispo));
        assertTrue(html.contains("Iskandar Sobirin"));
        assertTrue(html.contains("Yuniar Febrianto"));
        assertTrue(html.indexOf("Iskandar Sobirin") < html.indexOf("Yuniar Febrianto"),
                "urutan mengikuti posisi: Analyst Daily lebih dulu");
    }

    @Test
    void disposisiDitolakBilaEvidenceBelumLengkap() {
        BlimsService s = svc(false, Collections.<BlimsMasterItem>emptyList());
        BlimsMntController c = new BlimsMntController(s);
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.dmgDisposisi(RUSAK, new HashMap<String, String>(), admin(), admin(), ra);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("evidence belum lengkap"));
        verify(s, never()).save(any(BlimsMasterItem.class));
    }

    @Test
    void disposisiMenyimpanTigaPenerimaDenganSurelDariLdap() {
        BlimsService s = svc(true, Collections.<BlimsMasterItem>emptyList());
        BlimsMntController c = new BlimsMntController(s);
        BlimsLdapDirektori dir = mock(BlimsLdapDirektori.class);
        when(dir.cariUid("sobirin")).thenReturn(orang("sobirin", "Iskandar Sobirin", "sobirin@badaklng.com"));
        when(dir.cariUid("matersupv")).thenReturn(orang("matersupv", "Material Supervisor (Yuniar)", "matersupv@badaklng.com"));
        when(dir.cariUid("chem1")).thenReturn(orang("chem1", "Chemist Satu", "chem1@badaklng.com"));
        BlimsMntDisposisiMail mail = mock(BlimsMntDisposisiMail.class);
        when(mail.kirim(anyString(), any(), any(), any(), any(), any(), any())).thenReturn("TERKIRIM");
        ReflectionTestUtils.setField(c, "direktori", dir);
        ReflectionTestUtils.setField(c, "dispoMail", mail);

        Map<String, String> form = new HashMap<String, String>();
        form.put("uid_ANALYST_DAILY", "sobirin");
        form.put("uid_SUPERVISOR", "matersupv");
        form.put("uid_CHEMIST", "chem1");
        form.put("email_CHEMIST", "palsu@luar.com");   /* isian peramban diabaikan */
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.dmgDisposisi(RUSAK, form, admin(), admin(), ra);

        ArgumentCaptor<BlimsMasterItem> cap = ArgumentCaptor.forClass(BlimsMasterItem.class);
        verify(s, times(3)).save(cap.capture());
        List<BlimsMasterItem> disimpan = cap.getAllValues();
        assertEquals("ANALYST_DAILY", disimpan.get(0).getCode());
        assertEquals("CHEMIST", disimpan.get(2).getCode());
        assertEquals("chem1@badaklng.com", disimpan.get(2).getC3(), "surel diambil dari LDAP");
        assertEquals("TERKIRIM", disimpan.get(1).getC7());
        verify(mail, times(3)).kirim(anyString(), any(), any(), any(), any(), any(), any());
        assertTrue(String.valueOf(ra.getFlashAttributes().get("msg")).startsWith("Disposisi tersimpan"));
    }

    @Test
    void disposisiDitolakBilaSatuPosisiKosong() {
        BlimsService s = svc(true, Collections.<BlimsMasterItem>emptyList());
        BlimsMntController c = new BlimsMntController(s);
        BlimsLdapDirektori dir = mock(BlimsLdapDirektori.class);
        when(dir.cariUid("sobirin")).thenReturn(orang("sobirin", "Iskandar Sobirin", "sobirin@badaklng.com"));
        ReflectionTestUtils.setField(c, "direktori", dir);
        Map<String, String> form = new HashMap<String, String>();
        form.put("uid_ANALYST_DAILY", "sobirin");
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.dmgDisposisi(RUSAK, form, admin(), admin(), ra);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("Pilih pegawai"));
        verify(s, never()).save(any(BlimsMasterItem.class));
    }
}
