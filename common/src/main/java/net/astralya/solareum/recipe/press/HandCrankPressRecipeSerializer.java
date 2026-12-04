package net.astralya.solareum.recipe.press;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Function;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe.CountedIngredient;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class HandCrankPressRecipeSerializer
    implements RecipeSerializer<HandCrankPressRecipe> {
  private static final MapCodec<CountedIngredient> INPUT_CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      Ingredient.CODEC_NONEMPTY
                          .fieldOf("ingredient")
                          .forGetter(CountedIngredient::ingredient),
                      Codec.intRange(1, 64)
                          .fieldOf("input_count")
                          .forGetter(CountedIngredient::count))
                  .apply(instance, CountedIngredient::new));

  private static final MapCodec<List<CountedIngredient>> INPUTS_CODEC =
      Codec.mapEither(
              INPUT_CODEC,
              INPUT_CODEC.codec().listOf(1, HandCrankPressRecipe.MAX_INPUTS).fieldOf("ingredients"))
          .xmap(
              inputs -> inputs.map(List::of, Function.identity()),
              inputs -> inputs.size() == 1 ? Either.left(inputs.getFirst()) : Either.right(inputs));

  private static final MapCodec<HandCrankPressRecipe> CODEC =
      RecordCodecBuilder.mapCodec(
          instance ->
              instance
                  .group(
                      INPUTS_CODEC.forGetter(HandCrankPressRecipe::inputs),
                      ItemStack.STRICT_CODEC
                          .fieldOf("output")
                          .forGetter(HandCrankPressRecipe::output))
                  .apply(instance, HandCrankPressRecipe::new));

  private static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> INPUT_STREAM_CODEC =
      StreamCodec.composite(
          Ingredient.CONTENTS_STREAM_CODEC,
          CountedIngredient::ingredient,
          ByteBufCodecs.VAR_INT,
          CountedIngredient::count,
          CountedIngredient::new);

  private static final StreamCodec<RegistryFriendlyByteBuf, HandCrankPressRecipe> STREAM_CODEC =
      StreamCodec.composite(
          INPUT_STREAM_CODEC.apply(ByteBufCodecs.list(HandCrankPressRecipe.MAX_INPUTS)),
          HandCrankPressRecipe::inputs,
          ItemStack.STREAM_CODEC,
          HandCrankPressRecipe::output,
          HandCrankPressRecipe::new);

  @Override
  public MapCodec<HandCrankPressRecipe> codec() {
    return CODEC;
  }

  @Override
  public StreamCodec<RegistryFriendlyByteBuf, HandCrankPressRecipe> streamCodec() {
    return STREAM_CODEC;
  }
}
