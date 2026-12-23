package com.marrybye.oceansandcaves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import com.marrybye.mbui.api.MbUiRegistry;
import com.marrybye.oceansandcaves.client.AquaConfigProvider;
import com.marrybye.oceansandcaves.client.SulfurWater;
import com.marrybye.oceansandcaves.client.handler.AirMeterHandler;
import com.marrybye.oceansandcaves.client.handler.ElderGuardianEffectHandler;
import com.marrybye.oceansandcaves.client.handler.FogHandler;
import com.marrybye.oceansandcaves.client.particle.ParticleGeyser;
import com.marrybye.oceansandcaves.client.particle.ParticleNoxiousCloud;
import com.marrybye.oceansandcaves.client.particle.ParticleSpore;
import com.marrybye.oceansandcaves.client.particle.ParticleSprites;
import com.marrybye.oceansandcaves.client.particle.ParticleSulfurBubble;
import com.marrybye.oceansandcaves.client.render.BiomeMobRenderers;
import com.marrybye.oceansandcaves.client.render.CaveModels;
import com.marrybye.oceansandcaves.client.render.EntityTextures;
import com.marrybye.oceansandcaves.client.render.RenderAxolotl;
import com.marrybye.oceansandcaves.client.render.RenderCaveModel;
import com.marrybye.oceansandcaves.client.render.RenderFallingStalactite;
import com.marrybye.oceansandcaves.client.render.RenderFrog;
import com.marrybye.oceansandcaves.client.render.RenderTadpole;
import com.marrybye.oceansandcaves.client.render.RenderTurtle;
import com.marrybye.oceansandcaves.common.block.AquaRenderTypes;
import com.marrybye.oceansandcaves.common.entity.EntityAxolotl;
import com.marrybye.oceansandcaves.common.entity.EntityFallingStalactite;
import com.marrybye.oceansandcaves.common.entity.EntityFrog;
import com.marrybye.oceansandcaves.common.entity.EntityTadpole;
import com.marrybye.oceansandcaves.common.entity.EntityTurtle;
import com.marrybye.oceansandcaves.config.ConfigHandler;
import com.marrybye.oceansandcaves.entity.player.IPlayerResizeable;
import com.marrybye.oceansandcaves.network.NetworkHandler;
import com.marrybye.oceansandcaves.network.message.PacketSendKey;
import com.marrybye.oceansandcaves.optifine.OptifineHelper;
import com.marrybye.oceansandcaves.util.Keybindings;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;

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
            com.marrybye.oceansandcaves.common.entity.EntityAquaFish.class,
            new com.marrybye.oceansandcaves.client.render.RenderAquaFish());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.oceansandcaves.common.entity.EntityDrowned.class,
            new com.marrybye.oceansandcaves.client.render.RenderDrowned());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.oceansandcaves.common.entity.EntityGuardian.class,
            new com.marrybye.oceansandcaves.client.render.RenderGuardian());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            com.marrybye.oceansandcaves.common.entity.EntityThrownTrident.class,
            new com.marrybye.oceansandcaves.client.render.RenderThrownTrident());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            com.marrybye.oceansandcaves.common.item.ModItems.trident,
            new com.marrybye.oceansandcaves.client.render.RenderTridentItem());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item.getItemFromBlock(com.marrybye.oceansandcaves.common.block.ModBlocks.conduit),
            new com.marrybye.oceansandcaves.client.render.RenderConduitItem());
        com.marrybye.oceansandcaves.common.block.AquaRenderTypes.seaPickle = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.oceansandcaves.common.block.AquaRenderTypes.bubbleColumn = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.oceansandcaves.common.block.AquaRenderTypes.conduit = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        com.marrybye.oceansandcaves.common.block.AquaRenderTypes.coralFan = cpw.mods.fml.client.registry.RenderingRegistry
            .getNextAvailableRenderId();
        AquaRenderTypes.caveModel = RenderingRegistry.getNextAvailableRenderId();
        AquaRenderTypes.caveModelFlatItem = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new RenderCaveModel(AquaRenderTypes.caveModel, true));
        RenderingRegistry.registerBlockHandler(new RenderCaveModel(AquaRenderTypes.caveModelFlatItem, false));
        RenderingRegistry.registerEntityRenderingHandler(EntityFallingStalactite.class, new RenderFallingStalactite());
        RenderingRegistry.registerEntityRenderingHandler(EntityAxolotl.class, new RenderAxolotl());
        RenderingRegistry.registerEntityRenderingHandler(EntityTurtle.class, new RenderTurtle());
        RenderingRegistry.registerEntityRenderingHandler(EntityFrog.class, new RenderFrog());
        RenderingRegistry.registerEntityRenderingHandler(EntityTadpole.class, new RenderTadpole());
        BiomeMobRenderers.register();
        MinecraftForge.EVENT_BUS.register(new CaveModels.Loader());
        MinecraftForge.EVENT_BUS.register(new ParticleSprites());
        SulfurWater sulfurWater = new SulfurWater();
        MinecraftForge.EVENT_BUS.register(sulfurWater);
        FMLCommonHandler.instance()
            .bus()
            .register(sulfurWater);
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.oceansandcaves.client.render.RenderSeaPickle());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.oceansandcaves.client.render.RenderBubbleColumn());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.oceansandcaves.client.render.RenderConduitBlock());
        cpw.mods.fml.client.registry.RenderingRegistry
            .registerBlockHandler(new com.marrybye.oceansandcaves.client.render.RenderCoralFan());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            com.marrybye.oceansandcaves.common.block.TileEntityConduit.class,
            new com.marrybye.oceansandcaves.client.render.RenderConduit());
    }

    @Override
    public void spawnSpore(net.minecraft.world.World world, double x, double y, double z, boolean falling) {
        if (!falling && !ParticleSpore.canAddFloating(world)) return;
        Minecraft.getMinecraft().effectRenderer.addEffect(new ParticleSpore(world, x, y, z, falling));
    }

    /** Same limit as for the particles the game spawns itself: 26.4 shows them up to 32 blocks away. */
    private static void addNearby(EntityFX particle, double range) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.renderViewEntity == null) return;
        if (minecraft.renderViewEntity.getDistanceSqToEntity(particle) > range * range) return;
        minecraft.effectRenderer.addEffect(particle);
    }

    @Override
    public void spawnGeyser(net.minecraft.world.World world, double x, double y, double z, int water) {
        addNearby(new ParticleGeyser(world, x, y, z, water), 64.0D);
    }

    @Override
    public void spawnNoxiousGasCloud(net.minecraft.world.World world, int x, int y, int z) {
        addNearby(new ParticleNoxiousCloud(world, x, y, z), 32.0D);
    }

    @Override
    public void spawnSulfurBubble(net.minecraft.world.World world, double x, double y, double z) {
        addNearby(new ParticleSulfurBubble(world, x, y, z), 32.0D);
    }

    @Override
    public void onMappings() {
        if (OptifineHelper.isOFPresent) {
            OptifineHelper.reloadBlockAliases();
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            wasCrawlKeyDown = false;
            wasInBubbleColumn = false;
        }
    }

    @Override
    public void onSpinAttack(boolean active) {
        IPlayerResizeable player = (IPlayerResizeable) Minecraft.getMinecraft().thePlayer;
        if (player == null) return;
        if (!active) {
            player.stopSpinAttack();
        } else if (!player.isSpinAttacking()) {
            // The local client predicted the spin on release; do not reset a running timer.
            player.startSpinAttack(20);
        }
    }

    @Override
    public void onElderGuardianCurse(boolean playSound) {
        ElderGuardianEffectHandler.trigger(playSound);
    }

    @Override
    public void onEntityLook(int entityId, int look) {
        EntityTextures.receive(entityId, look);
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        EntityTextures.clear();
    }

    @Override
    public void onSwimSync(com.marrybye.oceansandcaves.network.message.PacketSwimSync message) {
        net.minecraft.world.World world = net.minecraft.client.Minecraft.getMinecraft().theWorld;
        if (world != null && world.getEntityByID(
            message.entityId) instanceof com.marrybye.oceansandcaves.common.entity.SwimSync.Swimmer swimmer) {
            swimmer.aqua$getSwimSync()
                .receive(message.x, message.y, message.z, message.yaw, message.head, message.pitch);
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        ElderGuardianEffectHandler.tickClient();

        if (Minecraft.getMinecraft().thePlayer != null && Minecraft.getMinecraft().theWorld != null) {
            EntityPlayerSP localPlayer = Minecraft.getMinecraft().thePlayer;
            int bx = net.minecraft.util.MathHelper.floor_double(localPlayer.posX);
            double eyeY = localPlayer.posY + (double) localPlayer.getEyeHeight();
            int by = net.minecraft.util.MathHelper.floor_double(eyeY);
            int bz = net.minecraft.util.MathHelper.floor_double(localPlayer.posZ);
            net.minecraft.block.Block eyeBlock = localPlayer.worldObj.getBlock(bx, by, bz);
            boolean inBubble = eyeBlock == com.marrybye.oceansandcaves.common.block.ModBlocks.bubbleColumn
                || eyeBlock instanceof com.marrybye.oceansandcaves.common.block.BlockBubbleColumn;
            if (inBubble && !wasInBubbleColumn) {
                boolean down = (localPlayer.worldObj.getBlockMetadata(bx, by, bz) & 1)
                    == com.marrybye.oceansandcaves.common.block.BlockBubbleColumn.DOWN;
                localPlayer.worldObj.playSound(
                    localPlayer.posX,
                    localPlayer.posY,
                    localPlayer.posZ,
                    down ? "oceansandcaves:block.bubble_column.whirlpool_inside"
                        : "oceansandcaves:block.bubble_column.upwards_inside",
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
                                    new ChatComponentTranslation("chat.oceansandcaves.cannot_toggle_crawling"));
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
                            .addChatMessage(new ChatComponentTranslation("chat.oceansandcaves.cannot_toggle_crawling"));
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
        if (com.marrybye.oceansandcaves.integration.IntegrationManager.isHatsEnabled()) {
            com.marrybye.oceansandcaves.integration.hats.HatsIntegration.register();
        }
        FogHandler.recomputeBlacklist();
        updateLeafGraphics();
    }

    public static void updateLeafGraphics() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null || minecraft.gameSettings == null) return;
        if (com.marrybye.oceansandcaves.common.block.ModBlocks.mangroveLeaves instanceof net.minecraft.block.BlockLeaves leaves) {
            leaves.setGraphicsLevel(minecraft.gameSettings.fancyGraphics);
        }
    }

}
