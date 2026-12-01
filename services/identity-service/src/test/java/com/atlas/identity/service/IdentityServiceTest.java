package com.atlas.identity.service;

import com.atlas.identity.config.IdentityProperties;
import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.model.Identity;
import com.atlas.identity.repository.InMemoryIdentityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityServiceTest {

    private IdentityService identityService;

    @BeforeEach
    void setUp() {
        identityService = new IdentityService(
                new InMemoryIdentityRepository(),
                new IdentityProperties("us", 20)
        );
    }

    @Test
    void shouldCreateIdentity() {
        CreateIdentityRequest request = new CreateIdentityRequest(
                "Alice", "Morgan", "alice@example.com"
        );

        Identity identity = identityService.createIdentity(request);

        assertNotNull(identity.fid());
        assertEquals(20, identity.fid().length());
        assertEquals("identity.us.person." + identity.fid(), identity.frn());
        assertEquals("Alice", identity.firstName());
        assertEquals("Morgan", identity.lastName());
        assertEquals("alice@example.com", identity.email());
        assertNotNull(identity.createdAt());
    }

    @Test
    void shouldRetrieveCreatedIdentity() {
        Identity created = identityService.createIdentity(
                new CreateIdentityRequest("Bob", "Smith", "bob@example.com")
        );

        Identity retrieved = identityService.getIdentity(created.fid()).orElseThrow();

        assertEquals(created, retrieved);
    }

    @Test
    void shouldReturnEmptyForUnknownIdentity() {
        assertTrue(identityService.getIdentity("unknown").isEmpty());
    }
}
