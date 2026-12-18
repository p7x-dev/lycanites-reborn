package com.lycanitesreborn.fabric;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Motion for converted OBJ rigs until a dedicated Blockbench clip replaces it. */
final class LegacyPose {
    private float stride, speed, age, yaw, pitch, attack;
    private boolean flying, swimming;

    void update(float stride, float speed, float age, float yaw, float pitch, float swing, String motion) {
        this.stride = stride;
        this.speed = Math.min(1, speed);
        this.age = age;
        this.yaw = MathHelper.clamp(yaw, -45, 45);
        this.pitch = MathHelper.clamp(pitch, -30, 30);
        attack = MathHelper.sin(swing * MathHelper.PI);
        flying = motion.equals("air");
        swimming = motion.equals("water");
    }

    void apply(MatrixStack matrices, String part) {
        float side = part.contains("left") ? -1 : 1;
        float phase = age * .12f;
        float gait = MathHelper.sin(stride * .67f) * speed * side;
        if (part.equals("root")) {
            matrices.translate(0, MathHelper.sin(phase) * (flying ? 1.4f : .23f), -attack * 1.2f);
            if (swimming) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.sin(phase*2)*6));
        } else if (part.equals("head")) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-pitch - 12*attack));
        } else if (part.contains("mouth") || part.equals("jaw")) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-24*attack));
        } else if (part.contains("wing") || (part.startsWith("arm") && flying && part.endsWith("01"))) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * MathHelper.sin(age*.42f) * 28));
        } else if (part.contains("leg")) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(gait * (part.contains("back") ? -26 : 26)));
        } else if (part.contains("arm")) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-gait*22 + attack*44 + MathHelper.sin(phase)*3));
        } else if (part.startsWith("tail") || part.contains("tentacle") || part.contains("vine")) {
            float wave = MathHelper.sin(phase * (swimming ? 2 : 1) + (part.hashCode() & 7)*.5f);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(wave * (swimming ? 16 : 7)));
        }
    }
}
