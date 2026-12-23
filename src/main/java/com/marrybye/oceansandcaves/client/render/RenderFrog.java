package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.client.model.ModelFrog;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderFrog extends RenderLiving {

    static final String TEXTURE = "oceansandcaves:textures/entity/frog/frog.png";
    private static final ResourceLocation LOCATION = new ResourceLocation(TEXTURE);

    public RenderFrog() {
        super(new ModelFrog(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return LOCATION;
    }
}
