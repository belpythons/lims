package com.badak.laboratory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import com.badak.laboratory.blims.BlimsMediaController;
import com.badak.laboratory.blims.BlimsService;
import com.badak.laboratory.config.PlatformRbacBridgeTestHelper;
import com.badak.laboratory.controller.AdminController;
import com.badak.laboratory.repository.NewsItemRepository;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.service.UserService;

/**
 * Uji kontrol akses CMS & URL /blims/admin:
 * 1. URL /admin hanya dapat diakses oleh ROLE_ADMIN, dan mengarahkan ke /admin/user.
 * 2. Non-admin mengakses /admin melempar AccessDeniedException (403 Forbidden).
 * 3. CMS (/media) sepenuhnya tertutup bagi non-admin di tingkat controller & RBAC.
 * 4. Filter matcher /admin mencakup /admin persis maupun /admin/**.
 */
class AdminCmsAccessTest {

    private AdminController adminController;
    private BlimsMediaController mediaController;
    private UserService userService;
    private RoleRepository roleRepository;
    private BlimsService blimsService;
    private NewsItemRepository newsItemRepository;

    private Authentication adminAuth;
    private Authentication analystAuth;
    private Authentication userAuth;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        roleRepository = mock(RoleRepository.class);
        blimsService = mock(BlimsService.class);
        newsItemRepository = mock(NewsItemRepository.class);

        adminController = new AdminController(userService, roleRepository);
        mediaController = new BlimsMediaController(blimsService, newsItemRepository);

        adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "secret", Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));
        analystAuth = new UsernamePasswordAuthenticationToken(
                "analyst", "secret", Collections.singletonList(new SimpleGrantedAuthority("ROLE_ANALYST")));
        userAuth = new UsernamePasswordAuthenticationToken(
                "user", "secret", Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void adminBisaMengaksesUrlAdminDanDiarahkanKeAdminUser() {
        String result = adminController.adminIndex(adminAuth);
        assertEquals("redirect:/admin/user", result);
    }

    @Test
    void nonAdminMengaksesUrlAdminDitolakDenganAccessDeniedException() {
        assertThrows(AccessDeniedException.class, () -> adminController.adminIndex(analystAuth));
        assertThrows(AccessDeniedException.class, () -> adminController.adminIndex(userAuth));
        assertThrows(AccessDeniedException.class, () -> adminController.adminIndex(null));
    }

    @Test
    void adminBisaMembukaHalamanMediaCenterCms() {
        Model model = new ConcurrentModel();
        String view = mediaController.page(model, adminAuth);
        assertEquals("blims/media-center", view);
    }

    @Test
    void nonAdminMengaksesMediaCenterCmsDitolak() {
        Model model = new ConcurrentModel();
        assertThrows(AccessDeniedException.class, () -> mediaController.page(model, analystAuth));
        assertThrows(AccessDeniedException.class, () -> mediaController.page(model, userAuth));
        assertThrows(AccessDeniedException.class, () -> mediaController.page(model, null));
    }

    @Test
    void nonAdminTidakBisaMelakukanAksiMutasiPadaCms() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        assertThrows(AccessDeniedException.class, () -> mediaController.slotReset("hero-1", analystAuth, ra));
        assertThrows(AccessDeniedException.class, () -> mediaController.newsDelete(1L, analystAuth, ra));
        assertThrows(AccessDeniedException.class, () -> mediaController.newsToggle(1L, userAuth, ra));
        assertThrows(AccessDeniedException.class, () -> mediaController.reportDelete(1L, userAuth, ra));
        assertThrows(AccessDeniedException.class, () -> mediaController.reportHide(1L, userAuth, ra));
    }

    @Test
    void rbacPlatformHanyaMengizinkanRoleAdminUntukHalamanMedia() {
        assertTrue(PlatformRbacBridgeTestHelper.isAllowed("ADMIN", "/media"));
        assertTrue(PlatformRbacBridgeTestHelper.isAllowed("ADMIN", "/media/news"));

        assertFalse(PlatformRbacBridgeTestHelper.isAllowed("ANALYST", "/media"));
        assertFalse(PlatformRbacBridgeTestHelper.isAllowed("SUPERVISOR", "/media"));
        assertFalse(PlatformRbacBridgeTestHelper.isAllowed("CUSTOMER", "/media"));
        assertFalse(PlatformRbacBridgeTestHelper.isAllowed("VIEWER", "/media"));
        assertFalse(PlatformRbacBridgeTestHelper.isAllowed("USER", "/media"));

        // Halaman umum lainnya tetap bisa diakses oleh non-customer
        assertTrue(PlatformRbacBridgeTestHelper.isAllowed("ANALYST", "/laboratory"));
        assertTrue(PlatformRbacBridgeTestHelper.isAllowed("SUPERVISOR", "/library"));
    }

    @Test
    void adminSecurityFilterChainMatcherMencocokkanAdminDanAdminSubpaths() {
        OrRequestMatcher matcher = new OrRequestMatcher(
                new AntPathRequestMatcher("/admin"),
                new AntPathRequestMatcher("/admin/**"));

        MockHttpServletRequest reqAdminExact = new MockHttpServletRequest("GET", "/admin");
        reqAdminExact.setServletPath("/admin");
        MockHttpServletRequest reqAdminSlash = new MockHttpServletRequest("GET", "/admin/");
        reqAdminSlash.setServletPath("/admin/");
        MockHttpServletRequest reqAdminUser = new MockHttpServletRequest("GET", "/admin/user");
        reqAdminUser.setServletPath("/admin/user");
        MockHttpServletRequest reqMedia = new MockHttpServletRequest("GET", "/media");
        reqMedia.setServletPath("/media");
        MockHttpServletRequest reqModules = new MockHttpServletRequest("GET", "/modules-select");
        reqModules.setServletPath("/modules-select");

        assertTrue(matcher.matches(reqAdminExact), "/admin harus cocok dengan filter admin");
        assertTrue(matcher.matches(reqAdminSlash), "/admin/ harus cocok dengan filter admin");
        assertTrue(matcher.matches(reqAdminUser), "/admin/user harus cocok dengan filter admin");
        assertFalse(matcher.matches(reqMedia), "/media tidak boleh cocok dengan filter admin (ditangani oleh filter utama)");
        assertFalse(matcher.matches(reqModules), "/modules-select tidak boleh cocok dengan filter admin");
    }

    @Test
    void cmsDikonfigurasiSebagaiSectionMandiriBukanSubSectionAdmin() {
        String[][] menus = PlatformRbacBridgeTestHelper.getAdminMenus();
        boolean hasCmsSection = false;
        boolean hasMediaCenterChild = false;
        String cmsSectionId = null;

        for (String[] m : menus) {
            // Cek section CMS mandiri (top-level menu, parent == null)
            if ("Content Management (CMS)".equals(m[1]) && m[5] == null) {
                hasCmsSection = true;
                cmsSectionId = m[0];
            }
        }

        assertTrue(hasCmsSection, "CMS harus memiliki section mandiri (top-level menu) di PlatformRbacBridge");

        for (String[] m : menus) {
            // Cek Media Center berada di bawah section CMS mandiri
            if ("Media Center".equals(m[1]) || "Media Center (CMS)".equals(m[1])) {
                if (cmsSectionId != null && cmsSectionId.equals(m[5])) {
                    hasMediaCenterChild = true;
                }
                assertFalse("2".equals(m[5]), "Media Center tidak boleh menjadi sub-menu dari System Adm. (parent 2)");
                assertFalse("1".equals(m[5]), "Media Center tidak boleh menjadi sub-menu langsung dari Administration (parent 1)");
            }
        }

        assertTrue(hasMediaCenterChild, "Media Center harus berada di bawah section mandiri CMS");
    }
}
