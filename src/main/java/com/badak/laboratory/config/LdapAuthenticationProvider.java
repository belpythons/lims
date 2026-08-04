/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.model.Role;
import com.badak.laboratory.model.User;
import com.badak.laboratory.model.Worker;
import com.badak.laboratory.repository.RoleRepository;
import com.badak.laboratory.repository.UserRepository;
import com.badak.laboratory.repository.WorkerRepository;
import com.badak.laboratory.service.LdapService;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Arrays;

@Component
public class LdapAuthenticationProvider
implements AuthenticationProvider {
    private final LdapService ldapService;
    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final WorkerRepository workerRepo;
    private final PasswordEncoder passwordEncoder;

    public LdapAuthenticationProvider(LdapService ldapService, UserRepository userRepo, RoleRepository roleRepo, WorkerRepository workerRepo, PasswordEncoder passwordEncoder) {
        this.ldapService = ldapService;
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.workerRepo = workerRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String password;
        String username = authentication.getName();
        Map<String, String> info = this.ldapService.authenticate(username, password = authentication.getCredentials() == null ? null : authentication.getCredentials().toString());
        if (info == null) {
            throw new BadCredentialsException("LDAP authentication failed");
        }
        User user = this.userRepo.findByUsername(username).orElse(null);
        if (user == null) {
            Role role = this.roleRepo.findByName("CUSTOMER").orElseGet(() -> this.roleRepo.save(Role.builder().name("CUSTOMER").description("User/Customer").build()));
            user = User.builder().username(username).password(this.passwordEncoder.encode(UUID.randomUUID().toString())).fullName(info.getOrDefault("name", username)).employeeId(this.blankToNull(info.get("nik"))).department(info.get("dept")).enabled(true).roles(new HashSet<Role>(Arrays.asList(role))).build();
            user = this.userRepo.save(user);
            this.upsertWorker(info);
        }
        List authorities = user.getRoles().stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r.getName())).collect(Collectors.toList());
        org.springframework.security.core.userdetails.User principal = new org.springframework.security.core.userdetails.User(user.getUsername(), user.getPassword(), user.isEnabled(), true, true, true, authorities);
        return new UsernamePasswordAuthenticationToken(principal, password, authorities);
    }

    private void upsertWorker(Map<String, String> info) {
        String nik = info.get("nik");
        Worker w = nik != null && !nik.trim().isEmpty() ? this.workerRepo.findFirstByNopeg(nik).orElseGet(Worker::new) : new Worker();
        w.setName(info.getOrDefault("name", ""));
        if (nik != null && !nik.trim().isEmpty()) {
            w.setNopeg(nik);
        }
        w.setSection(info.get("section"));
        w.setDepartment(info.get("dept"));
        w.setJabatan(info.get("jabatan"));
        w.setActive(true);
        if (w.getName() != null && !w.getName().trim().isEmpty()) {
            this.workerRepo.save(w);
        }
    }

    private String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s;
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}

