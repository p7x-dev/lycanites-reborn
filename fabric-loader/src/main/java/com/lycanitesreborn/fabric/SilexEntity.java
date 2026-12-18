package com.lycanitesreborn.fabric;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.control.AquaticMoveControl;
import net.minecraft.entity.ai.goal.SwimAroundGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SwimNavigation;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import java.util.EnumSet;
import net.minecraft.world.World;

public class SilexEntity extends WaterCreatureEntity {
    SilexEntity(EntityType<? extends WaterCreatureEntity> type, World world) {
        super(type, world);
        moveControl = new AquaticMoveControl(this, 40, 10, 0.1f, 0.5f, true);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SwimNavigation(this, world);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimAroundGoal(this, 1, 20));
        goalSelector.add(2, new FollowSilexSchool(this));
    }

    @Override
    public void travel(Vec3d input) {
        if (isTouchingWater() && isLogicalSideForUpdatingMovement()) {
            updateVelocity(getMovementSpeed(), input);
            move(MovementType.SELF, getVelocity());
            setVelocity(getVelocity().multiply(0.9));
        } else {
            super.travel(input);
        }
    }

    private static final class FollowSilexSchool extends Goal {
        private final SilexEntity silex;
        private SilexEntity leader;
        private int searchCooldown;

        FollowSilexSchool(SilexEntity silex) {
            this.silex = silex;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (--searchCooldown > 0) return false;
            searchCooldown = 30 + silex.getRandom().nextInt(30);
            leader = silex.getWorld().getEntitiesByClass(SilexEntity.class,
                silex.getBoundingBox().expand(8), other -> other != silex && other.isAlive())
                .stream().min(java.util.Comparator.comparingDouble(silex::squaredDistanceTo)).orElse(null);
            return leader != null;
        }

        @Override
        public boolean shouldContinue() {
            return leader != null && leader.isAlive() && silex.squaredDistanceTo(leader) > 4
                && silex.squaredDistanceTo(leader) < 144;
        }

        @Override
        public void start() { moveToSchool(); }

        @Override
        public void tick() {
            if (leader != null && silex.getNavigation().isIdle()) moveToSchool();
        }

        private void moveToSchool() {
            double angle = (silex.getId() * 2.3999632) % (Math.PI * 2);
            double x = leader.getX() + Math.cos(angle) * 1.8;
            double z = leader.getZ() + Math.sin(angle) * 1.8;
            BlockPos water = BlockPos.ofFloored(x, leader.getY(), z);
            for (int dy = 1; dy >= -2; dy--) {
                BlockPos candidate = water.up(dy);
                if (silex.getWorld().getFluidState(candidate).isStill()) {
                    silex.getNavigation().startMovingTo(candidate.getX()+.5, candidate.getY()+.5,
                        candidate.getZ()+.5, 1.05);
                    return;
                }
            }
            silex.getNavigation().startMovingTo(x, leader.getY(), z, 1.05);
        }
    }
}
