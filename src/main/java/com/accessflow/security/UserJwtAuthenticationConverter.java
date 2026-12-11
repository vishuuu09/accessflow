package com.accessflow.security;

import com.accessflow.model.User;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Converts a signature-validated OAuth2 Resource Server {@link Jwt} into the
 * same DB-backed {@link UserDetailsImpl} principal the login flow produces, so
 * role checks ({@code hasRole}), ownership checks
 * ({@code @userSecurity.isCurrentUser}) and JPA auditing behave identically no
 * matter how the request was authenticated.
 *
 * <p>Rejections throw {@link org.springframework.security.core.AuthenticationException}
 * subclasses so the resource server's entry point translates them into a 401
 * response; any other exception would surface as a 500.</p>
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
            throw new BadCredentialsException("JWT is missing a subject claim");
        }

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            // Unknown user: reject so Spring Security returns 401 instead of
            // trusting claims from a token whose owner no longer exists.
            log.warn("JWT subject {} not found in database", email);
            throw new BadCredentialsException("Unknown user: " + email);
        }

        User user = userOpt.get();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new DisabledException("Deactivated user: " + email);
        }

        UserDetailsImpl principal = new UserDetailsImpl(user);
        return new UsernamePasswordAuthenticationToken(
                principal, jwt, principal.getAuthorities());
    }
}
