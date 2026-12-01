package com.atlas.common.id;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FidGeneratorTest {

    @Test
    void shouldGenerateTwentyCharacterFid() {
        String fid = FidGenerator.generate();

        assertEquals(20, fid.length());
    }

    @Test
    void shouldGenerateAlphanumericFid() {
        String fid = FidGenerator.generate();

        assertTrue(fid.matches("[a-zA-Z0-9]{20}"));
    }

    @Test
    void shouldNotObserveCollisionsInSample() {
        Set<String> generatedIds = new HashSet<>();

        for (int i = 0; i < 10_000; i++) {
            String fid = FidGenerator.generate();

            assertTrue(generatedIds.add(fid), "Duplicate FID generated: " + fid);
        }

        assertEquals(10_000, generatedIds.size());
    }
}
