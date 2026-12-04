package net.astralya.solareum.client.compat;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.astralya.solareum.block.ModBlocks;
import net.astralya.solareum.client.screen.MossCapacitorScreen;
import net.astralya.solareum.client.screen.RadiantOvenScreen;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.astralya.solareum.recipe.press.ModPressRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

public class SolareumJeiPlugin implements IModPlugin {
  private static final RecipeType<RecipeHolder<HandCrankPressRecipe>> PRESS =
      RecipeType.createRecipeHolderType(PressDisplay.ID);

  @Override
  public ResourceLocation getPluginUid() {
    return PressDisplay.ID;
  }

  @Override
  public void registerCategories(IRecipeCategoryRegistration registration) {
    registration.addRecipeCategories(
        new PressCategory(registration.getJeiHelpers().getGuiHelper()));
  }

  @Override
  public void registerRecipes(IRecipeRegistration registration) {
    var connection = Minecraft.getInstance().getConnection();
    if (connection != null) {
      registration.addRecipes(
          PRESS, connection.getRecipeManager().getAllRecipesFor(ModPressRecipes.TYPE.get()));
    }
  }

  @Override
  public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
    registration.addRecipeCatalysts(PRESS, ModBlocks.HAND_CRANK_PRESS.get());
    registration.addRecipeCatalysts(RecipeTypes.SMELTING, ModBlocks.RADIANT_OVEN.get());
  }

  @Override
  public void registerGuiHandlers(IGuiHandlerRegistration registration) {
    registration.addGuiContainerHandler(
        RadiantOvenScreen.class,
        new IGuiContainerHandler<RadiantOvenScreen>() {
          @Override
          public List<Rect2i> getGuiExtraAreas(RadiantOvenScreen screen) {
            return List.of(screen.diagnosticBounds());
          }
        });
    registration.addGuiContainerHandler(
        MossCapacitorScreen.class,
        new IGuiContainerHandler<MossCapacitorScreen>() {
          @Override
          public List<Rect2i> getGuiExtraAreas(MossCapacitorScreen screen) {
            return screen.diagnosticBounds();
          }
        });
  }

  private record PressCategory(IGuiHelper graphics)
      implements IRecipeCategory<RecipeHolder<HandCrankPressRecipe>> {
    @Override
    public RecipeType<RecipeHolder<HandCrankPressRecipe>> getRecipeType() {
      return PRESS;
    }

    @Override
    public Component getTitle() {
      return PressDisplay.title();
    }

    @Override
    public IDrawable getIcon() {
      return graphics.createDrawableItemStack(new ItemStack(ModBlocks.HAND_CRANK_PRESS.get()));
    }

    @Override
    public int getWidth() {
      return 70 + extraWidth(HandCrankPressRecipe.MAX_INPUTS);
    }

    @Override
    public int getHeight() {
      return 22;
    }

    @Override
    public void setRecipe(
        IRecipeLayoutBuilder builder,
        RecipeHolder<HandCrankPressRecipe> holder,
        IFocusGroup focuses) {
      HandCrankPressRecipe recipe = holder.value();
      int count = recipe.inputs().size();
      int start = startX(count);
      for (int i = 0; i < count; i++) {
        builder
            .addInputSlot(start + 2 + i * PressDisplay.INPUT_SPACING, 3)
            .setBackground(graphics.getSlotDrawable(), -1, -1)
            .addItemStacks(PressDisplay.inputStacks(recipe.inputs().get(i)));
      }
      builder
          .addOutputSlot(start + 52 + extraWidth(count), 3)
          .setBackground(graphics.getSlotDrawable(), -1, -1)
          .addItemStack(recipe.output().copy());
    }

    @Override
    public void draw(
        RecipeHolder<HandCrankPressRecipe> recipe,
        IRecipeSlotsView slots,
        GuiGraphics gui,
        double mouseX,
        double mouseY) {
      int count = recipe.value().inputs().size();
      graphics.getRecipeArrow().draw(gui, startX(count) + 23 + extraWidth(count), 2);
    }

    private int startX(int count) {
      return (getWidth() - 70 - extraWidth(count)) / 2;
    }

    private static int extraWidth(int count) {
      return (count - 1) * PressDisplay.INPUT_SPACING;
    }
  }
}
