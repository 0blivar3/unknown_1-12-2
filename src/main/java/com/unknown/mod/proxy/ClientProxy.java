package com.unknown.mod.proxy;

import com.unknown.mod.client.RenderMaskedGirl;
import com.unknown.mod.client.RenderRelic;
import com.unknown.mod.client.RenderWatcher;
import com.unknown.mod.entity.EntityMaskedGirl;
import com.unknown.mod.entity.EntityRelic;
import com.unknown.mod.entity.EntityWatcher;

import net.minecraftforge.fml.client.registry.RenderingRegistry;

public class ClientProxy extends CommonProxy {

    @Override
    public void registerRenderers() {
        RenderingRegistry.registerEntityRenderingHandler(
                EntityWatcher.class,
                RenderWatcher::new
        );

        RenderingRegistry.registerEntityRenderingHandler(
                EntityRelic.class,
                RenderRelic::new
        );

        RenderingRegistry.registerEntityRenderingHandler(
                EntityMaskedGirl.class,
                RenderMaskedGirl::new
        );
    }
}
