package net.astralya.solareum.forge.datagen;

import java.util.List;
import java.util.Set;
import net.astralya.solareum.block.ModBlocks;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

public final class ModBlockLootTableProvider extends LootTableProvider {
  public ModBlockLootTableProvider(PackOutput output) {
    super(
        output,
        Set.of(),
        List.of(new SubProviderEntry(ModBlockLootTables::new, LootContextParamSets.BLOCK)));
  }

  private static final class ModBlockLootTables extends BlockLootSubProvider {
    private ModBlockLootTables() {
      super(Set.of(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
      dropSelf(ModBlocks.HAND_CRANK_PRESS.get());
      dropSelf(ModBlocks.SUNFLOWER_COLLECTOR.get());
      dropSelf(ModBlocks.RADIANT_OVEN.get());
      dropSelf(ModBlocks.VINE_CONDUIT.get());
      dropSelf(ModBlocks.MOSS_CAPACITOR.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
      return List.of(
          ModBlocks.HAND_CRANK_PRESS.get(),
          ModBlocks.SUNFLOWER_COLLECTOR.get(),
          ModBlocks.RADIANT_OVEN.get(),
          ModBlocks.VINE_CONDUIT.get(),
          ModBlocks.MOSS_CAPACITOR.get());
    }
  }
}
