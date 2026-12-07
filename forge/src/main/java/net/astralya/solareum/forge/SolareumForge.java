package net.astralya.solareum.forge;

import dev.architectury.platform.forge.EventBuses;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.energy.network.LuxNetworkManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Solareum.MOD_ID)
public final class SolareumForge {
  public SolareumForge() {
    IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
    EventBuses.registerModEventBus(Solareum.MOD_ID, modEventBus);
    Solareum.init();
    MinecraftForge.EVENT_BUS.addListener(SolareumForge::chunkLoaded);
    MinecraftForge.EVENT_BUS.addListener(SolareumForge::chunkUnloaded);
    if (FMLEnvironment.dist == Dist.CLIENT) {
      SolareumForgeClient.init(modEventBus);
    }
  }

  private static void chunkLoaded(ChunkEvent.Load event) {
    if (event.getLevel() instanceof ServerLevel level
        && event.getChunk() instanceof LevelChunk chunk) {
      LuxNetworkManager.chunkLoaded(level, chunk);
    }
  }

  private static void chunkUnloaded(ChunkEvent.Unload event) {
    if (event.getLevel() instanceof ServerLevel level
        && event.getChunk() instanceof LevelChunk chunk) {
      LuxNetworkManager.chunkUnloaded(level, chunk);
    }
  }
}
