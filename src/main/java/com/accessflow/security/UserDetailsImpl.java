package com.accessflow.security;

import com.accessflow.model.Role;
import com.accessflow.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.List;

public class UserDetailsImpl implements UserDetails {

    private final User user;

    public UserDetailsImpl(User user) {
        this.user = user;
    }

    public User getUser() {
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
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
        return user.getIsActive();
    }

    /**
     * Builds a {@link UserDetailsImpl} from a validated OAuth2 Resource Server
     * JWT. The token must carry a "userId" claim matching an existing user;
     * the returned principal is <em>not</em> persisted back to the database.
     */
    public static UserDetailsImpl fromJwt(Jwt jwt) {
        Long userId = jwt.getClaim("userId");
        if (userId == null) {
            throw new IllegalArgumentException("JWT is missing required 'userId' claim");
        }
        User user = new User();
        user.setId(userId);
        String role = jwt.getClaim("role");
        if (role != null) {
            user.setRole(Role.valueOf(role));
        }
        user.setEmail(jwt.getSubject());
        return new UserDetailsImpl(user);
    }
}