package com.accessflow.model;

import org.springframework.security.core.GrantedAuthority;

public enum Role implements GrantedAuthority {
    ADMIN,
    FACULTY,
    STUDENT;

    @Override
    public String getAuthority() {
        return "ROLE_" + this.name();
    }
}
