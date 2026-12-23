package com.marrybye.oceansandcaves.client.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.util.MathHelper;

/** 26.4 {@code KeyframeAnimation}: moves, turns and scales the parts of a model between points in time. */
final class Keyframes {

    /** Time and three values per frame. */
    private static final int STRIDE = 4;

    private final float length;
    private final boolean looping;
    private final List<Channel> channels = new ArrayList<>();

    Keyframes(float seconds, boolean looping) {
        this.length = seconds;
        this.looping = looping;
    }

    /** Angles in degrees. */
    Keyframes turn(String part, boolean smooth, float... frames) {
        return add(part, Target.ANGLE, smooth, frames);
    }

    /** Pixels, with y upwards. */
    Keyframes move(String part, boolean smooth, float... frames) {
        return add(part, Target.POSITION, smooth, frames);
    }

    Keyframes scale(String part, boolean smooth, float... frames) {
        return add(part, Target.SCALE, smooth, frames);
    }

    private Keyframes add(String part, Target target, boolean smooth, float[] frames) {
        this.channels.add(new Channel(part, target, smooth, frames));
        return this;
    }

    void apply(Map<String, AnimatedPart> parts, float seconds, float weight) {
        float time = this.looping ? seconds % this.length : seconds;
        for (Channel channel : this.channels) channel.apply(parts.get(channel.part), time, weight);
    }

    private enum Target {
        ANGLE,
        POSITION,
        SCALE
    }

    private static final class Channel {

        private final String part;
        private final Target target;
        private final boolean smooth;
        private final float[] frames;

        private Channel(String part, Target target, boolean smooth, float[] frames) {
            this.part = part;
            this.target = target;
            this.smooth = smooth;
            this.frames = frames;
        }

        private float time(int frame) {
            return this.frames[frame * STRIDE];
        }

        private float value(int frame, int axis) {
            return this.frames[frame * STRIDE + 1 + axis];
        }

        private void apply(AnimatedPart part, float time, float weight) {
            int last = this.frames.length / STRIDE - 1;
            int next = 0;
            while (next < last && time > time(next)) next++;
            int previous = Math.max(0, next - 1);
            float span = time(next) - time(previous);
            float alpha = span <= 0.0F ? 0.0F : MathHelper.clamp_float((time - time(previous)) / span, 0.0F, 1.0F);
            float x = value(previous, next, last, alpha, 0);
            float y = value(previous, next, last, alpha, 1);
            float z = value(previous, next, last, alpha, 2);
            switch (this.target) {
                case ANGLE -> part.turn(x * weight, y * weight, z * weight);
                case POSITION -> part.move(x * weight, -y * weight, z * weight);
                case SCALE -> part.scale((x - 1.0F) * weight, (y - 1.0F) * weight, (z - 1.0F) * weight);
            }
        }

        private float value(int previous, int next, int last, float alpha, int axis) {
            float b = value(previous, axis);
            float c = value(next, axis);
            if (!this.smooth) return b + (c - b) * alpha;
            float a = value(Math.max(0, previous - 1), axis);
            float d = value(Math.min(last, next + 1), axis);
            // Catmull-Rom.
            return 0.5F * (2.0F * b + (c - a) * alpha
                + (2.0F * a - 5.0F * b + 4.0F * c - d) * alpha * alpha
                + (3.0F * b - a - 3.0F * c + d) * alpha * alpha * alpha);
        }
    }
}
