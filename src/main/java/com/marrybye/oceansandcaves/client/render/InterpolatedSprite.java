package com.marrybye.oceansandcaves.client.render;

import java.awt.image.BufferedImage;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.util.IIcon;

import cpw.mods.fml.common.Loader;

/**
 * Animated texture with {@code "interpolate": true}, which 1.7.10 ignores: every tick between two frames shows a blend
 * of both, so magma and prismarine change smoothly instead of jumping.
 */
public final class InterpolatedSprite extends TextureAtlasSprite {

    private AnimationMetadataSection animation;
    private int[][] blended;

    private InterpolatedSprite(String name) {
        super(name);
    }

    public static IIcon register(IIconRegister register, String name) {
        // Angelica reads the option itself and pads its sprites, so its own icon has to be used there.
        if (register instanceof TextureMap && !Loader.isModLoaded("angelica")) {
            InterpolatedSprite sprite = new InterpolatedSprite(name);
            if (((TextureMap) register).setTextureEntry(name, sprite)) return sprite;
        }
        return register.registerIcon(name);
    }

    @Override
    public void loadSprite(BufferedImage[] images, AnimationMetadataSection animation, boolean anisotropic) {
        super.loadSprite(images, animation, anisotropic);
        this.animation = animation;
        this.blended = null;
    }

    @Override
    public void updateAnimation() {
        super.updateAnimation();
        if (this.animation == null || this.tickCounter == 0) return;
        boolean listed = this.animation.getFrameCount() > 0;
        int count = listed ? this.animation.getFrameCount() : this.framesTextureData.size();
        int next = (this.frameCounter + 1) % count;
        int from = listed ? this.animation.getFrameIndex(this.frameCounter) : this.frameCounter;
        int to = listed ? this.animation.getFrameIndex(next) : next;
        if (from == to) return;
        int time = listed ? this.animation.getFrameTimeSingle(this.frameCounter) : this.animation.getFrameTime();
        blend(this.framesTextureData.get(from), this.framesTextureData.get(to), this.tickCounter / (float) time);
        TextureUtil
            .uploadTextureMipmap(this.blended, this.width, this.height, this.originX, this.originY, false, false);
    }

    private void blend(int[][] from, int[][] to, float progress) {
        if (this.blended == null) this.blended = new int[from.length][];
        for (int level = 0; level < from.length; level++) {
            if (from[level] == null) continue;
            if (this.blended[level] == null) this.blended[level] = new int[from[level].length];
            for (int i = 0; i < from[level].length; i++) {
                int a = from[level][i];
                int b = to[level][i];
                this.blended[level][i] = a & 0xFF000000 | mix(a, b, 16, progress)
                    | mix(a, b, 8, progress)
                    | mix(a, b, 0, progress);
            }
        }
    }

    private static int mix(int a, int b, int shift, float progress) {
        int from = a >> shift & 255;
        int to = b >> shift & 255;
        return (int) (from + (to - from) * progress) << shift;
    }
}
