package net.astralya.solareum.forge.datagen;

import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.ModBlocks;
import net.minecraft.data.PackOutput;
import net.minecraftforge.client.model.generators.BlockStateProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public final class ModBlockStateProvider extends BlockStateProvider {
  public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
    super(output, Solareum.MOD_ID, existingFileHelper);
  }

  @Override
  protected void registerStatesAndModels() {
    // Multipart states, detailed block models, and the Capacitor and Conduit item
    // models are authored in common/src/main/resources.

    var baseModel = models().getExistingFile(modLoc("block/hand_crank_press/base"));
    var itemModel = models().getExistingFile(modLoc("block/hand_crank_press/item"));
    horizontalBlock(ModBlocks.HAND_CRANK_PRESS.get(), baseModel);
    simpleBlockItem(ModBlocks.HAND_CRANK_PRESS.get(), itemModel);

    var collectorModel = models().getExistingFile(modLoc("block/sunflower_collector"));
    simpleBlockItem(ModBlocks.SUNFLOWER_COLLECTOR.get(), collectorModel);

    var ovenModel = models().getExistingFile(modLoc("block/radiant_oven/radiant_oven"));
    simpleBlockItem(ModBlocks.RADIANT_OVEN.get(), ovenModel);
  }
}
