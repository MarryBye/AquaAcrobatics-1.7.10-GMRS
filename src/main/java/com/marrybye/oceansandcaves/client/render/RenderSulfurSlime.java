package com.marrybye.oceansandcaves.client.render;

import net.minecraft.client.renderer.entity.RenderSlime;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.util.ResourceLocation;

import com.marrybye.oceansandcaves.client.model.ModelSulfurCube;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The two shells of the 26.4 sulfur cube at the size of a slime. The smallest slimes have the textures of its young.
 */
@SideOnly(Side.CLIENT)
public class RenderSulfurSlime extends RenderSlime {

    private static final BiomeTexture OUTER = new BiomeTexture("sulfur_cube/sulfur_cube_outer");
    private static final BiomeTexture OUTER_SMALL = new BiomeTexture("sulfur_cube/sulfur_cube_outer_small");
    private static final BiomeTexture INNER = new BiomeTexture("sulfur_cube/sulfur_cube_inner");
    private static final BiomeTexture INNER_SMALL = new BiomeTexture("sulfur_cube/sulfur_cube_inner_small");

    private final ModelSulfurCube outer = new ModelSulfurCube(128, 0, 18, 18);
    private final ModelSulfurCube inner = new ModelSulfurCube(128, 36, 16, 18);
    private final ModelSulfurCube outerSmall = new ModelSulfurCube(64, 0, 10, 10);
    private final ModelSulfurCube innerSmall = new ModelSulfurCube(64, 20, 8, 10);

    public RenderSulfurSlime() {
        super(new ModelSulfurCube(128, 36, 16, 18), null, 0.25F);
    }

    private static boolean isSmall(Entity slime) {
        return ((EntitySlime) slime).getSlimeSize() < 2;
    }

    @Override
    public void doRender(EntityLiving slime, double x, double y, double z, float yaw, float partialTicks) {
        this.mainModel = isSmall(slime) ? this.innerSmall : this.inner;
        super.doRender(slime, x, y, z, yaw, partialTicks);
    }

    @Override
    protected int shouldRenderPass(EntitySlime slime, int pass, float partialTicks) {
        int result = super.shouldRenderPass(slime, pass, partialTicks);
        if (pass == 0 && result > 0) {
            setRenderPassModel(isSmall(slime) ? this.outerSmall : this.outer);
            bindTexture((isSmall(slime) ? OUTER_SMALL : OUTER).of(slime));
        }
        return result;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySlime slime) {
        return (isSmall(slime) ? INNER_SMALL : INNER).of(slime);
    }
}
