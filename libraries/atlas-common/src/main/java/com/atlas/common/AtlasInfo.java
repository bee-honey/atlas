package com.atlas.common;

public final class AtlasInfo {

    public static final String PLATFORM_NAME = "Atlas";

    private AtlasInfo() {
    }

    public static String platformName() {
        return PLATFORM_NAME;
    }
}
