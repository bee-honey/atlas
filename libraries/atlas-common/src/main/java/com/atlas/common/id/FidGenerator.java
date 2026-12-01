package com.atlas.common.id;

import java.security.SecureRandom;

public final class FidGenerator {

    private static final String ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    private static final int FID_LENGTH = 20;

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private FidGenerator() {
    }

    public static String generate() {

        StringBuilder fid = new StringBuilder(FID_LENGTH);

        for (int i = 0; i < FID_LENGTH; i++) {
            int index = RANDOM.nextInt(ALPHABET.length());

            fid.append(ALPHABET.charAt(index));
        }

        return fid.toString();
    }
}
