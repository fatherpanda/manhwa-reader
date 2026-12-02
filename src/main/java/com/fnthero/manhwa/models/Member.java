package com.fnthero.manhwa.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@Entity
@Data
public class Member implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public int idx;
    public @Column(name = "nv_id") String nvId;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public @Column(name = "nv_pass") String nvPass;
    public @Column(name = "nv_name") String nvName;
    public @Column(name = "nv_type") String nvType;
    public @Column(name = "nv_last_login") Date nvLastLogin;
    public @Column(name = "nv_regdate") Date nvRegdate;
    private String auth = "USER";
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> roles = new HashSet<>();

        for (String role : auth.split(",")) {
            roles.add(new SimpleGrantedAuthority(role));
        }

        return roles;
    }

    @JsonIgnore
    @Override
    public String getPassword() {
        return nvPass;
    }

    @Override
    public String getUsername() {
        return nvId;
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
}
