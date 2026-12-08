package net.astralya.solareum.forge.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.function.Consumer;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.item.ModItems;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe.CountedIngredient;
import net.astralya.solareum.recipe.press.ModPressRecipes;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipeProvider extends RecipeProvider {
  public ModRecipeProvider(PackOutput output) {
    super(output);
  }

  @Override
  protected void buildRecipes(Consumer<FinishedRecipe> recipeOutput) {
    ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SOLAR_JOURNAL.get())
        .requires(Items.BOOK)
        .requires(ModItems.BIO_FIBER.get())
        .unlockedBy("has_bio_fiber", has(ModItems.BIO_FIBER.get()))
        .save(recipeOutput);

    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.PHOTOVOLTAIC_CELL.get())
        .pattern("GGG")
        .pattern("CRC")
        .pattern(" B ")
        .define('G', Items.GLASS_PANE)
        .define('C', ModItems.CONDUCTIVE_PLATE.get())
        .define('R', Items.REDSTONE)
        .define('B', ModItems.BIO_FIBER_SHEET.get())
        .unlockedBy("has_bio_fiber_sheet", has(ModItems.BIO_FIBER_SHEET.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "photovoltaic_cell"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.SUNFLOWER_COLLECTOR.get())
        .pattern("CPC")
        .pattern("GSG")
        .pattern("BOB")
        .define('C', ModItems.CONDUCTIVE_PLATE.get())
        .define('P', ModItems.PHOTOVOLTAIC_CELL.get())
        .define('G', Items.GLASS_PANE)
        .define('S', Items.SUNFLOWER)
        .define('B', ModItems.BIO_FIBER_SHEET.get())
        .define('O', ModItems.COPPER_COIL.get())
        .unlockedBy("has_photovoltaic_cell", has(ModItems.PHOTOVOLTAIC_CELL.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "sunflower_collector"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOSS_CAPACITOR.get())
        .pattern("CBC")
        .pattern("MOM")
        .pattern("CBC")
        .define('C', ModItems.CONDUCTIVE_PLATE.get())
        .define('B', ModItems.BIO_FIBER_SHEET.get())
        .define('M', Items.MOSS_BLOCK)
        .define('O', ModItems.COPPER_COIL.get())
        .unlockedBy("has_copper_coil", has(ModItems.COPPER_COIL.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "moss_capacitor"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.WRENCH.get())
        .pattern(" C ")
        .pattern(" SC")
        .pattern("C  ")
        .define('C', Items.COPPER_INGOT)
        .define('S', Items.STICK)
        .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "wrench"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.VINE_CONDUIT.get(), 8)
        .pattern(" V ")
        .pattern("CBC")
        .pattern(" V ")
        .define('C', Items.COPPER_INGOT)
        .define('V', Items.VINE)
        .define('B', ModItems.BIO_FIBER.get())
        .unlockedBy("has_bio_fiber", has(ModItems.BIO_FIBER.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "vine_conduit"));
    press(
        recipeOutput,
        "bio_fiber_from_leaves",
        Ingredient.of(ItemTags.LEAVES),
        4,
        new ItemStack(ModItems.BIO_FIBER.get()),
        "has_leaves",
        has(ItemTags.LEAVES));
    press(
        recipeOutput,
        "bio_fiber_from_vines",
        Ingredient.of(Items.VINE),
        2,
        new ItemStack(ModItems.BIO_FIBER.get()),
        "has_vine",
        has(Items.VINE));
    press(
        recipeOutput,
        "bio_fiber_from_bamboo",
        Ingredient.of(Items.BAMBOO),
        2,
        new ItemStack(ModItems.BIO_FIBER.get()),
        "has_bamboo",
        has(Items.BAMBOO));
    press(
        recipeOutput,
        "bio_fiber_sheet",
        Ingredient.of(ModItems.BIO_FIBER.get()),
        2,
        new ItemStack(ModItems.BIO_FIBER_SHEET.get()),
        "has_bio_fiber",
        has(ModItems.BIO_FIBER.get()));
    press(
        recipeOutput,
        "conductive_plate",
        List.of(
            new CountedIngredient(Ingredient.of(Items.COPPER_INGOT), 1),
            new CountedIngredient(Ingredient.of(Items.REDSTONE), 1)),
        new ItemStack(ModItems.CONDUCTIVE_PLATE.get()),
        "has_plate_materials",
        InventoryChangeTrigger.TriggerInstance.hasItems(Items.COPPER_INGOT, Items.REDSTONE));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.COPPER_COIL.get())
        .pattern("CSC")
        .define('C', ModItems.CONDUCTIVE_PLATE.get())
        .define('S', Items.STICK)
        .unlockedBy(
            "has_conductive_plate",
            InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.CONDUCTIVE_PLATE.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "copper_coil"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.RADIANT_OVEN.get())
        .pattern("CGC")
        .pattern("OFO")
        .pattern("BCB")
        .define('C', ModItems.CONDUCTIVE_PLATE.get())
        .define('G', Items.GLASS)
        .define('O', ModItems.COPPER_COIL.get())
        .define('F', Items.FURNACE)
        .define('B', ModItems.BIO_FIBER_SHEET.get())
        .unlockedBy(
            "has_conductive_plate",
            InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.CONDUCTIVE_PLATE.get()))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "radiant_oven"));
    ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HAND_CRANK_PRESS.get())
        .pattern("PCP")
        .pattern("PBP")
        .pattern(" S ")
        .define('P', ItemTags.PLANKS)
        .define('C', Items.COPPER_INGOT)
        .define('B', Items.COPPER_BLOCK)
        .define('S', Items.STICK)
        .unlockedBy(
            "has_copper_ingot", InventoryChangeTrigger.TriggerInstance.hasItems(Items.COPPER_INGOT))
        .save(recipeOutput, new ResourceLocation(Solareum.MOD_ID, "hand_crank_press"));
  }

  private static void press(
      Consumer<FinishedRecipe> output,
      String name,
      Ingredient ingredient,
      int count,
      ItemStack result,
      String unlockName,
      CriterionTriggerInstance unlock) {
    press(
        output,
        name,
        List.of(new CountedIngredient(ingredient, count)),
        result,
        unlockName,
        unlock);
  }

  private static void press(
      Consumer<FinishedRecipe> output,
      String name,
      List<CountedIngredient> inputs,
      ItemStack result,
      String unlockName,
      CriterionTriggerInstance unlock) {
    String path = "hand_crank_press/" + name;
    ResourceLocation id = new ResourceLocation(Solareum.MOD_ID, path);
    var advancement =
        Advancement.Builder.recipeAdvancement()
            .parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT)
            .addCriterion(unlockName, unlock)
            .rewards(AdvancementRewards.Builder.recipe(id));
    output.accept(
        new FinishedRecipe() {
          @Override
          public void serializeRecipeData(JsonObject json) {
            if (inputs.size() == 1) {
              writeInput(json, inputs.get(0));
            } else {
              JsonArray entries = new JsonArray();
              for (CountedIngredient input : inputs) {
                JsonObject entry = new JsonObject();
                writeInput(entry, input);
                entries.add(entry);
              }
              json.add("ingredients", entries);
            }
            JsonObject stack = new JsonObject();
            stack.addProperty("item", BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
            stack.addProperty("count", result.getCount());
            json.add("output", stack);
          }

          @Override
          public ResourceLocation getId() {
            return id;
          }

          @Override
          public RecipeSerializer<?> getType() {
            return ModPressRecipes.SERIALIZER.get();
          }

          @Override
          public JsonObject serializeAdvancement() {
            return advancement.serializeToJson();
          }

          @Override
          public ResourceLocation getAdvancementId() {
            return new ResourceLocation(Solareum.MOD_ID, "recipes/misc/" + path);
          }
        });
  }

  private static void writeInput(JsonObject json, CountedIngredient input) {
    json.add("ingredient", input.ingredient().toJson());
    json.addProperty("input_count", input.count());
  }
}
