package com.lycanitesreborn.fabric;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;

final class WildMesh {
    record Vertex(Vector3f point, float u, float v) {}
    record Face(Vertex[] corners, Vector3f normal, boolean glowing) {}
    record Bone(String name, Vector3f pivot, List<Face> faces, List<Bone> children, Map<String,List<Track>> clips) {}
    record Key(float time, Vector3f value) {}
    record Track(String channel, List<Key> keys) {
        void sample(float time, Vector3f result) {
            Key previous = keys.getFirst();
            for (int i = 1; i < keys.size(); i++) {
                Key next = keys.get(i);
                if (time <= next.time) {
                    float t = Math.max(0, time - previous.time) / (next.time - previous.time);
                    result.set(previous.value).lerp(next.value, t);
                    return;
                }
                previous = next;
            }
            result.set(previous.value);
        }
    }

    private final Map<String,JsonObject> elements = new HashMap<>();
    private final Map<String,Bone> bones = new HashMap<>();
    final Map<String,Float> durations = new HashMap<>();
    final Bone root;
    private final float width, height;

    WildMesh(String name, boolean legacy) {
        Identifier id = Identifier.of(LycanitesFabric.MOD_ID, legacy ? "creature_meshes/" + name + ".json" : "models/wild/" + name + ".bbmodel");
        try (var reader = MinecraftClient.getInstance().getResourceManager().openAsReader(id)) {
            JsonObject data = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject resolution = data.getAsJsonObject("resolution");
            width = resolution.get("width").getAsFloat();
            height = resolution.get("height").getAsFloat();
            for (var element : data.getAsJsonArray("elements")) {
                var mesh = element.getAsJsonObject();
                elements.put(mesh.get("uuid").getAsString(), mesh);
            }
            root = bake(data.getAsJsonArray("outliner").get(0).getAsJsonObject(), new Vector3f());
            elements.clear();
            for (var clip : data.getAsJsonArray("animations")) readClip(clip.getAsJsonObject());
        } catch (IOException e) {
            throw new UncheckedIOException(id.toString(), e);
        }
    }

    private void readClip(JsonObject clip) {
        String name = clip.get("name").getAsString();
        name = name.substring(name.lastIndexOf('.') + 1);
        durations.put(name, clip.get("length").getAsFloat());
        for (var animator : clip.getAsJsonObject("animators").entrySet()) {
            var tracks = new HashMap<String,List<Key>>();
            for (var frame : animator.getValue().getAsJsonObject().getAsJsonArray("keyframes")) {
                var key = frame.getAsJsonObject();
                var point = key.getAsJsonArray("data_points").get(0).getAsJsonObject();
                var value = new Vector3f(point.get("x").getAsFloat(), point.get("y").getAsFloat(), point.get("z").getAsFloat());
                tracks.computeIfAbsent(key.get("channel").getAsString(), k -> new ArrayList<>())
                    .add(new Key(key.get("time").getAsFloat(), value));
            }
            List<Track> list = new ArrayList<>();
            tracks.forEach((channel, keys) -> {
                keys.sort(Comparator.comparingDouble(Key::time));
                list.add(new Track(channel, keys));
            });
            bones.get(animator.getKey()).clips.put(name, list);
        }
    }

    private static Vector3f vector(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    private Bone bake(JsonObject group, Vector3f parent) {
        Vector3f origin = vector(group.getAsJsonArray("origin"));
        Bone bone = new Bone(group.get("name").getAsString(), new Vector3f(origin).sub(parent),
            new ArrayList<>(), new ArrayList<>(), new HashMap<>());
        bones.put(group.get("uuid").getAsString(), bone);
        for (var child : group.getAsJsonArray("children")) {
            if (child.isJsonObject()) {
                bone.children.add(bake(child.getAsJsonObject(), origin));
                continue;
            }
            var mesh = elements.get(child.getAsString());
            var offset = vector(mesh.getAsJsonArray("origin")).sub(origin);
            Map<String,Vector3f> points = new HashMap<>();
            mesh.getAsJsonObject("vertices").entrySet().forEach(e ->
                points.put(e.getKey(), vector(e.getValue().getAsJsonArray()).add(offset)));
            for (var entry : mesh.getAsJsonObject("faces").entrySet()) {
                var face = entry.getValue().getAsJsonObject();
                var ids = face.getAsJsonArray("vertices");
                if (ids.size() < 3 || ids.size() > 4) throw new IllegalArgumentException("Expected triangle or quad");
                var corners = new Vertex[4];
                for (int i = 0; i < 4; i++) {
                    String key = ids.get(Math.min(i, ids.size()-1)).getAsString();
                    var uv = face.getAsJsonObject("uv").getAsJsonArray(key);
                    var point = points.get(key);
                    corners[i] = new Vertex(point, uv.get(0).getAsFloat()/width, uv.get(1).getAsFloat()/height);
                }
                var normal = new Vector3f(corners[1].point).sub(corners[0].point)
                    .cross(new Vector3f(corners[2].point).sub(corners[0].point)).normalize();
                if (!normal.isFinite()) continue;
                bone.faces.add(new Face(corners, normal, face.get("texture").getAsInt() == 1));
            }
        }
        return bone;
    }
}
