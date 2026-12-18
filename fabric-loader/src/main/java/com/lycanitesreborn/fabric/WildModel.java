package com.lycanitesreborn.fabric;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

final class WildModel<T extends MobEntity> extends EntityModel<T> {
    private WildMesh mesh;
    private final String model;
    private final boolean legacy;
    private final LegacyPose pose = new LegacyPose();
    private final String movement;
    private final int height;
    private final Vector3f sample = new Vector3f();
    private float scale, seconds, lift, bank;
    private String clip;
    private float orbScale, tendrilThrust;
    private float animationTime;

    WildModel(String name, String movement, int height, boolean legacy) {
        this.model = name;
        this.legacy = legacy;
        this.movement = movement;
        this.height = height;
    }

    @Override
    public void setAngles(T mob, float stride, float speed, float age, float yaw, float pitch) {
        if (mesh == null) mesh = new WildMesh(model, legacy);
        animationTime = age;
        scale = mob.getHeight() / height;
        lift = bank = 0;
        tendrilThrust = model.equals("naxiris_reborn") ? NaxirisFlight.thrust(mob, age) : 0;
        if (legacy && mesh.durations.isEmpty()) {
            travelPose(stride, speed, age);
            pose.update(stride, speed, age, yaw, pitch, handSwingProgress, movement);
            return;
        }
        float elapsed = age / 20f;
        orbScale = 1;
        if (mob instanceof CinderEntity cinder && cinder.abilityAge() >= CinderEntity.RELEASE) {
            orbScale = Math.clamp((cinder.abilityAge() + age - mob.age - CinderEntity.RECHARGE) / 10f, 0f, 1f);
        }
        if (mob instanceof AbilityMob user && user.abilityAge() < user.duration()) {
            clip = user.animation();
            seconds = (user.abilityAge() + age - mob.age) / user.duration() * mesh.durations.get(clip);
        } else if (model.equals("morock_reborn") || model.equals("void_morock")) {
            // These meshes use the original flap/fold clips instead of generic idle/attack names.
            // Choosing a missing generic clip made renderer duration lookups return null and crash.
            clip = mob.isOnGround() && mesh.durations.containsKey("fold") ? "fold"
                : mesh.durations.containsKey("flap") ? "flap" : mesh.durations.keySet().stream().findFirst().orElse("");
            if (clip.isEmpty()) return;
            if (clip.equals("idle")) travelPose(stride, speed, age);
            seconds = elapsed % mesh.durations.get(clip);
        } else if ((model.equals("void_aegis") || model.equals("aegis_reborn"))) {
            if (mob.hurtTime > 0 && mesh.durations.containsKey("hurt")) {
                clip = "hurt";
                seconds = (mob.maxHurtTime - mob.hurtTime + age - mob.age) / mob.maxHurtTime * mesh.durations.get(clip);
            } else if (handSwingProgress > 0 && mesh.durations.containsKey("strike")) {
                clip = "strike";
                seconds = handSwingProgress * mesh.durations.get(clip);
            } else if (mesh.durations.containsKey("emerge") && elapsed < mesh.durations.get("emerge")) {
                clip = "emerge";
                seconds = elapsed;
            } else {
                clip = mesh.durations.containsKey("guard") ? "guard" : mesh.durations.keySet().stream().findFirst().orElse("");
                if (clip.isEmpty()) return;
                travelPose(stride, speed, age);
                seconds = elapsed % mesh.durations.get(clip);
            }
        } else if (model.equals("spriggan_royal_glow")) {
            clip = handSwingProgress > 0 ? "cast" : elapsed < mesh.durations.get("emerge") ? "emerge" : "hover";
            seconds = handSwingProgress > 0 ? handSwingProgress * mesh.durations.get(clip) : elapsed % mesh.durations.get(clip);
        } else if (model.equals("kraken_reborn")) {
            if (mob.hurtTime > 0 && mesh.durations.containsKey("hurt")) {
                clip = "hurt";
                seconds = (mob.maxHurtTime - mob.hurtTime + age - mob.age) / mob.maxHurtTime * mesh.durations.get(clip);
            } else if (elapsed < mesh.durations.getOrDefault("emerge", 0f)) {
                clip = "emerge";
                seconds = elapsed;
            } else {
                // The Kraken is anchored in place, so velocity based clip selection never
                // chose its swim animation. Its tentacles still need to move while it waits.
                clip = mesh.durations.containsKey("swim") ? "swim" : "idle";
                seconds = elapsed % mesh.durations.getOrDefault(clip, 1f);
            }
        } else if (mob.hurtTime > 0 && mesh.durations.containsKey("hurt")) {
            clip = "hurt";
            seconds = (mob.maxHurtTime - mob.hurtTime + age - mob.age) / mob.maxHurtTime * mesh.durations.get(clip);
        } else if (handSwingProgress > 0 && mesh.durations.containsKey("attack")) {
            clip = "attack";
            seconds = handSwingProgress * mesh.durations.get(clip);
        } else if (mesh.durations.containsKey("emerge") && elapsed < mesh.durations.get("emerge")) {
            clip = "emerge";
            seconds = elapsed;
        } else {
            boolean amphibious = switch (model) {
                case "lacedon_reborn", "ningen_reborn", "stryder_reborn" -> true;
                default -> false;
            };
            String preferred = amphibious && mob.isSubmergedInWater()
                ? (speed > .025f ? "swim" : "drift")
                : model.equals("ika_reborn") && mob.isOnGround() && !mob.isTouchingWater()
                ? (speed > .025f ? "walk" : "idle")
                : (model.equals("magma_silex") || model.equals("cephignis_reborn")) && mob.isInLava() ? (speed > 0.025f ? "swim" : "drift")
                : mesh.durations.containsKey("jump") && !mob.isOnGround() && !mob.isTouchingWater() ? "jump"
                : mesh.durations.containsKey("fly") && !mob.isOnGround() ? "fly"
                : speed > 0.025f && mesh.durations.containsKey(movement) ? movement : "idle";
            clip = mesh.durations.containsKey(preferred) ? preferred
                : mesh.durations.containsKey("idle") ? "idle"
                : mesh.durations.keySet().stream().findFirst().orElse("");
            if (clip.isEmpty()) return;
            if (clip.equals("idle")) travelPose(stride, speed, age);
            seconds = (elapsed + (mob.getId() & 31) * 0.13f) % mesh.durations.get(clip);
        }
    }

    private void travelPose(float stride, float speed, float age) {
        float amount = Math.min(1f, speed * 2f);
        boolean swim = movement.equals("water") || movement.equals("swim");
        boolean fly = movement.equals("air") || movement.equals("fly");
        float wave = (float)Math.sin(fly ? age * .28 : stride * .666);
        lift = height * amount * (fly ? .035f * wave : swim ? 0 : .022f * wave * wave);
        bank = amount * wave * (swim ? 7 : fly ? 4 : 1.6f);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer out, int light, int overlay, int color) {
        matrices.push();
        // LivingEntityRenderer anchors feet at 24 pixels and uses a downward Y axis.
        matrices.translate(0, 1.5f, 0);
        matrices.scale(scale, -scale, scale);
        if (model.equals("kraken_reborn")) matrices.translate(0, KrakenMaw.SUBMERGED - KrakenMaw.WATERLINE, 0);
        matrices.translate(0, lift, 0);
        if (bank != 0) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(bank));
        draw(mesh.root, matrices, out, light, overlay, color);
        matrices.pop();
    }

    private void draw(WildMesh.Bone bone, MatrixStack matrices, VertexConsumer out, int light, int overlay, int color) {
        boolean orb = bone.name().equals("CinderOrb");
        if (orb && orbScale == 0) return;
        matrices.push();
        var pivot = bone.pivot();
        matrices.translate(pivot.x, pivot.y, pivot.z);
        if (orb) matrices.scale(orbScale, orbScale, orbScale);
        if (legacy && mesh.durations.isEmpty()) pose.apply(matrices, bone.name());
        var tracks = bone.clips().get(clip);
        if (tracks != null) {
            for (var track : tracks) {
                track.sample(seconds, sample);
                switch (track.channel()) {
                    case "position" -> matrices.translate(sample.x, sample.y, sample.z);
                    case "rotation" -> {
                        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sample.z));
                        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(sample.y));
                        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sample.x));
                    }
                    case "scale" -> matrices.scale(sample.x, sample.y, sample.z);
                }
            }
        }
        if (model.equals("kraken_reborn") && bone.name().startsWith("Arm ")) {
            // Layer a slow, visible current-like wave over the authored motion. The phase
            // varies by segment so neighboring tentacle sections do not swing in sync.
            float phase = animationTime * .105f + (bone.name().hashCode() & 255) * .035f;
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(MathHelper.sin(phase) * 5.5f));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(MathHelper.sin(phase * .73f + 1.2f) * 4.5f));
        }
        if (tendrilThrust > 0 && "fly".equals(clip) && bone.name().startsWith("Tendril_")) {
            int side = bone.name().startsWith("Tendril_-") ? -1 : 1;
            float sweep = bone.name().endsWith("_0") ? -17f : 3f;
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * sweep * tendrilThrust));
        }
        var matrix = matrices.peek();
        for (var face : bone.faces()) {
            int brightness = face.glowing() ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
            var normal = matrix.transformNormal(face.normal(), sample);
            // Reverse winding after Y reflection.
            for (int i = 3; i >= 0; i--) {
                var v = face.corners()[i];
                out.vertex(matrix, v.point()).color(color).texture(v.u(), v.v())
                    .overlay(overlay).light(brightness).normal(normal.x, normal.y, normal.z);
            }
        }
        for (var child : bone.children()) draw(child, matrices, out, light, overlay, color);
        matrices.pop();
    }
}
