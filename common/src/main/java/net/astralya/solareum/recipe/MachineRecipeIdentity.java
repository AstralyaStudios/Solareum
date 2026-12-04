package net.astralya.solareum.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

public final class MachineRecipeIdentity {
  private MachineRecipeIdentity() {}

  public static CompoundTag capture(RecipeHolder<?> holder, HolderLookup.Provider registries) {
    var encoded =
        Recipe.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), holder.value());
    if (!(encoded.result().orElse(null) instanceof CompoundTag definition)) return null;
    CompoundTag identity = new CompoundTag();
    identity.putString("Id", holder.id().toString());
    identity.put("Definition", definition);
    return identity;
  }
}
