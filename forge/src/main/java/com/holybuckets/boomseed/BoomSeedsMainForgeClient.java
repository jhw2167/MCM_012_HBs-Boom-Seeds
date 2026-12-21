package com.holybuckets.boomseed;

import com.holybuckets.boomseed.client.CommonClassClient;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BoomSeedsMainForgeClient {


    public static void clientInitializeForge() {
        CommonClassClient.initClient();
    }

}
