package com.atlas.identity.controller;

import com.atlas.common.api.PageResponse;
import com.atlas.identity.dto.CreateIdentityRequest;
import com.atlas.identity.dto.IdentityResponse;
import com.atlas.identity.dto.UpdateIdentityRequest;
import com.atlas.identity.service.IdentityService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/identities")
@Tag(name = "Identities", description = "Manage Atlas identities")
public class IdentityController {
    private final IdentityService identityService;

    public IdentityController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping
    @Operation(summary = "Create an identity", operationId = "createIdentity")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content)
    })
    public ResponseEntity<IdentityResponse> createIdentity(@Valid @RequestBody CreateIdentityRequest request) {
        var identity = identityService.createIdentity(request);
        URI location = URI.create("/api/v1/identities/" + identity.fid());
        return ResponseEntity.created(location).body(IdentityResponse.from(identity));
    }

    @GetMapping("/{fid}")
    @Operation(summary = "Retrieve an identity by FID", operationId = "getIdentity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Identity found"),
            @ApiResponse(responseCode = "404", description = "Identity not found", content = @Content)
    })
    public ResponseEntity<IdentityResponse> getIdentity(@PathVariable String fid) {
        return ResponseEntity.of(identityService.getIdentity(fid).map(IdentityResponse::from));
    }

    @GetMapping
    @Operation(summary = "Search and paginate identities", operationId = "searchIdentities")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Matching identities"),
            @ApiResponse(responseCode = "400", description = "Invalid query", content = @Content)
    })
    public PageResponse<IdentityResponse> searchIdentities(
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        var result = identityService.searchIdentities(email, page, size, sort);
        return PageResponse.of(result.items().stream().map(IdentityResponse::from).toList(),
                result.page(), result.size(), result.totalElements());
    }

    @PutMapping("/{fid}")
    @Operation(summary = "Replace editable identity fields", operationId = "replaceIdentity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Identity replaced"),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
            @ApiResponse(responseCode = "404", description = "Identity not found", content = @Content)
    })
    public ResponseEntity<IdentityResponse> replaceIdentity(
            @PathVariable String fid, @Valid @RequestBody UpdateIdentityRequest request) {
        return ResponseEntity.of(identityService.replaceIdentity(fid, request).map(IdentityResponse::from));
    }

    @PatchMapping(value = "/{fid}", consumes = "application/merge-patch+json")
    @Operation(summary = "Partially update an identity", operationId = "patchIdentity")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Identity updated"),
            @ApiResponse(responseCode = "400", description = "Invalid patch", content = @Content),
            @ApiResponse(responseCode = "404", description = "Identity not found", content = @Content)
    })
    public ResponseEntity<IdentityResponse> patchIdentity(@PathVariable String fid, @RequestBody JsonNode patch) {
        return ResponseEntity.of(identityService.patchIdentity(fid, patch).map(IdentityResponse::from));
    }

    @DeleteMapping("/{fid}")
    @Operation(summary = "Delete an identity", operationId = "deleteIdentity")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Identity deleted", content = @Content),
            @ApiResponse(responseCode = "404", description = "Identity not found", content = @Content)
    })
    public ResponseEntity<Void> deleteIdentity(@PathVariable String fid) {
        return identityService.deleteIdentity(fid)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @ExceptionHandler({IllegalArgumentException.class, ConstraintViolationException.class})
    public ResponseEntity<ProblemDetail> handleInvalidRequest(RuntimeException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Invalid identity request");
        return ResponseEntity.badRequest().body(problem);
    }
}
