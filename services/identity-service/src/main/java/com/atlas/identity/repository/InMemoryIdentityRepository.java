package com.atlas.identity.repository;

import com.atlas.identity.model.Identity;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Repository
public class InMemoryIdentityRepository implements IdentityRepository {

    private final ConcurrentMap<String, Identity> identities = new ConcurrentHashMap<>();

    @Override
    public Identity create(Identity identity) {
        Identity existing = identities.putIfAbsent(identity.fid(), identity);

        if (existing != null) {
            throw new IllegalStateException("Identity FID already exists: " + identity.fid());
        }

        return identity;
    }

    @Override
    public Optional<Identity> findByFid(String fid) {
        return Optional.ofNullable(identities.get(fid));
    }

    @Override
    public List<Identity> findAll() {
        return List.copyOf(identities.values());
    }
}
