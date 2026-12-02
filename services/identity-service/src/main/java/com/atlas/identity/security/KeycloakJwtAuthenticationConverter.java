package com.atlas.identity.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final String clientId;
    private final JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

    public KeycloakJwtAuthenticationConverter(String clientId) {
        this.clientId = clientId;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>(scopeConverter.convert(jwt));
        if (jwt.getClaims().get("realm_access") instanceof Map<?, ?> realmAccess) {
            addRoles(authorities, realmAccess, "ROLE_");
        }
        if (jwt.getClaims().get("resource_access") instanceof Map<?, ?> resourceAccess
                && resourceAccess.get(clientId) instanceof Map<?, ?> clientAccess) {
            addRoles(authorities, clientAccess, "PERM_");
        }
        return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    }

    private void addRoles(Set<GrantedAuthority> authorities, Map<?, ?> access, String prefix) {
        if (access.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                if (role instanceof String name && !name.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(prefix + name));
                }
            }
        }
    }
}
