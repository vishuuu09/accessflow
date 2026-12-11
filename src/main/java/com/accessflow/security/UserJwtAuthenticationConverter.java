package com.accessflow.security;

import com.accessflow.model.User;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Converts a signature-validated OAuth2 Resource Server {@link Jwt} into the
 * same DB-backed {@link UserDetailsImpl} principal the login flow produces, so
 * role checks ({@code hasRole}), ownership checks
 * ({@code @userSecurity.isCurrentUser}) and JPA auditing behave identically no
 * matter how the request was authenticated.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class UserJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String email = jwt.getSubject();
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("JWT is missing a subject claim");
        }

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            // Unknown user: reject so Spring Security returns 401 instead of
            // trusting claims from a token whose owner no longer exists.
            log.warn("JWT subject {} not found in database", email);
            throw new IllegalStateException("Unknown user: " + email);
        }

        User user = userOpt.get();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new IllegalStateException("Deactivated user: " + email);
        }

        UserDetailsImpl principal = new UserDetailsImpl(user);
        return new UsernamePasswordAuthenticationToken(
                principal, jwt, principal.getAuthorities());
    }

    @SuppressWarnings("unused")
    private static List<GrantedAuthority> authoritiesFrom(Jwt jwt) {
        String role = jwt.getClaim("role");
        return role == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
