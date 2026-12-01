package com.atlas.identity.model;

import java.time.Instant;

public record Identity(
        String fid,
        String frn,
        String firstName,
        String lastName,
        String email,
        Instant createdAt
) {
}
