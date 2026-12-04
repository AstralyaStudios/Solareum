package net.astralya.solareum.client.compat;

import java.util.Arrays;
import java.util.List;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe.CountedIngredient;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class PressDisplay {
  static final ResourceLocation ID =
      ResourceLocation.fromNamespaceAndPath(Solareum.MOD_ID, "hand_crank_press");

  static final int INPUT_SPACING = 20;

  private PressDisplay() {}

  static Component title() {
    return Component.translatable("recipe.solareum.hand_crank_press");
  }

  static List<ItemStack> inputStacks(CountedIngredient input) {
    return Arrays.stream(input.ingredient().getItems())
        .map(stack -> stack.copyWithCount(input.count()))
        .toList();
  }
}
