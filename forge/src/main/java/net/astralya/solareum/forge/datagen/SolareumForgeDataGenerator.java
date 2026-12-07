package net.astralya.solareum.forge.datagen;

import net.astralya.solareum.Solareum;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Solareum.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SolareumForgeDataGenerator {
  private SolareumForgeDataGenerator() {}

  @SubscribeEvent
  public static void gatherData(GatherDataEvent event) {
    var generator = event.getGenerator();
    var output = generator.getPackOutput();
    var existingFiles = event.getExistingFileHelper();
    var registries = event.getLookupProvider();
    var blockTags = new ModBlockTagProvider(output, registries, existingFiles);

    generator.addProvider(event.includeClient(), new ModItemModelProvider(output, existingFiles));
    generator.addProvider(event.includeClient(), new ModBlockStateProvider(output, existingFiles));
    generator.addProvider(event.includeClient(), new ModLanguageProvider(output));
    generator.addProvider(event.includeServer(), blockTags);
    generator.addProvider(
        event.includeServer(),
        new ModItemTagProvider(output, registries, blockTags.contentsGetter(), existingFiles));
    generator.addProvider(event.includeServer(), new ModRecipeProvider(output));
    generator.addProvider(event.includeServer(), new ModBlockLootTableProvider(output));
  }
}
