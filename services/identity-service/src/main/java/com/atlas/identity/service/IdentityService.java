package com.atlas.identity.service;

import com.atlas.common.id.FidGenerator;
import com.atlas.common.api.PageResponse;
import com.atlas.identity.dto.UpdateIdentityRequest;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Comparator;
import com.atlas.identity.config.IdentityProperties;
import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.model.Identity;
import com.atlas.identity.repository.IdentityRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class IdentityService {

    private final IdentityRepository repository;
    private final IdentityProperties properties;

    private final IdentityPatch identityPatch;

    public IdentityService(IdentityRepository repository, IdentityProperties properties,
                           IdentityPatch identityPatch) {
        this.repository = repository;
        this.properties = properties;
        this.identityPatch = identityPatch;
    }

    @PreAuthorize("hasAuthority('PERM_identity-write')")
    public Identity createIdentity(CreateIdentityRequest request) {
        String fid = FidGenerator.generate();
        String frn = "identity." + properties.namespace() + ".person." + fid;

        Identity identity = new Identity(
                fid,
                frn,
                request.firstName(),
                request.lastName(),
                request.email(),
                Instant.now()
        );

        return repository.create(identity);
    }

    @PreAuthorize("hasAuthority('PERM_identity-read')")
    public Optional<Identity> getIdentity(String fid) {
        return repository.findByFid(fid);
    }

    @PreAuthorize("hasAuthority('PERM_identity-write')")
    public Optional<Identity> replaceIdentity(String fid, UpdateIdentityRequest request) {
        return repository.update(fid, existing -> new Identity(
                existing.fid(), existing.frn(), request.firstName(), request.lastName(),
                request.email(), existing.createdAt()));
    }

    @PreAuthorize("hasAuthority('PERM_identity-write')")
    public Optional<Identity> patchIdentity(String fid, JsonNode patch) {
        return repository.update(fid, existing -> identityPatch.apply(existing, patch));
    }

    @PreAuthorize("hasAuthority('PERM_identity-delete')")
    public boolean deleteIdentity(String fid) {
        return repository.delete(fid);
    }

    @PreAuthorize("hasAuthority('PERM_identity-read')")
    public PageResponse<Identity> searchIdentities(String email, int page,
                                                  Integer requestedSize, String sort) {
        int size = requestedSize == null ? properties.defaultPageSize() : requestedSize;
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be 1-100");
        }
        Comparator<Identity> comparator = switch (sort) {
            case "createdAt,asc" -> Comparator.comparing(Identity::createdAt);
            case "createdAt,desc" -> Comparator.comparing(Identity::createdAt).reversed();
            case "firstName,asc" -> Comparator.comparing(Identity::firstName, String.CASE_INSENSITIVE_ORDER);
            case "firstName,desc" -> Comparator.comparing(Identity::firstName, String.CASE_INSENSITIVE_ORDER).reversed();
            default -> throw new IllegalArgumentException("Unsupported sort: " + sort);
        };
        comparator = comparator.thenComparing(Identity::fid);
        List<Identity> matches = repository.findAll().stream()
                .filter(identity -> email == null || identity.email().equalsIgnoreCase(email))
                .sorted(comparator)
                .toList();
        long offset = (long) page * size;
        List<Identity> items = matches.stream().skip(offset).limit(size).toList();
        return PageResponse.of(items, page, size, matches.size());
    }
}
