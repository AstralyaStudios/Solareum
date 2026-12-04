package net.astralya.solareum.recipe.press;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record HandCrankPressRecipe(List<CountedIngredient> inputs, ItemStack output)
    implements Recipe<RecipeInput> {
  public static final int MAX_INPUTS = 4;

  public HandCrankPressRecipe {
    inputs = List.copyOf(inputs);
    if (inputs.isEmpty() || inputs.size() > MAX_INPUTS) {
      throw new IllegalArgumentException("A Press recipe requires 1 to " + MAX_INPUTS + " inputs");
    }
  }

  public HandCrankPressRecipe(Ingredient ingredient, int count, ItemStack output) {
    this(List.of(new CountedIngredient(ingredient, count)), output);
  }

  public record CountedIngredient(Ingredient ingredient, int count) {
    public CountedIngredient {
      if (count < 1 || count > 64) {
        throw new IllegalArgumentException("A Press input count must be between 1 and 64");
      }
    }
  }

  public boolean fitsTray(List<ItemStack> tray) {
    if (tray.size() > MAX_INPUTS || (inputs.size() == 1 && tray.size() > 1)) return false;
    int[] present = tray.stream().mapToInt(ItemStack::getCount).toArray();
    int[] required = inputs.stream().mapToInt(CountedIngredient::count).toArray();
    boolean[][] accepted = acceptedInputs(tray);
    if (!Arrays.equals(PressIngredientAllocation.allocate(present, required, accepted), present)) {
      return false;
    }
    if (inputs.size() == 1 || Arrays.stream(present).sum() == Arrays.stream(required).sum())
      return true;

    int[] available = Arrays.copyOf(present, MAX_INPUTS);
    int[] capacity = new int[MAX_INPUTS];
    for (int i = 0; i < capacity.length; i++) capacity[i] = Math.max(64, available[i]);
    boolean[][] options = Arrays.copyOf(accepted, MAX_INPUTS);
    int vacant = tray.size();
    if (vacant == MAX_INPUTS) {
      return PressIngredientAllocation.canComplete(available, required, options, capacity);
    }

    // For an empty slot, skip alternatives that satisfy fewer requirements than another
    // alternative with the same stack capacity.
    boolean[] masks = new boolean[1 << inputs.size()];
    for (CountedIngredient input : inputs) {
      for (ItemStack alternative : input.ingredient().getItems()) {
        int mask = 0;
        for (int i = 0; i < inputs.size(); i++) {
          if (inputs.get(i).ingredient().test(alternative)) mask |= 1 << i;
        }
        if (mask != 0) masks[mask] = true;
      }
    }
    List<boolean[]> choices = new ArrayList<>();
    for (int mask = 1; mask < masks.length; mask++) {
      if (!masks[mask]) continue;
      final int candidate = mask;
      if (IntStream.range(mask + 1, masks.length)
          .anyMatch(other -> masks[other] && (other & candidate) == candidate)) continue;
      boolean[] choice = new boolean[inputs.size()];
      for (int i = 0; i < inputs.size(); i++) choice[i] = (mask & (1 << i)) != 0;
      choices.add(choice);
    }
    return canComplete(available, required, options, capacity, choices, vacant, 0);
  }

  private static boolean canComplete(
      int[] available,
      int[] required,
      boolean[][] options,
      int[] capacity,
      List<boolean[]> choices,
      int slot,
      int firstChoice) {
    if (slot == options.length) {
      return PressIngredientAllocation.canComplete(available, required, options, capacity);
    }
    for (int i = firstChoice; i < choices.size(); i++) {
      options[slot] = choices.get(i);
      if (canComplete(available, required, options, capacity, choices, slot + 1, i)) return true;
    }
    return false;
  }

  public int[] consumption(List<ItemStack> tray) {
    if (tray.size() > MAX_INPUTS) return null;
    int[] available = tray.stream().mapToInt(ItemStack::getCount).toArray();
    int[] required = inputs.stream().mapToInt(CountedIngredient::count).toArray();
    int[] counts = PressIngredientAllocation.allocate(available, required, acceptedInputs(tray));
    return Arrays.stream(counts).sum() == Arrays.stream(required).sum() ? counts : null;
  }

  private boolean[][] acceptedInputs(List<ItemStack> tray) {
    boolean[][] accepts = new boolean[tray.size()][inputs.size()];
    for (int stack = 0; stack < tray.size(); stack++) {
      for (int ingredient = 0; ingredient < inputs.size(); ingredient++) {
        accepts[stack][ingredient] = inputs.get(ingredient).ingredient().test(tray.get(stack));
      }
    }
    return accepts;
  }

  @Override
  public boolean matches(RecipeInput input, Level level) {
    return consumption(IntStream.range(0, input.size()).mapToObj(input::getItem).toList()) != null;
  }

  @Override
  public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
    return output.copy();
  }

  @Override
  public boolean canCraftInDimensions(int width, int height) {
    return true;
  }

  @Override
  public ItemStack getResultItem(HolderLookup.Provider registries) {
    return output;
  }

  @Override
  public NonNullList<Ingredient> getIngredients() {
    NonNullList<Ingredient> ingredients = NonNullList.create();
    for (CountedIngredient input : inputs) ingredients.add(input.ingredient());
    return ingredients;
  }

  @Override
  public RecipeSerializer<?> getSerializer() {
    return ModPressRecipes.SERIALIZER.get();
  }

  @Override
  public RecipeType<?> getType() {
    return ModPressRecipes.TYPE.get();
  }
}
