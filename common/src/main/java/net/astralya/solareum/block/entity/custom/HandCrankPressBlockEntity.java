package net.astralya.solareum.block.entity.custom;

import java.util.ArrayList;
import java.util.List;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.recipe.MachineRecipeIdentity;
import net.astralya.solareum.recipe.press.HandCrankPressRecipe;
import net.astralya.solareum.recipe.press.ModPressRecipes;
import net.astralya.solareum.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class HandCrankPressBlockEntity extends BlockEntity {
  public static final int STROKE_TICKS = 32;
  public static final int BOTTOM_HOLD_TICKS = 20;
  private static final int IMPACT_PARTICLE_COUNT = 8;
  private static final float CRANK_SOUND_VOLUME = 0.8F;
  private static final float IMPACT_SOUND_VOLUME = 0.8F;
  private static final float TRAY_SOUND_VOLUME = 0.5F;
  private static final float SOUND_PITCH = 1.0F;
  private static final String PROGRESS_KEY = "OperationProgress";
  private static final String TARGET_KEY = "TargetOperationProgress";
  private static final String BOTTOM_HOLD_KEY = "BottomHoldTicks";
  private static final String INPUTS_KEY = "Inputs";
  private static final String LEGACY_INPUT_KEY = "Input";
  private static final String OUTPUT_KEY = "Output";
  private static final String STROKE_RECIPE_KEY = "StrokeRecipe";
  private float operationProgress;
  private float previousOperationProgress;
  private float targetOperationProgress;
  private int bottomHoldTicks;
  private final List<ItemStack> inputs = new ArrayList<>();
  private ItemStack output = ItemStack.EMPTY;
  private CompoundTag strokeRecipe;

  public HandCrankPressBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.HAND_CRANK_PRESS.get(), pos, state);
  }

  public float getInterpolatedProgress(float partialTick) {
    return Mth.lerp(partialTick, previousOperationProgress, operationProgress);
  }

  public List<ItemStack> getTrayStacks() {
    return output.isEmpty()
        ? inputs.subList(0, Math.min(inputs.size(), HandCrankPressRecipe.MAX_INPUTS))
        : List.of(output);
  }

  public boolean isIdle() {
    return operationProgress == 0.0F && targetOperationProgress == 0.0F;
  }

  public void tick() {
    previousOperationProgress = operationProgress;
    if (bottomHoldTicks > 0) {
      if (level != null && !level.isClientSide && --bottomHoldTicks == 0) {
        targetOperationProgress = 0.0F;
        setChanged();
        sync();
      } else if (level != null && !level.isClientSide) {
        setChanged();
      }
      return;
    }
    if (operationProgress == targetOperationProgress) return;
    float step = 1.0F / STROKE_TICKS;
    operationProgress =
        Mth.clamp(
            operationProgress + Math.copySign(step, targetOperationProgress - operationProgress),
            0.0F,
            1.0F);
    if (Math.abs(operationProgress - targetOperationProgress) < step / 2.0F)
      operationProgress = targetOperationProgress;
    if (level != null && !level.isClientSide) {
      setChanged();
      if (operationProgress == 1.0F && previousOperationProgress < 1.0F) {
        bottomHoldTicks = BOTTOM_HOLD_TICKS;
        onPressImpact();
        sync();
      } else if (operationProgress == targetOperationProgress) {
        sync();
      }
    }
  }

  private int matchingStack(ItemStack held) {
    for (int i = 0; i < inputs.size(); i++) {
      ItemStack input = inputs.get(i);
      if (input.getCount() < 64 && ItemStack.isSameItemSameComponents(input, held)) return i;
    }
    return -1;
  }

  public boolean canInsert(ItemStack held) {
    if (level == null || !isIdle() || !output.isEmpty() || held.isEmpty()) return false;
    if (inputs.size() > HandCrankPressRecipe.MAX_INPUTS) return false;
    int slot = matchingStack(held);
    List<ItemStack> proposed = new ArrayList<>(inputs);
    if (slot == -1) {
      if (inputs.size() >= HandCrankPressRecipe.MAX_INPUTS) return false;
      proposed.add(held.copyWithCount(1));
    } else {
      ItemStack existing = inputs.get(slot);
      proposed.set(slot, existing.copyWithCount(existing.getCount() + 1));
    }
    return level.getRecipeManager().getAllRecipesFor(ModPressRecipes.TYPE.get()).stream()
        .anyMatch(holder -> holder.value().fitsTray(proposed));
  }

  public boolean insert(ItemStack held) {
    if (level == null || level.isClientSide || !canInsert(held)) return false;
    int slot = matchingStack(held);
    if (slot == -1) inputs.add(held.copyWithCount(1));
    else inputs.get(slot).grow(1);
    held.shrink(1);
    level.playSound(
        null,
        worldPosition,
        SoundEvents.ITEM_FRAME_ADD_ITEM,
        SoundSource.BLOCKS,
        TRAY_SOUND_VOLUME,
        SOUND_PITCH);
    changed();
    return true;
  }

  public boolean beginStroke() {
    if (level == null || level.isClientSide || !isIdle() || !output.isEmpty()) return false;
    if (inputs.isEmpty() || inputs.size() > HandCrankPressRecipe.MAX_INPUTS) return false;
    strokeRecipe = null;
    for (var holder : level.getRecipeManager().getAllRecipesFor(ModPressRecipes.TYPE.get())) {
      if (holder.value().consumption(inputs) == null) continue;
      strokeRecipe = MachineRecipeIdentity.capture(holder, level.registryAccess());
      break;
    }
    if (strokeRecipe == null) return false;
    targetOperationProgress = 1.0F;
    level.playSound(
        null,
        worldPosition,
        ModSounds.CRANK_PRESS.get(),
        SoundSource.BLOCKS,
        CRANK_SOUND_VOLUME,
        SOUND_PITCH);
    changed();
    return true;
  }

  private void onPressImpact() {
    CompoundTag selected = strokeRecipe;
    strokeRecipe = null;
    if (selected == null || !output.isEmpty() || inputs.size() > HandCrankPressRecipe.MAX_INPUTS)
      return;
    ResourceLocation id = ResourceLocation.tryParse(selected.getString("Id"));
    if (id == null) return;
    var holder = level.getRecipeManager().byKey(id).orElse(null);
    if (holder == null
        || !(holder.value() instanceof HandCrankPressRecipe recipe)
        || !selected.equals(MachineRecipeIdentity.capture(holder, level.registryAccess()))) return;
    int[] counts = recipe.consumption(inputs);
    if (counts == null) return;
    level.playSound(
        null,
        worldPosition,
        SoundEvents.ANVIL_LAND,
        SoundSource.BLOCKS,
        IMPACT_SOUND_VOLUME,
        SOUND_PITCH);
    int firstConsumed = 0;
    while (counts[firstConsumed] == 0) firstConsumed++;
    ItemStack crushed = inputs.get(firstConsumed).copyWithCount(1);
    if (level instanceof ServerLevel serverLevel) {
      var particle = new ItemParticleOption(ParticleTypes.ITEM, crushed);
      var random = serverLevel.getRandom();
      for (int i = 0; i < IMPACT_PARTICLE_COUNT; i++) {
        serverLevel.sendParticles(
            particle,
            worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.32,
            worldPosition.getY() + 4.5 / 16.0 + random.nextDouble() * 0.04,
            worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.32,
            0,
            (random.nextDouble() - 0.5) * 0.02,
            0.02 + random.nextDouble() * 0.015,
            (random.nextDouble() - 0.5) * 0.02,
            1.0);
      }
    }
    for (int i = 0; i < inputs.size(); i++) inputs.get(i).shrink(counts[i]);
    inputs.removeIf(ItemStack::isEmpty);
    output = recipe.output().copy();
    changed();
  }

  public boolean takeTrayStack(Player player) {
    if (level == null || level.isClientSide || !isIdle()) return false;
    if (!output.isEmpty()) {
      ItemStack result = output;
      output = ItemStack.EMPTY;
      give(player, result);
    } else {
      if (inputs.isEmpty()) return false;
      List<ItemStack> contents = List.copyOf(inputs);
      inputs.clear();
      for (ItemStack stack : contents) give(player, stack);
    }
    level.playSound(
        null,
        worldPosition,
        SoundEvents.ITEM_PICKUP,
        SoundSource.BLOCKS,
        TRAY_SOUND_VOLUME,
        SOUND_PITCH);
    changed();
    return true;
  }

  private void give(Player player, ItemStack stack) {
    ItemStack remaining = stack.copy();
    player.getInventory().add(remaining);
    if (!remaining.isEmpty()) Block.popResource(level, worldPosition, remaining);
  }

  public void dropContents() {
    if (level == null || level.isClientSide) return;
    for (ItemStack input : inputs) Block.popResource(level, worldPosition, input);
    if (!output.isEmpty()) Block.popResource(level, worldPosition, output);
    inputs.clear();
    output = ItemStack.EMPTY;
  }

  private void changed() {
    setChanged();
    sync();
  }

  private void sync() {
    if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    tag.putFloat(PROGRESS_KEY, operationProgress);
    tag.putFloat(TARGET_KEY, targetOperationProgress);
    tag.putInt(BOTTOM_HOLD_KEY, bottomHoldTicks);
    if (!inputs.isEmpty()) {
      ListTag tray = new ListTag();
      for (ItemStack input : inputs) tray.add(input.save(registries));
      tag.put(INPUTS_KEY, tray);
    }
    if (!output.isEmpty()) tag.put(OUTPUT_KEY, output.save(registries));
    if (strokeRecipe != null) tag.put(STROKE_RECIPE_KEY, strokeRecipe.copy());
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);
    float savedProgress = tag.getFloat(PROGRESS_KEY);
    float savedTarget = tag.getFloat(TARGET_KEY);
    if (Float.isFinite(savedProgress) && (savedTarget == 0.0F || savedTarget == 1.0F)) {
      operationProgress = Mth.clamp(savedProgress, 0.0F, 1.0F);
      targetOperationProgress = savedTarget;
      bottomHoldTicks =
          operationProgress == 1.0F && savedTarget == 1.0F
              ? Mth.clamp(tag.getInt(BOTTOM_HOLD_KEY), 0, BOTTOM_HOLD_TICKS)
              : 0;
    } else {
      operationProgress = 0;
      targetOperationProgress = 0;
      bottomHoldTicks = 0;
    }
    previousOperationProgress = operationProgress;
    strokeRecipe =
        targetOperationProgress == 1.0F
                && operationProgress < 1.0F
                && tag.contains(STROKE_RECIPE_KEY, Tag.TAG_COMPOUND)
            ? tag.getCompound(STROKE_RECIPE_KEY).copy()
            : null;
    if (operationProgress == 1.0F && targetOperationProgress == 1.0F && bottomHoldTicks == 0)
      targetOperationProgress = 0.0F;
    inputs.clear();
    if (tag.contains(INPUTS_KEY, Tag.TAG_LIST)) {
      ListTag tray = tag.getList(INPUTS_KEY, Tag.TAG_COMPOUND);
      for (int i = 0; i < tray.size(); i++) {
        ItemStack input = ItemStack.parseOptional(registries, tray.getCompound(i));
        if (!input.isEmpty()) inputs.add(input);
      }
    } else if (tag.contains(LEGACY_INPUT_KEY, Tag.TAG_COMPOUND)) {
      ItemStack input = ItemStack.parseOptional(registries, tag.getCompound(LEGACY_INPUT_KEY));
      if (!input.isEmpty()) inputs.add(input);
    }
    output =
        tag.contains(OUTPUT_KEY)
            ? ItemStack.parseOptional(registries, tag.getCompound(OUTPUT_KEY))
            : ItemStack.EMPTY;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
    return saveWithoutMetadata(registries);
  }
}
