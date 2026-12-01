package com.atlas.identity.controller;

import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.model.Identity;
import com.atlas.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/identities")
public class IdentityController {

    private final IdentityService identityService;

    public IdentityController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping
    public ResponseEntity<Identity> createIdentity(@Valid @RequestBody CreateIdentityRequest request) {
        Identity identity = identityService.createIdentity(request);
        URI location = URI.create("/api/v1/identities/" + identity.fid());

        return ResponseEntity.created(location).body(identity);
    }

    @GetMapping("/{fid}")
    public ResponseEntity<Identity> getIdentity(@PathVariable String fid) {
        return ResponseEntity.of(identityService.getIdentity(fid));
    }

    @GetMapping
    public List<Identity> getAllIdentities() {
        return identityService.getAllIdentities();
    }
}
