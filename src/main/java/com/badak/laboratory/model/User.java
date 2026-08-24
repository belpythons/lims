/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Role;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="users")
public class User {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="users_seq")
    @SequenceGenerator(name="users_seq", sequenceName="SEQ_USERS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(unique=true, nullable=false, length=50)
    private String username;
    @NotBlank
    @Column(nullable=false)
    private String password;
    @NotBlank
    @Column(name="full_name", nullable=false, length=100)
    private String fullName;
    @Email
    @Column(length=100)
    private String email;
    @Column(name="employee_id", unique=true, length=30)
    private String employeeId;
    @Column(name="department", length=50)
    private String department;
    @Column(name="phone", length=20)
    private String phone;
    @Column(nullable=false)
    private boolean enabled;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @ManyToMany(fetch=FetchType.EAGER, cascade={CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(name="user_roles", joinColumns={@JoinColumn(name="user_id")}, inverseJoinColumns={@JoinColumn(name="role_id")})
    private Set<Role> roles;

    private static boolean $default$enabled() {
        return true;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    private static Set<Role> $default$roles() {
        return new HashSet<Role>();
    }

    public static UserBuilder builder() {
        return new UserBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getUsername() {
        return this.username;
    }

    public String getPassword() {
        return this.password;
    }

    public String getFullName() {
        return this.fullName;
    }

    public String getEmail() {
        return this.email;
    }

    public String getEmployeeId() {
        return this.employeeId;
    }

    public String getDepartment() {
        return this.department;
    }

    public String getPhone() {
        return this.phone;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public Set<Role> getRoles() {
        return this.roles;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setEmployeeId(String employeeId) {
        this.employeeId = employeeId;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setRoles(Set<Role> roles) {
        this.roles = roles;
    }

    public User() {
        this.enabled = User.$default$enabled();
        this.createdAt = User.$default$createdAt();
        this.roles = User.$default$roles();
    }

    public User(Long id, String username, String password, String fullName, String email, String employeeId, String department, String phone, boolean enabled, LocalDateTime createdAt, Set<Role> roles) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.email = email;
        this.employeeId = employeeId;
        this.department = department;
        this.phone = phone;
        this.enabled = enabled;
        this.createdAt = createdAt;
        this.roles = roles;
    }

    public static class UserBuilder {
        private Long id;
        private String username;
        private String password;
        private String fullName;
        private String email;
        private String employeeId;
        private String department;
        private String phone;
        private boolean enabled$set;
        private boolean enabled$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private boolean roles$set;
        private Set<Role> roles$value;

        UserBuilder() {
        }

        public UserBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public UserBuilder username(String username) {
            this.username = username;
            return this;
        }

        public UserBuilder password(String password) {
            this.password = password;
            return this;
        }

        public UserBuilder fullName(String fullName) {
            this.fullName = fullName;
            return this;
        }

        public UserBuilder email(String email) {
            this.email = email;
            return this;
        }

        public UserBuilder employeeId(String employeeId) {
            this.employeeId = employeeId;
            return this;
        }

        public UserBuilder department(String department) {
            this.department = department;
            return this;
        }

        public UserBuilder phone(String phone) {
            this.phone = phone;
            return this;
        }

        public UserBuilder enabled(boolean enabled) {
            this.enabled$value = enabled;
            this.enabled$set = true;
            return this;
        }

        public UserBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public UserBuilder roles(Set<Role> roles) {
            this.roles$value = roles;
            this.roles$set = true;
            return this;
        }

        public User build() {
            boolean enabled$value = this.enabled$value;
            if (!this.enabled$set) {
                enabled$value = User.$default$enabled();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = User.$default$createdAt();
            }
            Set<Role> roles$value = this.roles$value;
            if (!this.roles$set) {
                roles$value = User.$default$roles();
            }
            return new User(this.id, this.username, this.password, this.fullName, this.email, this.employeeId, this.department, this.phone, enabled$value, createdAt$value, roles$value);
        }

        public String toString() {
            return "User.UserBuilder(id=" + this.id + ", username=" + this.username + ", password=" + (this.password == null ? "null" : "***DISENSOR***") + ", fullName=" + this.fullName + ", email=" + this.email + ", employeeId=" + this.employeeId + ", department=" + this.department + ", phone=" + this.phone + ", enabled$value=" + this.enabled$value + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", roles$value=" + String.valueOf(this.roles$value) + ")";
        }
    }
}

