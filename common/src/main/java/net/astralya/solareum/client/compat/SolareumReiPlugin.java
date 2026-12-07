package net.astralya.solareum.client.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ExclusionZones;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.astralya.solareum.block.ModBlocks;
import net.astralya.solareum.client.screen.MossCapacitorScreen;
import net.astralya.solareum.client.screen.RadiantOvenScreen;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.astralya.solareum.recipe.press.ModPressRecipes;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;

public class SolareumReiPlugin implements REIClientPlugin {
  private static final CategoryIdentifier<PressRecipeDisplay> PRESS =
      CategoryIdentifier.of(PressDisplay.ID);

  @Override
  public void registerCategories(CategoryRegistry registry) {
    registry.add(new PressCategory());
    registry.addWorkstations(PRESS, EntryStacks.of(ModBlocks.HAND_CRANK_PRESS.get()));
    registry.addWorkstations(
        CategoryIdentifier.of("minecraft:plugins/smelting"),
        EntryStacks.of(ModBlocks.RADIANT_OVEN.get()));
  }

  @Override
  public void registerDisplays(DisplayRegistry registry) {
    registry.registerRecipeFiller(
        HandCrankPressRecipe.class, ModPressRecipes.TYPE.get(), PressRecipeDisplay::new);
  }

  @Override
  public void registerExclusionZones(ExclusionZones zones) {
    zones.register(
        RadiantOvenScreen.class, screen -> List.of(rectangle(screen.diagnosticBounds())));
    zones.register(
        MossCapacitorScreen.class,
        screen -> screen.diagnosticBounds().stream().map(SolareumReiPlugin::rectangle).toList());
  }

  private static Rectangle rectangle(Rect2i bounds) {
    return new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
  }

  private static final class PressRecipeDisplay extends BasicDisplay {
    PressRecipeDisplay(HandCrankPressRecipe recipe) {
      super(
          recipe.inputs().stream()
              .map(PressDisplay::inputStacks)
              .map(EntryIngredients::ofItemStacks)
              .toList(),
          List.of(EntryIngredients.of(recipe.output().copy())),
          Optional.of(recipe.getId()));
    }

    @Override
    public CategoryIdentifier<?> getCategoryIdentifier() {
      return PRESS;
    }
  }

  private static final class PressCategory implements DisplayCategory<PressRecipeDisplay> {
    @Override
    public CategoryIdentifier<PressRecipeDisplay> getCategoryIdentifier() {
      return PRESS;
    }

    @Override
    public Component getTitle() {
      return PressDisplay.title();
    }

    @Override
    public Renderer getIcon() {
      return EntryStacks.of(ModBlocks.HAND_CRANK_PRESS.get());
    }

    @Override
    public int getDisplayWidth(PressRecipeDisplay display) {
      return 78 + (display.getInputEntries().size() - 1) * PressDisplay.INPUT_SPACING;
    }

    @Override
    public int getDisplayHeight() {
      return 36;
    }

    @Override
    public List<Widget> setupDisplay(PressRecipeDisplay display, Rectangle bounds) {
      int count = display.getInputEntries().size();
      int extra = (count - 1) * PressDisplay.INPUT_SPACING;
      int x = bounds.getCenterX() - (66 + extra) / 2;
      int y = bounds.getCenterY() - 8;
      List<Widget> widgets = new ArrayList<>();
      widgets.add(Widgets.createRecipeBase(bounds));
      for (int i = 0; i < count; i++) {
        widgets.add(
            Widgets.createSlot(new Point(x + i * PressDisplay.INPUT_SPACING, y))
                .entries(display.getInputEntries().get(i))
                .markInput());
      }
      widgets.add(Widgets.createArrow(new Point(x + 21 + extra, y - 1)));
      widgets.add(
          Widgets.createSlot(new Point(x + 50 + extra, y))
              .entries(display.getOutputEntries().get(0))
              .markOutput());
      return widgets;
    }
  }
}
