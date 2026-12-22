package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.marrybye.oceansandcaves.client.model.ModelCod;
import com.marrybye.oceansandcaves.client.model.ModelPufferfish;
import com.marrybye.oceansandcaves.client.model.ModelSalmon;
import com.marrybye.oceansandcaves.client.model.ModelTropicalFish;
import com.marrybye.oceansandcaves.client.model.ModelTropicalFishB;
import com.marrybye.oceansandcaves.common.entity.EntityAquaFish;

public class RenderAquaFish extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = {
        new ResourceLocation("oceansandcaves:textures/entity/fish/cod.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/salmon.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/pufferfish.png") };

    private static final ResourceLocation[] TROPICAL_PATTERNS = {
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_1.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_2.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_3.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_4.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_5.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_a_pattern_6.png") };

    private static final ResourceLocation[] TROPICAL_B_PATTERNS = {
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_1.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_2.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_3.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_4.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_5.png"),
        new ResourceLocation("oceansandcaves:textures/entity/fish/tropical_b_pattern_6.png") };

    private static final ResourceLocation TROPICAL_A_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/fish/tropical_a.png");
    private static final ResourceLocation TROPICAL_B_TEXTURE = new ResourceLocation(
        "oceansandcaves:textures/entity/fish/tropical_b.png");

    private static final int[] DYE_COLOURS = { 0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA,
        0x474F52, 0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21 };

    private final ModelCod cod = new ModelCod();
    private final ModelSalmon salmon = new ModelSalmon();
    private final ModelTropicalFish tropical = new ModelTropicalFish();
    private final ModelTropicalFishB tropicalB = new ModelTropicalFishB();
    private final ModelPufferfish puffer = new ModelPufferfish();

    public RenderAquaFish() {
        super(new ModelCod(), 0.2F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityAquaFish fish = (EntityAquaFish) entity;
        switch (fish.getType()) {
            case EntityAquaFish.TYPE_SALMON:
                mainModel = salmon;
                break;
            case EntityAquaFish.TYPE_TROPICAL:
                mainModel = fish.isLargeBase() ? tropicalB : tropical;
                break;
            case EntityAquaFish.TYPE_PUFFERFISH:
                mainModel = puffer;
                break;
            default:
                mainModel = cod;
                break;
        }
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, float scale) {
        // Modern fish models use zero-thickness planes for fins and pufferfish spikes, rendered without backface
        // culling (RenderType.entityCutoutNoCull).
        GL11.glDisable(GL11.GL_CULL_FACE);
        EntityAquaFish fish = (EntityAquaFish) entity;
        if (fish.getType() == EntityAquaFish.TYPE_TROPICAL) {
            int baseColour = DYE_COLOURS[fish.getColour() & 15];
            GL11.glColor4f(
                ((baseColour >> 16) & 255) / 255.0F,
                ((baseColour >> 8) & 255) / 255.0F,
                (baseColour & 255) / 255.0F,
                1.0F);
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);

            if (!entity.isInvisible()) {
                boolean large = fish.isLargeBase();
                ResourceLocation[] patterns = large ? TROPICAL_B_PATTERNS : TROPICAL_PATTERNS;
                int patternIdx = fish.getPatternIndex() % patterns.length;
                int patternColour = DYE_COLOURS[fish.getPatternColour() & 15];
                bindTexture(patterns[patternIdx]);
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-1.0F, -2.0F);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(
                    ((patternColour >> 16) & 255) / 255.0F,
                    ((patternColour >> 8) & 255) / 255.0F,
                    (patternColour & 255) / 255.0F,
                    1.0F);
                mainModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                HurtLayer
                    .render(mainModel, entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                // Invisible tropical fish must not draw the pattern overlay either.
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            }
        } else {
            super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityAquaFish fish = (EntityAquaFish) entity;
        if (fish.getType() == EntityAquaFish.TYPE_TROPICAL) {
            return fish.isLargeBase() ? TROPICAL_B_TEXTURE : TROPICAL_A_TEXTURE;
        }
        return TEXTURES[fish.getType() & 3];
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float age, float bodyYaw, float partialTicks) {
        super.rotateCorpse(entity, age, bodyYaw, partialTicks);
        EntityAquaFish fish = (EntityAquaFish) entity;
        float time = entity.ticksExisted + partialTicks;
        if (fish.getType() == EntityAquaFish.TYPE_PUFFERFISH) {
            GL11.glTranslatef(0.0F, (float) Math.cos(time * 0.05F) * 0.08F, 0.0F);
        } else {
            boolean inWater = entity.isInWater() || entity.worldObj
                .getBlock(
                    net.minecraft.util.MathHelper.floor_double(entity.posX),
                    net.minecraft.util.MathHelper.floor_double(entity.posY + 0.1D),
                    net.minecraft.util.MathHelper.floor_double(entity.posZ))
                .getMaterial() == net.minecraft.block.material.Material.water;
            float amplitude = 1.0F;
            float angle = 1.0F;
            if (fish.getType() == EntityAquaFish.TYPE_SALMON && !inWater) {
                amplitude = 1.3F;
                angle = 1.7F;
            }
            GL11.glRotatef(amplitude * 4.3F * (float) Math.sin(angle * 0.6F * time), 0.0F, 1.0F, 0.0F);
            if (!inWater) {
                float tx = fish.getType() == EntityAquaFish.TYPE_COD ? 0.1F : 0.2F;
                GL11.glTranslatef(tx, 0.1F, fish.getType() == EntityAquaFish.TYPE_COD ? -0.1F : 0.0F);
                GL11.glRotatef(90.0F, 0.0F, 0.0F, 1.0F);
            }
        }
    }
}
