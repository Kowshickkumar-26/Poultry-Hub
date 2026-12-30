package com.poultry.operations.security;

import com.poultry.operations.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final UserSnapshot user;

    public UserPrincipal(Long id, String email, String name, String phone, Role role) {
        this.user = UserSnapshot.builder()
                .id(id)
                .email(email)
                .name(name != null ? name : email)
                .phone(phone)
                .role(role)
                .build();
    }

    public Long getId() {
        return user.getId();
    }

    public Role getRole() {
        return user.getRole();
    }

    public String getName() {
        return user.getName();
    }

    public UserSnapshot getUser() {
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class UserSnapshot {
        private final Long id;
        private final String email;
        private final String name;
        private final String phone;
        private final Role role;
    }
}
