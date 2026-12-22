package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.client.model.ModelAxolotl;
import com.marrybye.oceansandcaves.client.model.ModelAxolotlBaby;
import com.marrybye.oceansandcaves.common.entity.EntityAxolotl;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderAxolotl extends RenderLiving {

    private static final ResourceLocation[] ADULT = new ResourceLocation[EntityAxolotl.VARIANTS.length];
    private static final ResourceLocation[] BABY = new ResourceLocation[EntityAxolotl.VARIANTS.length];

    static {
        for (int i = 0; i < ADULT.length; i++) {
            String path = "oceansandcaves:textures/entity/axolotl/axolotl_" + EntityAxolotl.VARIANTS[i];
            ADULT[i] = new ResourceLocation(path + ".png");
            BABY[i] = new ResourceLocation(path + "_baby.png");
        }
    }

    private final ModelAxolotl adult = new ModelAxolotl();
    private final ModelAxolotlBaby baby = new ModelAxolotlBaby();

    public RenderAxolotl() {
        super(new ModelAxolotl(), 0.5F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        this.mainModel = entity.isChild() ? this.baby : this.adult;
        this.shadowSize = entity.isChild() ? 0.25F : 0.5F;
        super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        int variant = ((EntityAxolotl) entity).getVariant();
        return ((EntityAxolotl) entity).isChild() ? BABY[variant] : ADULT[variant];
    }
}
