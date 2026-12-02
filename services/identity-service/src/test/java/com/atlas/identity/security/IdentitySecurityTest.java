package com.atlas.identity.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IdentitySecurityTest {
    private static final String ISSUER = "http://localhost/test-realm";
    private static final RSAKey KEY;
    private static final HttpServer JWKS;
    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            JWKS = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            JWKS.createContext("/jwks", exchange -> {
                byte[] body = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (var output = exchange.getResponseBody()) { output.write(body); }
            });
            JWKS.start();
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> ISSUER);
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/jwks");
        registry.add("spring.security.oauth2.resourceserver.jwt.audiences[0]", () -> "atlas-api");
    }

    @AfterAll
    static void stopJwks() { JWKS.stop(0); }

    @Autowired TestRestTemplate http;

    private String token(String audience, String issuer, Instant expiry, String client, String... roles) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(issuer).subject("test-subject")
                .audience(audience).expirationTime(Date.from(expiry))
                .issueTime(Date.from(Instant.now().minusSeconds(30)))
                .claim("preferred_username", "synthetic-user")
                .claim("scope", "openid")
                .claim("realm_access", Map.of("roles", List.of("employee")))
                .claim("resource_access", Map.of(client, Map.of("roles", List.of(roles)))).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(KEY));
        return jwt.serialize();
    }

    private String token(String... roles) throws Exception {
        return token("atlas-api", ISSUER, Instant.now().plusSeconds(300), "atlas-api", roles);
    }

    private ResponseEntity<String> request(HttpMethod method, String path, String token, String body) {
        var headers = new HttpHeaders();
        if (token != null) headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return http.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }

    @Test
    void shouldRejectMissingTokenAndInvalidAudienceIssuerOrExpiry() throws Exception {
        assertThat(request(HttpMethod.GET, "/api/v1/identities", null, null).getStatusCode().value()).isEqualTo(401);
        for (String jwt : List.of(
                token("payroll-api", ISSUER, Instant.now().plusSeconds(300), "atlas-api", "identity-read"),
                token("atlas-web", ISSUER, Instant.now().plusSeconds(300), "atlas-api", "identity-read"),
                token("atlas-api", "http://untrusted", Instant.now().plusSeconds(300), "atlas-api", "identity-read"),
                token("atlas-api", ISSUER, Instant.now().minusSeconds(300), "atlas-api", "identity-read"))) {
            assertThat(request(HttpMethod.GET, "/api/v1/identities", jwt, null).getStatusCode().value()).isEqualTo(401);
        }
    }

    @Test
    void shouldRejectAnUntrustedSigningKey() throws Exception {
        var original = SignedJWT.parse(token("identity-read"));
        var signed = new SignedJWT(original.getHeader(), original.getJWTClaimsSet());
        signed.sign(new RSASSASigner(new RSAKeyGenerator(2048).generate()));
        assertThat(request(HttpMethod.GET, "/api/v1/identities", signed.serialize(), null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void shouldEnforceReadWriteAndDeletePermissions() throws Exception {
        String alice = token("identity-read", "identity-write");
        String david = token("identity-read");
        String admin = token("identity-read", "identity-write", "identity-delete");
        String body = "{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\"test@example.com\"}";
        assertThat(request(HttpMethod.GET, "/api/v1/identities", david, null).getStatusCode().value()).isEqualTo(200);
        assertThat(request(HttpMethod.POST, "/api/v1/identities", david, body).getStatusCode().value()).isEqualTo(403);
        var created = request(HttpMethod.POST, "/api/v1/identities", alice, body);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        String path = created.getHeaders().getLocation().toString();
        assertThat(request(HttpMethod.DELETE, path, alice, null).getStatusCode().value()).isEqualTo(403);
        assertThat(request(HttpMethod.DELETE, path, admin, null).getStatusCode().value()).isEqualTo(204);
        assertThat(request(HttpMethod.GET, path, david, null).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void shouldIgnoreOtherClientPermissionsAndExposeCurrentAuthorities() throws Exception {
        String payroll = token("atlas-api", ISSUER, Instant.now().plusSeconds(300), "payroll-api", "identity-read");
        assertThat(request(HttpMethod.GET, "/api/v1/identities", payroll, null).getStatusCode().value()).isEqualTo(403);
        var me = request(HttpMethod.GET, "/api/v1/me", token("identity-read"), null);
        assertThat(me.getStatusCode().value()).isEqualTo(200);
        assertThat(me.getBody()).contains("test-subject", "PERM_identity-read", "ROLE_employee", "SCOPE_openid");
    }

    @Test
    void shouldDocumentBearerAuthenticationAndCurrentUserEndpoint() throws Exception {
        var response = request(HttpMethod.GET, "/v3/api-docs.yaml", token("identity-read"), null);
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).contains("bearerAuth:", "scheme: bearer", "/api/v1/me:");
        var output = java.nio.file.Path.of("build/openapi/identity-service.yaml");
        java.nio.file.Files.createDirectories(output.getParent());
        java.nio.file.Files.writeString(output, response.getBody());
    }
}
