package com.lycanitesreborn.fabric;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public final class LycaniteModel<T extends Entity> extends EntityModel<T> {
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public LycaniteModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        body = root.getChild("body");
        leftArm = root.getChild("left_arm");
        rightArm = root.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    public static TexturedModelData getTexturedModelData(boolean grue) {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        float width = grue ? 7.0f : 6.0f;
        root.addChild("head", ModelPartBuilder.create().uv(0, 0)
            .cuboid(-width / 2.0f, -8.0f, -4.0f, width, 8.0f, 8.0f)
            .uv(0, 16).cuboid(-1.0f, -11.0f, -1.0f, 2.0f, 3.0f, 2.0f),
            ModelTransform.pivot(0.0f, 0.0f, 0.0f));
        root.addChild("body", ModelPartBuilder.create().uv(24, 0)
            .cuboid(-4.0f, 0.0f, -2.5f, 8.0f, 10.0f, 5.0f)
            .uv(24, 16).cuboid(-5.0f, 2.0f, -3.0f, 10.0f, 2.0f, 6.0f),
            ModelTransform.pivot(0.0f, 0.0f, 0.0f));
        root.addChild("left_arm", ModelPartBuilder.create().uv(48, 0)
            .cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 10.0f, 3.0f),
            ModelTransform.pivot(5.0f, 1.0f, 0.0f));
        root.addChild("right_arm", ModelPartBuilder.create().uv(48, 14)
            .cuboid(-1.5f, 0.0f, -1.5f, 3.0f, 10.0f, 3.0f),
            ModelTransform.pivot(-5.0f, 1.0f, 0.0f));
        root.addChild("left_leg", ModelPartBuilder.create().uv(36, 24)
            .cuboid(-1.75f, 0.0f, -1.75f, 3.5f, 10.0f, 3.5f),
            ModelTransform.pivot(2.0f, 10.0f, 0.0f));
        root.addChild("right_leg", ModelPartBuilder.create().uv(50, 24)
            .cuboid(-1.75f, 0.0f, -1.75f, 3.5f, 10.0f, 3.5f),
            ModelTransform.pivot(-2.0f, 10.0f, 0.0f));
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(T entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        head.yaw = headYaw * (MathHelper.PI / 180.0f);
        head.pitch = headPitch * (MathHelper.PI / 180.0f);
        leftArm.pitch = MathHelper.cos(limbAngle * 0.6662f + MathHelper.PI) * 1.4f * limbDistance;
        rightArm.pitch = MathHelper.cos(limbAngle * 0.6662f) * 1.4f * limbDistance;
        leftLeg.pitch = MathHelper.cos(limbAngle * 0.6662f) * 1.4f * limbDistance;
        rightLeg.pitch = MathHelper.cos(limbAngle * 0.6662f + MathHelper.PI) * 1.4f * limbDistance;
        body.yaw = MathHelper.sin(animationProgress * 0.08f) * 0.03f;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
        root.render(matrices, vertices, light, overlay, color);
    }
}
