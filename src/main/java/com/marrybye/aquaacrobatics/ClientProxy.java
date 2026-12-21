package com.marrybye.aquaacrobatics;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.marrybye.aquaacrobatics.client.AquaConfigProvider;
import com.marrybye.aquaacrobatics.client.handler.AirMeterHandler;
import com.marrybye.aquaacrobatics.client.handler.ElderGuardianEffectHandler;
import com.marrybye.aquaacrobatics.client.handler.FogHandler;
import com.marrybye.aquaacrobatics.common.fluid.FluidlogManager;
import com.marrybye.aquaacrobatics.config.ConfigHandler;
import com.marrybye.aquaacrobatics.entity.player.IPlayerResizeable;
import com.marrybye.aquaacrobatics.network.NetworkHandler;
import com.marrybye.aquaacrobatics.network.message.PacketElderGuardianEffect;
import com.marrybye.aquaacrobatics.network.message.PacketSendKey;
import com.marrybye.aquaacrobatics.network.message.PacketSpinAttack;
import com.marrybye.aquaacrobatics.optifine.OptifineHelper;
import com.marrybye.aquaacrobatics.util.Keybindings;
import com.marrybye.mbui.api.MbUiRegistry;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

@SuppressWarnings("unused")
public class ClientProxy extends CommonProxy {

    private boolean wasCrawlKeyDown = false;
    private boolean wasInBubbleColumn = false;

    @Override
    public void onPreInit(FMLPreInitializationEvent event) {
        super.onPreInit(event);
        OptifineHelper.init();
        MbUiRegistry.register(new AquaConfigProvider());
        registerRenderers();
        MinecraftForge.EVENT_BUS.register(new AirMeterHandler());
        MinecraftForge.EVENT_BUS.register(new FogHandler());
        MinecraftForge.EVENT_BUS.register(new ElderGuardianEffectHandler());
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @Override
    public void onInit(FMLInitializationEvent event) {
        super.onInit(event);
        Keybindings.register();
    }

    private void registerRenderers() {
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.aquaacrobatics.common.entity.EntityAquaFish.class,
            new com.marrybye.aquaacrobatics.client.render.RenderAquaFish());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.aquaacrobatics.common.entity.EntityDrowned.class,
            new com.marrybye.aquaacrobatics.client.render.RenderDrowned());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.aquaacrobatics.common.entity.EntityGuardian.class,
            new com.marrybye.aquaacrobatics.client.render.RenderGuardian());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.aquaacrobatics.common.entity.EntityThrownTrident.class,
            new com.marrybye.aquaacrobatics.client.render.RenderThrownTrident());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            com.marrybye.aquaacrobatics.common.item.ModItems.trident,
            new com.marrybye.aquaacrobatics.client.render.RenderTridentItem());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(com.marrybye.aquaacrobatics.common.block.ModBlocks.conduit),
            new com.marrybye.aquaacrobatics.client.render.RenderConduitItem());
        com.marrybye.aquaacrobatics.common.block.AquaRenderTypes.seaPickle = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.aquaacrobatics.common.block.AquaRenderTypes.bubbleColumn = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.aquaacrobatics.common.block.AquaRenderTypes.conduit = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.aquaacrobatics.common.block.AquaRenderTypes.coralFan = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.aquaacrobatics.client.render.RenderSeaPickle());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.aquaacrobatics.client.render.RenderBubbleColumn());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.aquaacrobatics.client.render.RenderConduitBlock());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.aquaacrobatics.client.render.RenderCoralFan());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            com.marrybye.aquaacrobatics.common.block.TileEntityConduit.class,
            new com.marrybye.aquaacrobatics.client.render.RenderConduit());
    }

    @Override
    public void onMappings() {
        if (OptifineHelper.isOFPresent) {
            OptifineHelper.reloadBlockAliases();
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.world != null && event.world.isRemote) {
            FluidlogManager.clearClientUpdates();
            PacketSpinAttack.clearClient();
            PacketElderGuardianEffect.clearClient();
            wasCrawlKeyDown = false;
            wasInBubbleColumn = false;
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world != null && event.world.isRemote) {
            FluidlogManager.clearClientUpdates();
            PacketSpinAttack.clearClient();
            PacketElderGuardianEffect.clearClient();
            wasCrawlKeyDown = false;
            wasInBubbleColumn = false;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        FluidlogManager.applyClientUpdates(Minecraft.getMinecraft().theWorld);

        Boolean spinActive = PacketSpinAttack.consumeClient();
        if (spinActive != null && Minecraft.getMinecraft().thePlayer != null) {
            IPlayerResizeable resizeable = (IPlayerResizeable) Minecraft.getMinecraft().thePlayer;
            if (spinActive) {
                // The local client predicted the spin on release; do not reset a running timer to the server's
                // packet latency value.
                if (!resizeable.isSpinAttacking()) resizeable.startSpinAttack(20);
            } else {
                resizeable.stopSpinAttack();
            }
        }
        Boolean elderCurse = PacketElderGuardianEffect.consumeClient();
        if (elderCurse != null) {
            ElderGuardianEffectHandler.trigger(elderCurse);
        }
        ElderGuardianEffectHandler.tickClient();

        if (Minecraft.getMinecraft().thePlayer != null && Minecraft.getMinecraft().theWorld != null) {
            EntityPlayerSP localPlayer = Minecraft.getMinecraft().thePlayer;
            int bx = net.minecraft.util.MathHelper.floor_double(localPlayer.posX);
            double eyeY = localPlayer.posY + (double) localPlayer.getEyeHeight();
            int by = net.minecraft.util.MathHelper.floor_double(eyeY);
            int bz = net.minecraft.util.MathHelper.floor_double(localPlayer.posZ);
            net.minecraft.block.Block eyeBlock = localPlayer.worldObj.getBlock(bx, by, bz);
            boolean inBubble = eyeBlock == com.marrybye.aquaacrobatics.common.block.ModBlocks.bubbleColumn
                || eyeBlock instanceof com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn;
            if (inBubble && !wasInBubbleColumn) {
                boolean down = (localPlayer.worldObj.getBlockMetadata(bx, by, bz) & 1)
                    == com.marrybye.aquaacrobatics.common.block.BlockBubbleColumn.DOWN;
                localPlayer.worldObj.playSound(
                    localPlayer.posX,
                    localPlayer.posY,
                    localPlayer.posZ,
                    down ? "aquaacrobatics:block.bubble_column.whirlpool_inside"
                        : "aquaacrobatics:block.bubble_column.upwards_inside",
                    1.0F,
                    1.0F,
                    false);
            }
            wasInBubbleColumn = inBubble;
        } else {
            wasInBubbleColumn = false;
        }

        if (ConfigHandler.MovementConfig.enableToggleCrawling && Keybindings.forceCrawling != null) {
            boolean isCrawlKeyDown = Keybindings.forceCrawling.getIsKeyPressed();

            if (isCrawlKeyDown != wasCrawlKeyDown) {
                wasCrawlKeyDown = isCrawlKeyDown;
                boolean holdMode = ConfigHandler.MovementConfig.holdToCrawl;
                IPlayerResizeable player = Minecraft.getMinecraft().thePlayer instanceof IPlayerResizeable
                    ? (IPlayerResizeable) Minecraft.getMinecraft().thePlayer
                    : null;

                if (holdMode) {
                    if (player != null) {
                        if (isCrawlKeyDown) {
                            if (player.canForceCrawling()) {
                                NetworkHandler.INSTANCE
                                    .sendToServer(new PacketSendKey(PacketSendKey.KeybindPacket.START_CRAWLING));
                            } else if (player instanceof EntityPlayerSP) {
                                ((EntityPlayerSP) player).addChatMessage(
                                    new ChatComponentTranslation("chat.aquaacrobatics.cannot_toggle_crawling"));
                            }
                        } else {
                            NetworkHandler.INSTANCE
                                .sendToServer(new PacketSendKey(PacketSendKey.KeybindPacket.STOP_CRAWLING));
                        }
                    }
                } else if (isCrawlKeyDown && player != null) {
                    if (player.canForceCrawling()) {
                        NetworkHandler.INSTANCE
                            .sendToServer(new PacketSendKey(PacketSendKey.KeybindPacket.TOGGLE_CRAWLING));
                    } else if (player instanceof EntityPlayerSP) {
                        ((EntityPlayerSP) player)
                            .addChatMessage(new ChatComponentTranslation("chat.aquaacrobatics.cannot_toggle_crawling"));
                    }
                }
            }
        } else {
            wasCrawlKeyDown = false;
        }
    }

    @Override
    public void onPostInit(FMLPostInitializationEvent event) {
        super.onPostInit(event);
        if (com.marrybye.aquaacrobatics.integration.IntegrationManager.isHatsEnabled()) {
            com.marrybye.aquaacrobatics.integration.hats.HatsIntegration.register();
        }
        FogHandler.recomputeBlacklist();
        updateLeafGraphics();
    }

    public static void updateLeafGraphics() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.gameSettings == null) return;
        if (com.marrybye.aquaacrobatics.common.block.ModBlocks.mangroveLeaves instanceof net.minecraft.block.BlockLeaves leaves) {
            leaves.setGraphicsLevel(minecraft.gameSettings.fancyGraphics);
        }
    }

}
