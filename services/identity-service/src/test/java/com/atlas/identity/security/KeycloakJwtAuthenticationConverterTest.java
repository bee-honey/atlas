package com.atlas.identity.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtAuthenticationConverterTest {
    private final KeycloakJwtAuthenticationConverter converter = new KeycloakJwtAuthenticationConverter("atlas-api");

    @Test
    void shouldMapRealmRolesAndOnlyAtlasPermissions() {
        var jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("alice-uuid")
                .claim("scope", "openid profile")
                .claim("realm_access", Map.of("roles", List.of("employee")))
                .claim("resource_access", Map.of(
                        "atlas-api", Map.of("roles", List.of("identity-read", "identity-write")),
                        "payroll-api", Map.of("roles", List.of("identity-delete"))))
                .build();
        var authentication = converter.convert(jwt);
        assertThat(authentication.getName()).isEqualTo("alice-uuid");
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_employee", "PERM_identity-read", "PERM_identity-write",
                        "SCOPE_openid", "SCOPE_profile");
    }

    @Test
    void shouldHandleMissingRoleClaims() {
        var jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("unassigned")
                .claim("scope", "openid").build();
        assertThat(converter.convert(jwt).getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("SCOPE_openid");
    }

    @Test
    void shouldIgnoreMalformedRolesAndBlankNames() {
        var jwt = Jwt.withTokenValue("test-token").header("alg", "RS256").subject("unassigned")
                .claim("realm_access", "invalid")
                .claim("resource_access", Map.of("atlas-api", Map.of("roles", List.of(42, "", "identity-read"))))
                .build();
        assertThat(converter.convert(jwt).getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactly("PERM_identity-read");
    }
}
