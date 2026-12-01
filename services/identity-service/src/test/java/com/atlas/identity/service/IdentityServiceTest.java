package com.atlas.identity.service;

import com.atlas.identity.config.IdentityProperties;
import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.dto.UpdateIdentityRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolationException;
import com.atlas.identity.model.Identity;
import com.atlas.identity.repository.InMemoryIdentityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityServiceTest {

    private IdentityService identityService;
    private ValidatorFactory validatorFactory;

    @BeforeEach
    void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        identityService = new IdentityService(
                new InMemoryIdentityRepository(),
                new IdentityProperties("us", 20),
                new IdentityPatch(validatorFactory.getValidator())
        );
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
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

    private Identity createAlice() {
        return identityService.createIdentity(new CreateIdentityRequest("Alice", "Morgan", "alice@example.com"));
    }

    @Test
    void shouldReplaceEditableFieldsAndPreserveMetadata() {
        Identity original = createAlice();
        Identity updated = identityService.replaceIdentity(original.fid(),
                new UpdateIdentityRequest("Alicia", "Smith", "alicia@example.com")).orElseThrow();
        assertEquals(original.fid(), updated.fid());
        assertEquals(original.frn(), updated.frn());
        assertEquals(original.createdAt(), updated.createdAt());
        assertEquals("Alicia", updated.firstName());
        assertEquals("Smith", updated.lastName());
        assertEquals("alicia@example.com", updated.email());
    }

    @Test
    void shouldPatchOnlyProvidedFields() {
        Identity original = createAlice();
        var patch = new ObjectMapper().createObjectNode().put("email", "new@example.com");
        Identity updated = identityService.patchIdentity(original.fid(), patch).orElseThrow();
        assertEquals(original.firstName(), updated.firstName());
        assertEquals(original.lastName(), updated.lastName());
        assertEquals(original.frn(), updated.frn());
        assertEquals(original.createdAt(), updated.createdAt());
        assertEquals("new@example.com", updated.email());
    }

    @Test
    void shouldRejectNullAndImmutablePatchFieldsWithoutChangingIdentity() {
        Identity original = createAlice();
        var mapper = new ObjectMapper();
        assertThrows(ConstraintViolationException.class, () -> identityService.patchIdentity(
                original.fid(), mapper.createObjectNode().putNull("email")));
        assertThrows(IllegalArgumentException.class, () -> identityService.patchIdentity(
                original.fid(), mapper.createObjectNode().put("fid", "changed")));
        assertEquals(original, identityService.getIdentity(original.fid()).orElseThrow());
    }

    @Test
    void shouldFilterSortAndPaginateWithDeterministicTies() {
        Identity alice = createAlice();
        Identity other = identityService.createIdentity(
                new CreateIdentityRequest("alice", "Other", "other@example.com"));
        identityService.createIdentity(new CreateIdentityRequest("Bob", "Smith", "bob@example.com"));
        var first = identityService.searchIdentities(null, 0, 1, "firstName,asc");
        var second = identityService.searchIdentities(null, 1, 1, "firstName,asc");
        assertEquals(3, first.totalElements());
        assertEquals(3, first.totalPages());
        assertTrue(first.hasNext());
        var expected = java.util.stream.Stream.of(alice, other)
                .sorted(java.util.Comparator.comparing(Identity::fid)).toList();
        assertEquals(expected.get(0), first.items().get(0));
        assertEquals(expected.get(1), second.items().get(0));
        var filtered = identityService.searchIdentities("ALICE@EXAMPLE.COM", 0, null, "createdAt,desc");
        assertEquals(java.util.List.of(alice), filtered.items());
        assertEquals(20, filtered.size());
        assertFalse(filtered.hasNext());
        assertTrue(identityService.searchIdentities(null, Integer.MAX_VALUE, 100, "createdAt,desc").items().isEmpty());
    }

    @Test
    void shouldRejectInvalidPaginationAndSort() {
        assertThrows(IllegalArgumentException.class, () -> identityService.searchIdentities(null, -1, 5, "createdAt,asc"));
        assertThrows(IllegalArgumentException.class, () -> identityService.searchIdentities(null, 0, 101, "createdAt,asc"));
        assertThrows(IllegalArgumentException.class, () -> identityService.searchIdentities(null, 0, 5, "email,asc"));
    }

    @Test
    void shouldDeleteIdentityAndReturnFalseOnRepeatedDelete() {
        Identity original = createAlice();
        assertTrue(identityService.deleteIdentity(original.fid()));
        assertFalse(identityService.deleteIdentity(original.fid()));
        assertTrue(identityService.getIdentity(original.fid()).isEmpty());
    }
}
