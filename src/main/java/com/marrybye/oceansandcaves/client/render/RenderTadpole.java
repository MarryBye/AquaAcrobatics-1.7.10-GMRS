package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.client.model.ModelTadpole;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderTadpole extends RenderLiving {

    static final String TEXTURE = "oceansandcaves:textures/entity/tadpole/tadpole.png";
    private static final ResourceLocation LOCATION = new ResourceLocation(TEXTURE);

    public RenderTadpole() {
        super(new ModelTadpole(), 0.14F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return LOCATION;
    }
}
