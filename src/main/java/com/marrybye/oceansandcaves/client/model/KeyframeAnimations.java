package com.marrybye.oceansandcaves.client.model;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.marrybye.oceansandcaves.OceansAndCaves;

/**
 * 26.4 {@code KeyframeAnimation} for models of 1.7.10. A keyframe is time, X, Y, Z and 1 for a curve or 0 for a
 * straight
 * line; rotations are in degrees and positions in model pixels with Y up.
 */
final class KeyframeAnimations {

    private static final class Animation {

        float length;
        Channel[] channels;
    }

    private static final class Channel {

        String part;
        String target;
        float[][] keyframes;
    }

    private final ResourceLocation location;
    private Map<String, Animation> animations;

    KeyframeAnimations(ResourceLocation location) {
        this.location = location;
    }

    private Map<String, Animation> load() {
        try (Reader reader = new InputStreamReader(
            Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(this.location)
                .getInputStream(),
            StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, Animation>>() {}.getType());
        } catch (IOException e) {
            OceansAndCaves.LOGGER.error("Could not load animations {}", this.location, e);
            return new HashMap<>();
        }
    }

    /** Adds the pose at the given time of a repeating animation to the parts. */
    void apply(String name, Map<String, ModelRenderer> parts, float seconds, float scale) {
        if (this.animations == null) this.animations = load();
        Animation animation = this.animations.get(name);
        if (animation == null) return;
        float time = seconds % animation.length;
        for (Channel channel : animation.channels) {
            ModelRenderer part = parts.get(channel.part);
            if (part == null) continue;
            float x = value(channel.keyframes, time, 1) * scale;
            float y = value(channel.keyframes, time, 2) * scale;
            float z = value(channel.keyframes, time, 3) * scale;
            if ("rotation".equals(channel.target)) {
                part.rotateAngleX += Math.toRadians(x);
                part.rotateAngleY += Math.toRadians(y);
                part.rotateAngleZ += Math.toRadians(z);
            } else {
                part.rotationPointX += x;
                part.rotationPointY -= y;
                part.rotationPointZ += z;
            }
        }
    }

    private static float value(float[][] keys, float time, int axis) {
        int first = 0;
        while (first < keys.length && time > keys[first][0]) first++;
        int from = Math.max(0, first - 1);
        int to = Math.min(keys.length - 1, from + 1);
        float p1 = keys[from][axis];
        float p2 = keys[to][axis];
        if (from == to) return p1;
        float alpha = MathHelper.clamp_float((time - keys[from][0]) / (keys[to][0] - keys[from][0]), 0.0F, 1.0F);
        if (keys[to][4] == 0.0F) return p1 + (p2 - p1) * alpha;
        float p0 = keys[Math.max(0, from - 1)][axis];
        float p3 = keys[Math.min(keys.length - 1, to + 1)][axis];
        return 0.5F * (2.0F * p1 + (p2 - p0) * alpha
            + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * alpha * alpha
            + (3.0F * p1 - p0 - 3.0F * p2 + p3) * alpha * alpha * alpha);
    }
}
