package com.atlas.identity.service;

import com.atlas.common.id.FidGenerator;
import com.atlas.identity.config.IdentityProperties;
import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.model.Identity;
import com.atlas.identity.repository.IdentityRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class IdentityService {

    private final IdentityRepository repository;
    private final IdentityProperties properties;

    public IdentityService(IdentityRepository repository, IdentityProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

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

    public Optional<Identity> getIdentity(String fid) {
        return repository.findByFid(fid);
    }

    public List<Identity> getAllIdentities() {
        return repository.findAll();
    }
}
