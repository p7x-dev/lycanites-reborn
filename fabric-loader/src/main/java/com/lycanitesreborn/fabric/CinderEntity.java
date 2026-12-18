package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

final class CinderEntity extends AbilityMob {
    static final int RELEASE = 10;
    static final int RECHARGE = 48;

    CinderEntity(EntityType<? extends CinderEntity> type, World world) {
        super(type, world);
        moveControl = new FlightMoveControl(this, 20, true);
        setNoGravity(true);
    }

    @Override int duration() { return 17; }
    @Override String animation() { return "attack"; }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new BirdNavigation(this, world);
    }

    @Override
    protected void initGoals() {
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        goalSelector.add(5, new FlyGoal(this, 1));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        var target = getTarget();
        if (target == null || !target.isAlive()) return;
        getLookControl().lookAt(target, 40, 40);
        if (squaredDistanceTo(target) > 16 * 16 || !canSee(target)) {
            if (age % 10 == 0) getNavigation().startMovingTo(target, 1);
            return;
        }
        getNavigation().stop();
        lookAtEntity(target, 40, 40);
        setBodyYaw(getHeadYaw());
        if (cooldown == 0) {
            activate(60);
            playSound(SoundEvents.ENTITY_BLAZE_AMBIENT, .6f, 1.4f);
        }
        if (abilityAge() != RELEASE) return;
        var origin = getPos().add(0, getHeight() * .5, 0);
        var aim = target.getBoundingBox().getCenter().subtract(origin).normalize();
        var ball = new SmallFireballEntity(getWorld(), this, aim);
        ball.setPosition(origin.add(aim.multiply(.4)));
        getWorld().spawnEntity(ball);
        playSound(SoundEvents.ENTITY_BLAZE_SHOOT, 1, 1);
    }
}
