package com.unknown.mod.client;

import com.unknown.mod.UnknownMod;
import com.unknown.mod.entity.EntityRelic;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

/** Temporary shared silhouette texture; a dedicated Relic skin can replace it later. */
public class RenderRelic extends RenderLiving<EntityRelic> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(UnknownMod.MODID, "textures/entity/watcher.png");

    public RenderRelic(RenderManager manager) {
        super(manager, new ModelPlayer(0.0F, false), 0.0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRelic entity) {
        return TEXTURE;
    }
}
