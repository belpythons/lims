/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import com.badak.laboratory.model.Role;
import com.badak.laboratory.repository.UserRepository;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService
implements UserDetailsService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        com.badak.laboratory.model.User user = this.userRepository.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("User tidak ditemukan: " + username));
        Set authorities = user.getRoles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName())).collect(Collectors.toSet());
        return new User(user.getUsername(), user.getPassword(), user.isEnabled(), true, true, true, authorities);
    }

    public com.badak.laboratory.model.User findByUsername(String username) {
        return this.userRepository.findByUsername(username).orElseThrow(() -> new RuntimeException("User tidak ditemukan: " + username));
    }

    public List<com.badak.laboratory.model.User> findAll() {
        return this.userRepository.findAll();
    }

    public com.badak.laboratory.model.User findById(Long id) {
        return (com.badak.laboratory.model.User)this.userRepository.findById(id).orElseThrow(() -> new RuntimeException("User tidak ditemukan"));
    }

    public com.badak.laboratory.model.User createUser(com.badak.laboratory.model.User user, Set<Role> roles) {
        user.setPassword(this.passwordEncoder.encode(user.getPassword()));
        user.setRoles(roles);
        return this.userRepository.save(user);
    }

    public com.badak.laboratory.model.User updateUser(Long id, com.badak.laboratory.model.User updatedUser) {
        com.badak.laboratory.model.User user = this.findById(id);
        user.setFullName(updatedUser.getFullName());
        user.setEmail(updatedUser.getEmail());
        user.setDepartment(updatedUser.getDepartment());
        user.setPhone(updatedUser.getPhone());
        user.setEmployeeId(updatedUser.getEmployeeId());
        user.setEnabled(updatedUser.isEnabled());
        if (updatedUser.getPassword() != null && !updatedUser.getPassword().trim().isEmpty()) {
            user.setPassword(this.passwordEncoder.encode(updatedUser.getPassword()));
        }
        return this.userRepository.save(user);
    }

    public void deleteUser(Long id) {
        this.userRepository.deleteById(id);
    }

    public boolean existsByUsername(String username) {
        return this.userRepository.existsByUsername(username);
    }
}

