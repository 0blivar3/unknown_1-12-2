package com.unknown.mod.entity;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** The Relic is a silent, non-hostile observer rather than a combat mob. */
public class EntityRelic extends EntityMob {

    public EntityRelic(World worldIn) {
        super(worldIn);
        setSize(0.6F, 1.8F);
        setNoAI(true);
        setSilent(true);
        enablePersistence();
        setEntityInvulnerable(true);
    }

    @Override
    protected void initEntityAI() {
        // All movement and disappearance decisions are controlled by RelicEventHandler.
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(40.0D);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.0D);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }
}
