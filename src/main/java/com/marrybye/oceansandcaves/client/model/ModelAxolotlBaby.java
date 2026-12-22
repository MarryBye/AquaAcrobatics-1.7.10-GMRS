package com.marrybye.oceansandcaves.client.model;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.common.entity.EntityAxolotl;

/** 26.4 {@code BabyAxolotlModel}, moved by the keyframes of {@code animations/baby_axolotl.json}. */
public class ModelAxolotlBaby extends ModelBase {

    private static final float HALF_PI = (float) Math.PI / 2.0F;
    private static final KeyframeAnimations ANIMATIONS = new KeyframeAnimations(
        new ResourceLocation("oceansandcaves", "animations/baby_axolotl.json"));

    private final ModelRenderer root;
    private final Map<String, ModelRenderer> parts = new HashMap<>();
    private final Map<ModelRenderer, float[]> pose = new HashMap<>();

    public ModelAxolotlBaby() {
        this.textureWidth = 32;
        this.textureHeight = 32;
        this.root = part("root", null, 0, 0, 0.0F, 24.0F, 0.0F);
        ModelRenderer body = part("body", this.root, 0, 0, 0.0F, -1.25F, 1.75F);
        body.addBox(-2.0F, -0.75F, -2.75F, 4, 2, 6);
        body.setTextureOffset(0, 12)
            .addBox(0.0F, -1.75F, -2.75F, 0, 3, 5);
        part("right_front_leg", body, 20, 16, -2.0F, 0.25F, -1.25F).addBox(-3.0F, 0.0F, -0.5F, 3, 0, 1);
        ModelRenderer rightHind = part("right_hind_leg", body, 0, 0, -2.0F, 0.25F, 1.75F, 0.0F, HALF_PI, HALF_PI);
        part("right_leg_r1", rightHind, 20, 14, 0.0F, 0.0F, 0.0F, -HALF_PI, 0.0F, HALF_PI)
            .addBox(0.0F, 0.0F, -0.5F, 3, 0, 1);
        part("left_front_leg", body, 20, 13, 2.0F, 0.25F, -1.25F).addBox(0.0F, 0.0F, -0.5F, 3, 0, 1);
        part("left_hind_leg", body, 20, 14, 2.0F, 0.25F, 1.75F).addBox(0.0F, 0.0F, -0.5F, 3, 0, 1);
        part("tail", body, 10, 9, 0.0F, -0.25F, 3.25F).addBox(0.0F, -1.5F, -1.0F, 0, 3, 8);
        ModelRenderer head = part("head", body, 0, 8, 0.0F, 0.25F, -2.75F);
        head.addBox(-3.0F, -2.0F, -4.0F, 6, 3, 4);
        part("left_gills", head, 20, 8, 3.0F, -0.5F, -2.0F).addBox(0.0F, -3.5F, 0.0F, 3, 5, 0);
        part("right_gills", head, 20, 3, -3.0F, -0.5F, -2.0F).addBox(-3.0F, -3.5F, 0.0F, 3, 5, 0);
        part("top_gills", head, 20, 0, 0.0F, -2.0F, -2.0F).addBox(-3.0F, -3.0F, 0.0F, 6, 3, 0);
    }

    private ModelRenderer part(String name, ModelRenderer parent, int u, int v, float... pose) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        if (parent != null) parent.addChild(part);
        this.parts.put(name, part);
        float[] full = new float[6];
        System.arraycopy(pose, 0, full, 0, pose.length);
        this.pose.put(part, full);
        return part;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
        float scale) {
        for (Map.Entry<ModelRenderer, float[]> entry : this.pose.entrySet()) {
            ModelRenderer part = entry.getKey();
            float[] values = entry.getValue();
            part.setRotationPoint(values[0], values[1], values[2]);
            part.rotateAngleX = values[3];
            part.rotateAngleY = values[4];
            part.rotateAngleZ = values[5];
        }
        animate((EntityAxolotl) entity, limbSwing, limbSwingAmount, age);
        this.root.render(scale);
    }

    private void animate(EntityAxolotl axolotl, float limbSwing, float limbSwingAmount, float age) {
        if (axolotl.isPlayingDead()) {
            ANIMATIONS.apply("baby_axolotl_play_dead", this.parts, 0.0F, 1.0F);
            return;
        }
        boolean moving = limbSwingAmount > 0.01F;
        boolean water = axolotl.isInWater();
        boolean ground = axolotl.isStanding();
        float seconds = age / 20.0F;
        if (moving && water && !ground) {
            ANIMATIONS.apply("baby_axolotl_swim", this.parts, seconds, 1.0F);
        } else if (moving && water) {
            ANIMATIONS.apply("walk_floor_underwater", this.parts, seconds, 1.0F);
        } else if (moving) {
            // 26.4 applyWalk: the steps follow the distance.
            ANIMATIONS.apply(
                "axolotl_walk_floor",
                this.parts,
                limbSwing * 0.05F * 15.0F,
                Math.min(limbSwingAmount * 30.0F, 1.0F));
        } else if (water && !ground) {
            ANIMATIONS.apply("idle_underwater", this.parts, seconds, 1.0F);
        } else if (water) {
            ANIMATIONS.apply("idle_floor_underwater", this.parts, seconds, 1.0F);
        } else {
            ANIMATIONS.apply("baby_axolotl_idle_floor", this.parts, seconds, 1.0F);
        }
    }
}
