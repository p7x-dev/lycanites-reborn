package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.world.World;

abstract class AbilityMob extends PathAwareEntity {
    private static final byte START = 101;
    private int started = -100;
    protected int cooldown;

    AbilityMob(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
    }

    protected void activate(int delay) {
        cooldown = delay;
        started = age;
        getWorld().sendEntityStatus(this, START);
    }

    @Override
    public void handleStatus(byte status) {
        if (status == START) started = age;
        else super.handleStatus(status);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (cooldown > 0) cooldown--;
    }

    int abilityAge() {
        return age - started;
    }

    abstract int duration();
    abstract String animation();
}
