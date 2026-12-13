package com.lims.laboratory;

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

import com.lims.laboratory.lims.LimsMediaController;
import com.lims.laboratory.lims.LimsService;
import com.lims.laboratory.controller.AdminController;
import com.lims.laboratory.repository.NewsItemRepository;
import com.lims.laboratory.repository.RoleRepository;
import com.lims.laboratory.service.UserService;

/**
 * Uji kontrol akses CMS & URL /lims/admin:
 * 1. URL /admin hanya dapat diakses oleh ROLE_ADMIN, dan mengarahkan ke /admin/user.
 * 2. Non-admin mengakses /admin melempar AccessDeniedException (403 Forbidden).
 * 3. CMS (/media) sepenuhnya tertutup bagi non-admin di tingkat controller & RBAC.
 * 4. Filter matcher /admin mencakup /admin persis maupun /admin/**.
 */
class AdminCmsAccessTest {

    private AdminController adminController;
    private LimsMediaController mediaController;
    private UserService userService;
    private RoleRepository roleRepository;
    private LimsService blimsService;
    private NewsItemRepository newsItemRepository;

    private Authentication adminAuth;
    private Authentication analystAuth;
    private Authentication userAuth;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        roleRepository = mock(RoleRepository.class);
        blimsService = mock(LimsService.class);
        newsItemRepository = mock(NewsItemRepository.class);

        adminController = new AdminController(userService, roleRepository);
        mediaController = new LimsMediaController(blimsService, newsItemRepository);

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
        assertEquals("lims/media-center", view);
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
}
