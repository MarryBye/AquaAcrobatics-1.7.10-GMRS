package com.marrybye.aquaacrobatics.network;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import com.marrybye.aquaacrobatics.AquaAcrobatics;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 1.7.10 has no {@code MinecraftServer#addScheduledTask} and SimpleNetworkWrapper runs its handlers straight on the
 * netty event loop, so anything that touches the world (block lookups, chunk access) has to be moved onto the server
 * thread first.
 */
public final class ServerTaskQueue {

    private static final int MAX_QUEUE_SIZE = 4096;
    private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger SIZE = new AtomicInteger();
    private static boolean registered;

    private ServerTaskQueue() {}

    public static void register() {

        if (registered) {

            return;
        }

        registered = true;
        FMLCommonHandler.instance()
            .bus()
            .register(new ServerTaskQueue.Handler());
    }

    public static void schedule(Runnable task) {
        if (task == null) return;
        int size = SIZE.incrementAndGet();
        if (size > MAX_QUEUE_SIZE) {
            SIZE.decrementAndGet();
            AquaAcrobatics.LOGGER.warn("Dropping scheduled server task: queue limit {} reached.", MAX_QUEUE_SIZE);
            return;
        }
        TASKS.add(task);
    }

    public static void clear() {
        TASKS.clear();
        SIZE.set(0);
    }

    public static class Handler {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {

            if (event.phase != TickEvent.Phase.END) {

                return;
            }

            Runnable task;
            while ((task = TASKS.poll()) != null) {
                SIZE.decrementAndGet();
                try {
                    task.run();
                } catch (Throwable t) {
                    AquaAcrobatics.LOGGER.error("Error while running a scheduled server task", t);
                }
            }
        }
    }
}
