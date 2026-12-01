package com.atlas.identity.repository;

import com.atlas.identity.model.Identity;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

public interface IdentityRepository {

    Identity create(Identity identity);

    Optional<Identity> findByFid(String fid);

    List<Identity> findAll();

    Optional<Identity> update(String fid, UnaryOperator<Identity> updater);

    boolean delete(String fid);
}
