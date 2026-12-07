package net.astralya.solareum.recipe.press;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.List;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe.CountedIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public final class HandCrankPressRecipeSerializer
    implements RecipeSerializer<HandCrankPressRecipe> {
  @Override
  public HandCrankPressRecipe fromJson(ResourceLocation id, JsonObject json) {
    List<CountedIngredient> inputs = new ArrayList<>();
    if (json.has("ingredient") || json.has("input_count")) {
      inputs.add(readInput(json));
    } else {
      var entries = GsonHelper.getAsJsonArray(json, "ingredients");
      if (entries.isEmpty() || entries.size() > HandCrankPressRecipe.MAX_INPUTS) {
        throw new JsonSyntaxException("Invalid Press input list size: " + entries.size());
      }
      entries.forEach(
          entry -> inputs.add(readInput(GsonHelper.convertToJsonObject(entry, "input"))));
    }
    ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
    if (output.isEmpty() || output.getCount() > output.getMaxStackSize()) {
      throw new JsonSyntaxException("Invalid Press output stack");
    }
    return new HandCrankPressRecipe(id, inputs, output);
  }

  private static CountedIngredient readInput(JsonObject json) {
    int count = GsonHelper.getAsInt(json, "input_count");
    if (count < 1 || count > 64)
      throw new JsonSyntaxException("Invalid Press input count: " + count);
    return new CountedIngredient(Ingredient.fromJson(json.get("ingredient"), false), count);
  }

  @Override
  public HandCrankPressRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
    int size = buffer.readVarInt();
    if (size < 1 || size > HandCrankPressRecipe.MAX_INPUTS) {
      throw new IllegalArgumentException("Invalid Press input list size: " + size);
    }
    List<CountedIngredient> inputs = new ArrayList<>(size);
    for (int i = 0; i < size; i++) {
      inputs.add(new CountedIngredient(Ingredient.fromNetwork(buffer), buffer.readVarInt()));
    }
    ItemStack output = buffer.readItem();
    if (output.isEmpty() || output.getCount() > output.getMaxStackSize()) {
      throw new IllegalArgumentException("Invalid Press output stack");
    }
    return new HandCrankPressRecipe(id, inputs, output);
  }

  @Override
  public void toNetwork(FriendlyByteBuf buffer, HandCrankPressRecipe recipe) {
    buffer.writeVarInt(recipe.inputs().size());
    for (CountedIngredient input : recipe.inputs()) {
      input.ingredient().toNetwork(buffer);
      buffer.writeVarInt(input.count());
    }
    buffer.writeItem(recipe.output());
  }
}
