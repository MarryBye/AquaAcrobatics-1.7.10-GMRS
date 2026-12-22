package com.marrybye.oceansandcaves.client.particle;

import net.minecraft.client.particle.EntityBreakingFX;
import net.minecraft.init.Items;
import net.minecraft.world.World;

/** Drops that a landing sulfur cube scatters, like those of a slime. */
public class ParticleSulfurGoo extends EntityBreakingFX {

    public ParticleSulfurGoo(World world, double x, double y, double z) {
        super(world, x, y, z, Items.slime_ball);
        setParticleIcon(ParticleSprites.GOO[0]);
    }

    /** The texture lies among the blocks. */
    @Override
    public int getFXLayer() {
        return 1;
    }
}
