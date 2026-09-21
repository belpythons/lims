package com.badak.laboratory.config;

import java.util.Arrays;
import java.util.HashSet;

import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.repository.UserRepository;

/**
 * Menyemai role dan akun fallback (non-LDAP) supaya layar bisa dibuka waktu
 * direktori LDAP tidak terjangkau (mis. profil {@code h2} di laptop).
 *
 * <p>Diekstrak dari {@code DataInitializer} lama (diarsipkan ke
 * {@code legacy-archive/}) saat modul inventaris lama dipisah dari aplikasi
 * aktif. Sengaja TANPA {@code @Order}: {@code PlatformRbacBridge} mengasumsikan
 * seeder akun ini berjalan paling akhir/tanpa urutan eksplisit.
 */
@Component
public class AuthAccountInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthAccountInitializer(UserRepository userRepository, RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (this.userRepository.count() > 0L) {
            return;
        }
        Role roleAdmin = this.roleRepository.save(Role.builder().name("ADMIN").description("Administrator sistem, akses penuh").build());
        Role roleAnalyst = this.roleRepository.save(Role.builder().name("ANALYST").description("Analis laboratorium, input stok & LHU").build());
        Role roleReviewer = this.roleRepository.save(Role.builder().name("REVIEWER").description("Reviewer LHU, approval hasil uji").build());
        Role roleManager = this.roleRepository.save(Role.builder().name("MANAGER").description("Manajer lab, laporan & monitoring").build());
        this.roleRepository.save(Role.builder().name("VIEWER").description("Read-only, akses dashboard & laporan").build());

        User admin = User.builder().username("admin").password(this.passwordEncoder.encode("admin123")).fullName("Administrator Lab").email("admin@badakngl.co.id").employeeId("EMP-001").department("Laboratory Management").phone("0812-0000-0001").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAdmin))).build();
        User analyst1 = User.builder().username("analyst1").password(this.passwordEncoder.encode("analyst123")).fullName("Dr. Andi Pratama").email("andi.pratama@badakngl.co.id").employeeId("EMP-002").department("Chemical Analysis").phone("0812-0000-0002").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst))).build();
        User analyst2 = User.builder().username("analyst2").password(this.passwordEncoder.encode("analyst123")).fullName("Siti Rahayu, M.Si").email("siti.rahayu@badakngl.co.id").employeeId("EMP-003").department("Physical Testing").phone("0812-0000-0003").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst))).build();
        User reviewer = User.builder().username("reviewer").password(this.passwordEncoder.encode("reviewer123")).fullName("Budi Santoso, MT").email("budi.santoso@badakngl.co.id").employeeId("EMP-004").department("Quality Assurance").phone("0812-0000-0004").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleAnalyst, roleReviewer))).build();
        User manager = User.builder().username("manager").password(this.passwordEncoder.encode("manager123")).fullName("Dr. Ir. Hendra Wijaya").email("hendra.wijaya@badakngl.co.id").employeeId("EMP-005").department("Laboratory Operations").phone("0812-0000-0005").enabled(true).roles(new HashSet<Role>(Arrays.asList(roleManager, roleReviewer))).build();
        this.userRepository.saveAll(Arrays.asList(admin, analyst1, analyst2, reviewer, manager));

        System.out.println("=========================================================");
        System.out.println("  LAB INFORMATION MANAGEMENT SYSTEM - PT BADAK NGL - AKUN FALLBACK DIBUAT");
        System.out.println("=========================================================");
        System.out.println("  Roles     : ADMIN, ANALYST, REVIEWER, MANAGER, VIEWER");
        System.out.println("  Admin     : admin / admin123     [ADMIN]");
        System.out.println("  Analyst   : analyst1 / analyst123 [ANALYST]");
        System.out.println("  Reviewer  : reviewer / reviewer123 [ANALYST, REVIEWER]");
        System.out.println("  Manager   : manager / manager123   [MANAGER, REVIEWER]");
        System.out.println("=========================================================");
    }
}
