package net.astralya.solareum.client.compat;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.astralya.solareum.block.ModBlocks;
import net.astralya.solareum.client.screen.MossCapacitorScreen;
import net.astralya.solareum.client.screen.RadiantOvenScreen;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.astralya.solareum.recipe.press.ModPressRecipes;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

public class SolareumEmiPlugin implements EmiPlugin {
  @Override
  public void register(EmiRegistry registry) {
    EmiStack press = EmiStack.of(ModBlocks.HAND_CRANK_PRESS.get());
    EmiRecipeCategory category =
        new EmiRecipeCategory(PressDisplay.ID, press) {
          @Override
          public Component getName() {
            return PressDisplay.title();
          }
        };
    registry.addCategory(category);
    registry.addWorkstation(category, press);
    registry.addWorkstation(
        VanillaEmiRecipeCategories.SMELTING, EmiStack.of(ModBlocks.RADIANT_OVEN.get()));

    for (var holder : registry.getRecipeManager().getAllRecipesFor(ModPressRecipes.TYPE.get())) {
      registry.addRecipe(new PressRecipe(category, holder));
    }

    registry.addExclusionArea(
        RadiantOvenScreen.class,
        (screen, areas) -> areas.accept(bounds(screen.diagnosticBounds())));
    registry.addExclusionArea(
        MossCapacitorScreen.class,
        (screen, areas) -> screen.diagnosticBounds().forEach(area -> areas.accept(bounds(area))));
  }

  private static Bounds bounds(Rect2i area) {
    return new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight());
  }

  private static final class PressRecipe extends BasicEmiRecipe {
    PressRecipe(EmiRecipeCategory category, RecipeHolder<HandCrankPressRecipe> holder) {
      super(
          category,
          holder.id(),
          70 + (holder.value().inputs().size() - 1) * PressDisplay.INPUT_SPACING,
          22);
      HandCrankPressRecipe recipe = holder.value();
      inputs =
          recipe.inputs().stream()
              .map(input -> EmiIngredient.of(input.ingredient(), input.count()))
              .toList();
      outputs = List.of(EmiStack.of(recipe.output().copy()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
      for (int i = 0; i < inputs.size(); i++) {
        widgets.addSlot(inputs.get(i), 1 + i * PressDisplay.INPUT_SPACING, 2);
      }
      int extra = (inputs.size() - 1) * PressDisplay.INPUT_SPACING;
      widgets.addTexture(EmiTexture.EMPTY_ARROW, 23 + extra, 2);
      widgets.addSlot(outputs.getFirst(), 51 + extra, 2).recipeContext(this);
    }
  }
}
