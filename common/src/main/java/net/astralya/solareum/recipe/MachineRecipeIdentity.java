package net.astralya.solareum.recipe;

import com.mojang.logging.LogUtils;
import io.netty.buffer.Unpooled;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.slf4j.Logger;

public final class MachineRecipeIdentity {
  private static final Logger LOGGER = LogUtils.getLogger();

  private MachineRecipeIdentity() {}

  public static CompoundTag capture(Recipe<?> recipe, RegistryAccess registries) {
    try {
      CompoundTag identity = new CompoundTag();
      identity.putString("Id", recipe.getId().toString());
      CompoundTag definition = new CompoundTag();
      identity.put("Definition", definition);
      definition.put("Result", recipe.getResultItem(registries).save(new CompoundTag()));

      if (recipe instanceof HandCrankPressRecipe press) {
        ListTag inputs = new ListTag();
        for (var input : press.inputs()) {
          CompoundTag entry = new CompoundTag();
          entry.putString("Ingredient", input.ingredient().toJson().toString());
          entry.putInt("Count", input.count());
          inputs.add(entry);
        }
        definition.put("Inputs", inputs);
      } else {
        RecipeSerializer<?> serializer = recipe.getSerializer();
        definition.putString(
            "Serializer", BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer).toString());
        if (serializer == RecipeSerializer.SMELTING_RECIPE
            && recipe instanceof AbstractCookingRecipe cooking) {
          definition.putString("Group", cooking.getGroup());
          definition.putString("Category", cooking.category().getSerializedName());
          definition.putString("Ingredient", cooking.getIngredients().get(0).toJson().toString());
          definition.putFloat("Experience", cooking.getExperience());
          definition.putInt("CookingTime", cooking.getCookingTime());
        } else {
          definition.putByteArray("Payload", networkDefinition(recipe));
        }
      }
      return identity;
    } catch (RuntimeException exception) {
      LOGGER.debug("Cannot capture machine recipe {}", recipe.getId(), exception);
      return null;
    }
  }

  @SuppressWarnings("unchecked")
  private static <T extends Recipe<?>> byte[] networkDefinition(T recipe) {
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    try {
      ((RecipeSerializer<T>) recipe.getSerializer()).toNetwork(buffer, recipe);
      byte[] definition = new byte[buffer.readableBytes()];
      buffer.readBytes(definition);
      return definition;
    } finally {
      buffer.release();
    }
  }
}
