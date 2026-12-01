package com.atlas.identity;

import com.atlas.common.AtlasInfo;
import com.atlas.common.id.FidGenerator;

public class IdentityServiceApplication {

    public static void main(String[] args) {
        System.out.println(
            AtlasInfo.platformName() + " Identity Service"
        );

        String fid = FidGenerator.generate();
        String frn = "identity.us.person." + fid;

        System.out.println("Generated FID: " + fid);
        System.out.println("Generated FRN: " + frn);
    }
}
