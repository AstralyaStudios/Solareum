package net.astralya.solareum.block.entity.custom;

import java.util.HashMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

final class OvenExperience {
  private static final String LEGACY_KEY = "RecipesUsed";
  private static final String COMPLETED_KEY = "CompletedExperience";
  // Keep zero-XP entries so taking the output still unlocks those recipes.
  private final Map<ResourceLocation, Double> completed = new HashMap<>();
  private final Map<ResourceLocation, Integer> legacy = new HashMap<>();

  void record(ResourceLocation recipe, double experience) {
    completed.merge(
        recipe, Double.isFinite(experience) && experience > 0 ? experience : 0, Double::sum);
  }

  boolean migrateLegacy(ToDoubleFunction<ResourceLocation> currentExperience) {
    if (legacy.isEmpty()) return false;
    legacy.forEach((id, count) -> record(id, count * currentExperience.applyAsDouble(id)));
    legacy.clear();
    return true;
  }

  Map<ResourceLocation, Double> claim() {
    if (completed.isEmpty()) return Map.of();
    var payout = Map.copyOf(completed);
    completed.clear();
    return payout;
  }

  static int round(double experience, RandomSource random) {
    if (experience >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
    int whole = (int) experience;
    double fraction = experience - whole;
    return fraction > 0 && random.nextFloat() < fraction ? whole + 1 : whole;
  }

  void save(CompoundTag tag) {
    if (!completed.isEmpty()) {
      CompoundTag saved = new CompoundTag();
      completed.forEach((id, experience) -> saved.putDouble(id.toString(), experience));
      tag.put(COMPLETED_KEY, saved);
    }
    if (!legacy.isEmpty()) {
      CompoundTag saved = new CompoundTag();
      legacy.forEach((id, count) -> saved.putInt(id.toString(), count));
      tag.put(LEGACY_KEY, saved);
    }
  }

  void load(CompoundTag tag) {
    completed.clear();
    CompoundTag saved = tag.getCompound(COMPLETED_KEY);
    for (String key : saved.getAllKeys()) {
      ResourceLocation id = ResourceLocation.tryParse(key);
      if (id != null) record(id, saved.getDouble(key));
    }
    legacy.clear();
    CompoundTag old = tag.getCompound(LEGACY_KEY);
    for (String key : old.getAllKeys()) {
      ResourceLocation id = ResourceLocation.tryParse(key);
      int count = old.getInt(key);
      if (id != null && count > 0) legacy.put(id, count);
    }
  }
}
