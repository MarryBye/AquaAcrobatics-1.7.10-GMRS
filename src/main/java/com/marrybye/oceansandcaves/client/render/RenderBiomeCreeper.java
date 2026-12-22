package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderCreeper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.ResourceLocation;

public class RenderBiomeCreeper extends RenderCreeper {

    private final ResourceLocation texture;
    private final ResourceLocation glow;

    public RenderBiomeCreeper(String name, boolean glows) {
        this.texture = new ResourceLocation("oceansandcaves:textures/entity/creeper/" + name + ".png");
        this.glow = glows ? new ResourceLocation("oceansandcaves:textures/entity/creeper/" + name + "_glow.png") : null;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityCreeper creeper) {
        return this.texture;
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbAmount, float age, float headYaw,
        float headPitch, float scale) {
        super.renderModel(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        if (this.glow != null) {
            GlowLayer.render(this.glow, this.mainModel, entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        }
    }
}
