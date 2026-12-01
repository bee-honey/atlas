package com.atlas.identity.dto;

import com.atlas.identity.model.Identity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(description = "Atlas identity representation")
public record IdentityResponse(
        @Schema(description = "Unique 20-character identity FID", example = "a7K9mP2xR5tL8nQ3vB6z")
        String fid,
        @Schema(description = "Fully qualified resource name", example = "identity.us.person.a7K9mP2xR5tL8nQ3vB6z")
        String frn,
        String firstName,
        String lastName,
        @Schema(example = "alice@example.com") String email,
        Instant createdAt
) {
    public static IdentityResponse from(Identity identity) {
        return new IdentityResponse(identity.fid(), identity.frn(), identity.firstName(),
                identity.lastName(), identity.email(), identity.createdAt());
    }
}
