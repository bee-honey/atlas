package com.atlas.identity.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
public class CurrentUserController {
    @GetMapping("/api/v1/me")
    public Map<String, Object> currentUser(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        String username = jwt.getClaimAsString("preferred_username");
        return Map.of(
                "subject", jwt.getSubject(),
                "issuer", jwt.getIssuer().toString(),
                "username", username == null ? jwt.getSubject() : username,
                "audience", jwt.getAudience(),
                "authorities", authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority).sorted().toList());
    }
}
