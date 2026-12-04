package net.astralya.solareum.neoforge.datagen;

import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.ModBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class ModBlockStateProvider extends BlockStateProvider {
  public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
    super(output, Solareum.MOD_ID, existingFileHelper);
  }

  @Override
  protected void registerStatesAndModels() {
    var capacitor = models().getExistingFile(modLoc("block/moss_capacitor"));
    simpleBlockItem(ModBlocks.MOSS_CAPACITOR.get(), capacitor);

    // Vine Conduit resources are authored in common/src/main/resources.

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
