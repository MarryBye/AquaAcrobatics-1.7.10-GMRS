package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.model.ModelSlime;
import net.minecraft.client.renderer.entity.RenderSlime;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderBiomeSlime extends RenderSlime {

    private final BiomeTexture texture;

    public RenderBiomeSlime(String name) {
        super(new ModelSlime(16), new ModelSlime(0), 0.25F);
        this.texture = new BiomeTexture("slime/" + name);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySlime slime) {
        return this.texture.of(slime);
    }
}
