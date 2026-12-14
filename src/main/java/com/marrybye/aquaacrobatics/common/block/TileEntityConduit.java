package com.marrybye.aquaacrobatics.common.block;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/** Client animation and 26.4 ambient sound state for the conduit block. */
public class TileEntityConduit extends TileEntity {

    public int ticks;
    public boolean active;
    public int animationPhase;
    private int nextAmbientSoundTick = 60;

    @Override
    public void updateEntity() {
        ticks++;
        if (ticks % 20 == 0) {
            boolean wasActive = active;
            active = BlockConduit.isFrameComplete(worldObj, xCoord, yCoord, zCoord);
            if (!worldObj.isRemote && active != wasActive) {
                worldObj.playSoundEffect(
                    xCoord + 0.5D,
                    yCoord + 0.5D,
                    zCoord + 0.5D,
                    active ? "aquaacrobatics:block.conduit.activate" : "aquaacrobatics:block.conduit.deactivate",
                    1.0F,
                    1.0F);
            }
        }
        if (active && !worldObj.isRemote) {
            if (ticks % 80 == 0) {
                worldObj.playSoundEffect(
                    xCoord + 0.5D,
                    yCoord + 0.5D,
                    zCoord + 0.5D,
                    "aquaacrobatics:block.conduit.ambient",
                    1.0F,
                    1.0F);
            }
            if (ticks >= nextAmbientSoundTick) {
                nextAmbientSoundTick = ticks + 60 + worldObj.rand.nextInt(40);
                worldObj.playSoundEffect(
                    xCoord + 0.5D,
                    yCoord + 0.5D,
                    zCoord + 0.5D,
                    "aquaacrobatics:block.conduit.ambient.short",
                    1.0F,
                    1.0F);
            }
        }
        animationPhase = ticks / 66 % 3;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Ticks", ticks);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        ticks = tag.getInteger("Ticks");
    }
}
