package com.lycanitesreborn.fabric;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;

final class CreatureSmoke {
    static void run(MinecraftClient client) {
        var items = client.getItemRenderer().getModels();
        int count = 0;
        for (var type : Registries.ENTITY_TYPE) {
            var id = Registries.ENTITY_TYPE.getId(type);
            if (!id.getNamespace().equals(LycanitesFabric.MOD_ID)) continue;
            if (type == KrakenEncounter.KRAKEN || type == KrakenEncounter.HEART) {
                new WildMesh(id.getPath() + "_reborn", false);
                continue;
            }
            var egg = SpawnEggItem.forEntity(type);
            if (egg == null || egg.getEntityType(egg.getDefaultStack()) != type ||
                items.getModel(egg) == client.getBakedModelManager().getMissingModel()) {
                throw new IllegalStateException("Invalid spawn egg for " + id);
            }
            var spec = CreatureCatalog.TYPES.get(type);
            var mesh = new WildMesh(spec == null ? id.getPath()+"_wild" : spec.model(), spec != null && !spec.custom());
            if (id.getPath().equals("cinder")) {
                for (String clip : java.util.List.of("idle", "fly", "emerge", "hurt", "attack")) {
                    int flames = animatedFlames(mesh.root, clip);
                    if (flames == 0) throw new IllegalStateException("No moving Cinder flames in " + clip);
                    LycanitesFabric.LOGGER.info("Cinder {}: {} moving flames", clip, flames);
                }
            }
            count++;
        }
        if (count != CreatureCatalog.TYPES.size()+3) throw new IllegalStateException("Incomplete creature registry");
        LycanitesFabric.LOGGER.info("Verified {} creature meshes and spawn egg models", count);
        client.scheduleStop();
    }

    private static int animatedFlames(WildMesh.Bone bone, String clip) {
        int count = 0;
        if (bone.name().startsWith("Ember") && !bone.faces().isEmpty()) {
            var tracks = bone.clips().get(clip);
            if (tracks == null) throw new IllegalStateException("Missing flame tracks for " + clip);
            for (String channel : java.util.List.of("rotation", "scale")) {
                var track = tracks.stream().filter(t -> t.channel().equals(channel)).findFirst().orElseThrow();
                var start = new org.joml.Vector3f();
                var next = new org.joml.Vector3f();
                track.sample(0, start);
                track.sample(.073f, next);
                if (!next.isFinite() || start.equals(next)) throw new IllegalStateException("Static " + bone.name());
            }
            count++;
        }
        for (var child : bone.children()) count += animatedFlames(child, clip);
        return count;
    }
}
