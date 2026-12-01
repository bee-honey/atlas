package com.atlas.identity.repository;

import com.atlas.identity.model.Identity;

import java.util.List;
import java.util.Optional;

public interface IdentityRepository {

    Identity create(Identity identity);

    Optional<Identity> findByFid(String fid);

    List<Identity> findAll();
}
