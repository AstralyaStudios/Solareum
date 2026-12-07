package net.astralya.solareum.block.entity.custom;

import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.astralya.solareum.energy.network.LuxTransferChecks;
import net.astralya.solareum.recipe.MachineRecipeIdentity;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe.CountedIngredient;
import net.astralya.solareum.recipe.press.HandCrankPressRecipeSerializer;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public final class StabilizationChecks {
  private StabilizationChecks() {}

  public static void main(String[] args) throws ReflectiveOperationException {
    SharedConstants.tryDetectVersion();
    Bootstrap.bootStrap();
    pressTray();
    pressSerialization();
    recipeIdentity();
    ovenExperience();
    LuxTransferChecks.run();
    LuxTransferChecks.cacheRebuild();
    System.out.println(
        "Stabilization checks passed: Press tray and serialization, recipe identity, Oven XP and Lux.");
  }

  private static void pressTray() {
    TagKey<Item> broad = TagKey.create(Registries.ITEM, id("broad"));
    BuiltInRegistries.ITEM.bindTags(
        Map.of(
            broad,
            List.of(
                Items.OAK_LEAVES.builtInRegistryHolder(),
                    Items.BIRCH_LEAVES.builtInRegistryHolder(),
                Items.JUNGLE_LEAVES.builtInRegistryHolder(),
                    Items.ACACIA_LEAVES.builtInRegistryHolder())));
    var copper = new ItemStack(Items.COPPER_INGOT);
    var redstone = new ItemStack(Items.REDSTONE);
    var stick = new ItemStack(Items.STICK);
    var oak = new ItemStack(Items.OAK_LEAVES);
    var birch = new ItemStack(Items.BIRCH_LEAVES);
    var strict =
        press(
            new CountedIngredient(Ingredient.of(broad), 4),
            input(Items.COPPER_INGOT),
            input(Items.REDSTONE),
            input(Items.STICK));
    check(strict.fitsTray(List.of(oak)), "one tag variant must fit");
    check(
        !strict.fitsTray(List.of(oak, birch)),
        "two tag variants exhaust the required distinct slots");
    check(strict.fitsTray(List.of(redstone, stick, copper)), "distinct ingredients can go first");
    check(
        strict.fitsTray(List.of(redstone, oak, stick, copper)),
        "full tray can grow existing stacks");
    check(
        strict.consumption(List.of(redstone, oak, stick, copper)) == null,
        "counts must be complete");
    check(
        Arrays.equals(
            strict.consumption(List.of(redstone, oak.copyWithCount(4), stick, copper)),
            new int[] {1, 4, 1, 1}),
        "consume exact quantities");

    var overlapping =
        press(
            new CountedIngredient(Ingredient.of(broad), 3),
            input(Items.OAK_LEAVES),
            input(Items.REDSTONE),
            input(Items.COPPER_INGOT));
    check(
        overlapping.fitsTray(List.of(birch, oak, copper, redstone)),
        "growth and reassignment can complete a full tray");
    check(
        Arrays.equals(
            overlapping.consumption(List.of(oak, birch.copyWithCount(3), redstone, copper)),
            new int[] {1, 3, 1, 1}),
        "overlapping ingredient must leave oak for the specific slot");
    check(
        overlapping.consumption(List.of(oak, birch, copper, redstone, stick)) == null,
        "oversized saved trays must not enter allocation");
    check(
        press(new CountedIngredient(Ingredient.of(broad), 4)).fitsTray(List.of(oak)),
        "legacy single-input partial stacks remain valid");
  }

  private static CountedIngredient input(Item item) {
    return new CountedIngredient(Ingredient.of(item), 1);
  }

  private static HandCrankPressRecipe press(CountedIngredient... inputs) {
    return new HandCrankPressRecipe(id("press"), List.of(inputs), new ItemStack(Items.IRON_INGOT));
  }

  private static void pressSerialization() {
    var serializer = new HandCrankPressRecipeSerializer();
    var json =
        JsonParser.parseString(
                """
        {
          "ingredients": [
            {"ingredient": {"item": "minecraft:copper_ingot"}, "input_count": 2},
            {"ingredient": {"item": "minecraft:redstone"}, "input_count": 1}
          ],
          "output": {"item": "minecraft:iron_ingot", "count": 3}
        }
        """)
            .getAsJsonObject();
    var recipe = serializer.fromJson(id("press"), json);
    FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
    try {
      serializer.toNetwork(buffer, recipe);
      var decoded = serializer.fromNetwork(recipe.getId(), buffer);
      check(decoded.getId().equals(recipe.getId()), "the packet recipe ID must survive");
      check(buffer.readableBytes() == 0, "the packet must be consumed completely");
      check(
          Arrays.equals(
              decoded.consumption(
                  List.of(new ItemStack(Items.COPPER_INGOT, 2), new ItemStack(Items.REDSTONE))),
              new int[] {2, 1}),
          "packet ingredients must preserve distinct counts");
      check(
          ItemStack.matches(decoded.output(), new ItemStack(Items.IRON_INGOT, 3)),
          "the packet must preserve the output item and count");
    } finally {
      buffer.release();
    }

    var original = MachineRecipeIdentity.capture(recipe, RegistryAccess.EMPTY);
    check(original != null, "Press recipe identity must encode");
    json.getAsJsonArray("ingredients").get(0).getAsJsonObject().addProperty("input_count", 3);
    var edited = serializer.fromJson(recipe.getId(), json);
    check(
        !original.equals(MachineRecipeIdentity.capture(edited, RegistryAccess.EMPTY)),
        "same-ID counted ingredient edits must invalidate a stroke");
  }

  private static void recipeIdentity() {
    var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    var recipe =
        MachineRecipeIdentity.capture(
            smelting("test", 0.25F, Items.IRON_INGOT), RegistryAccess.EMPTY);
    check(recipe != null, "smelting identity must encode");
    check(
        recipe
            .copy()
            .equals(
                MachineRecipeIdentity.capture(
                    smelting("test", 0.25F, Items.IRON_INGOT), RegistryAccess.EMPTY)),
        "equivalent reconstructed recipes must compare equal");
    check(
        !recipe.equals(
            MachineRecipeIdentity.capture(
                smelting("test", 0.5F, Items.IRON_INGOT), RegistryAccess.EMPTY)),
        "same-ID experience edits invalidate work");
    check(
        !recipe.equals(
            MachineRecipeIdentity.capture(
                smelting("test", 0.25F, Items.COPPER_INGOT), RegistryAccess.EMPTY)),
        "same-ID result edits invalidate work");
    check(
        !recipe.equals(
            MachineRecipeIdentity.capture(
                smelting("another", 0.25F, Items.IRON_INGOT), RegistryAccess.EMPTY)),
        "different IDs must not share progress");
  }

  private static SmeltingRecipe smelting(String id, float experience, Item result) {
    return new SmeltingRecipe(
        id(id),
        "",
        CookingBookCategory.MISC,
        Ingredient.of(Items.RAW_IRON),
        new ItemStack(result),
        experience,
        200);
  }

  private static void ovenExperience() {
    var oven = new OvenExperience();
    var edited = id("edited");
    var removed = id("removed");
    oven.record(edited, 0.25);
    oven.record(edited, 0.5);
    oven.record(removed, 1.25);

    var tag = new CompoundTag();
    oven.save(tag);
    CompoundTag old = new CompoundTag();
    old.putInt(id("legacy").toString(), 3);
    old.putInt(id("missing").toString(), 2);
    tag.put("RecipesUsed", old);
    oven.load(tag);
    check(
        oven.migrateLegacy(id -> id.equals(id("legacy")) ? 0.5 : 0), "legacy counts must migrate");
    check(!oven.migrateLegacy(id -> 100), "legacy conversion must not repeat");
    check(
        oven.claim()
            .equals(Map.of(edited, 0.75, removed, 1.25, id("legacy"), 1.5, id("missing"), 0.0)),
        "edits and missing recipes must not change captured experience");
    check(oven.claim().isEmpty(), "experience must not pay twice");
    RandomSource random = RandomSource.create(14);
    int roundedUp = 0;
    int roundedDown = 0;
    for (int i = 0; i < 100; i++) {
      int amount = OvenExperience.round(1.5, random);
      if (amount == 1) roundedDown++;
      else if (amount == 2) roundedUp++;
      else throw new AssertionError("fractional payout outside adjacent integers");
    }
    check(roundedUp > 0 && roundedDown > 0, "fractional payouts round in either direction");
  }

  private static ResourceLocation id(String path) {
    return new ResourceLocation("solareum", path);
  }

  private static void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }
}
