package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelZombie;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Zombies and skeletons of the biomes: a body, clothes over it and glowing spots. */
public class RenderBiomeBiped extends RenderBiped {

    private final ResourceLocation texture;
    private ModelBiped clothes;
    private ResourceLocation clothesTexture;
    private ResourceLocation clothesGlow;
    private ResourceLocation glow;
    private boolean bareChildren;
    private float size = 1.0F;

    public RenderBiomeBiped(ModelBiped model, String texture) {
        super(model, 0.5F);
        this.texture = texture(texture);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("oceansandcaves:textures/entity/" + name + ".png");
    }

    public RenderBiomeBiped clothes(ModelBiped model, String texture) {
        this.clothes = model;
        this.clothesTexture = texture(texture);
        return this;
    }

    public RenderBiomeBiped clothesGlow(String texture) {
        this.clothesGlow = texture(texture);
        return this;
    }

    /** The clothes are drawn for grown mobs only. */
    public RenderBiomeBiped bareChildren() {
        this.bareChildren = true;
        return this;
    }

    public RenderBiomeBiped glow(String texture) {
        this.glow = texture(texture);
        return this;
    }

    public RenderBiomeBiped size(float size) {
        this.size = size;
        return this;
    }

    /** Armour follows the raised arms. */
    @Override
    protected void func_82421_b() {
        this.field_82423_g = new ModelZombie(1.0F, true);
        this.field_82425_h = new ModelZombie(0.5F, true);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return this.texture;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) {
        if (this.size != 1.0F) GL11.glScalef(this.size, this.size, this.size);
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbAmount, float age, float headYaw,
        float headPitch, float scale) {
        super.renderModel(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        if (this.glow != null) {
            GlowLayer.render(this.glow, this.mainModel, entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        }
        if (this.clothes == null || entity.isInvisible() || this.bareChildren && entity.isChild()) return;
        this.clothes.onGround = this.mainModel.onGround;
        this.clothes.isRiding = this.mainModel.isRiding;
        this.clothes.isChild = this.mainModel.isChild;
        this.clothes.heldItemRight = this.modelBipedMain.heldItemRight;
        bindTexture(this.clothesTexture);
        this.clothes.render(entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        if (this.clothesGlow != null) {
            GlowLayer
                .render(this.clothesGlow, this.clothes, entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
        }
        HurtLayer.render(this.clothes, entity, limbSwing, limbAmount, age, headYaw, headPitch, scale);
    }

    /** Skeletons hold the bow a little lower, as in {@code RenderSkeleton}. */
    @Override
    protected void func_82422_c() {
        if (this.modelBipedMain instanceof net.minecraft.client.model.ModelSkeleton) {
            GL11.glTranslatef(0.09375F, 0.1875F, 0.0F);
        } else {
            super.func_82422_c();
        }
    }
}
