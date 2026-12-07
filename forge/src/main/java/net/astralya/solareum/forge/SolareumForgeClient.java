package net.astralya.solareum.forge;

import net.astralya.solareum.block.ModBlocks;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.client.SolareumClient;
import net.astralya.solareum.client.SolareumItemTooltips;
import net.astralya.solareum.client.renderer.HandCrankPressRenderer;
import net.astralya.solareum.client.sound.RadiantOvenSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class SolareumForgeClient {
  private SolareumForgeClient() {}

  public static void init(IEventBus modEventBus) {
    RadiantOvenSound.init();
    SolareumItemTooltips.register();
    modEventBus.addListener(SolareumForgeClient::setupClient);
    modEventBus.addListener(SolareumForgeClient::registerModels);
    modEventBus.addListener(SolareumForgeClient::registerRenderers);
  }

  private static void registerModels(ModelEvent.RegisterAdditional event) {
    event.register(HandCrankPressRenderer.PRESS_MODEL);
    event.register(HandCrankPressRenderer.CRANK_MODEL);
  }

  private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
    event.registerBlockEntityRenderer(
        ModBlockEntityTypes.HAND_CRANK_PRESS.get(),
        context ->
            new HandCrankPressRenderer(
                context,
                id -> Minecraft.getInstance().getModelManager().getModel(id),
                RenderType.cutout()));
  }

  @SuppressWarnings("deprecation")
  private static void setupClient(FMLClientSetupEvent event) {
    event.enqueueWork(
        () -> {
          SolareumClient.registerScreens();
          ItemBlockRenderTypes.setRenderLayer(
              ModBlocks.HAND_CRANK_PRESS.get(), RenderType.cutout());
        });
  }
}
