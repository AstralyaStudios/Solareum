package net.astralya.solareum.forge.datagen;

import net.astralya.solareum.Solareum;
import net.astralya.solareum.item.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public final class ModItemModelProvider extends ItemModelProvider {
  public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
    super(output, Solareum.MOD_ID, existingFileHelper);
  }

  @Override
  protected void registerModels() {
    basicItem(ModItems.BIO_FIBER.get());
    basicItem(ModItems.BIO_FIBER_SHEET.get());
    basicItem(ModItems.CONDUCTIVE_PLATE.get());
    basicItem(ModItems.PHOTOVOLTAIC_CELL.get());
    basicItem(ModItems.COPPER_COIL.get());
    basicItem(ModItems.WRENCH.get());
    basicItem(ModItems.SOLAR_JOURNAL.get());
  }
}
