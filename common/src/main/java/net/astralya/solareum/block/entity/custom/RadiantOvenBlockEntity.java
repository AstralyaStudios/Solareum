package net.astralya.solareum.block.entity.custom;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import net.astralya.solareum.block.custom.RadiantOvenBlock;
import net.astralya.solareum.block.custom.VineConduitBlock;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.redstone.LuxComparator;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.astralya.solareum.energy.storage.LuxContainer;
import net.astralya.solareum.energy.storage.LuxStorage;
import net.astralya.solareum.menu.LuxMenuData;
import net.astralya.solareum.menu.RadiantOvenMenu;
import net.astralya.solareum.recipe.MachineRecipeIdentity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class RadiantOvenBlockEntity extends BlockEntity
    implements WorldlyContainer, MenuProvider, LuxContainer {
  public static final long CAPACITY = 2_000;
  public static final long MAX_RECEIVE = 20;
  public static final int LUX_PER_TICK = 20;
  public static final int REQUIRED_WORK = 2_000;

  private final LuxComparator comparator = new LuxComparator();
  private final LuxStorage storage = new LuxStorage(CAPACITY, MAX_RECEIVE, LUX_PER_TICK);
  private long nativeReceiveTick = Long.MIN_VALUE;
  private long nativeReceived;
  // Menus read the previous tick while the current tick still accepts Lux.
  private final LuxSample[] luxSamples = {new LuxSample(), new LuxSample()};
  public static final int LANE_COUNT = 2;
  // Lane A keeps the original save keys and slot indices for old worlds.
  private static final String[] INPUT_KEYS = {"Input", "InputB"};
  private static final String[] OUTPUT_KEYS = {"Output", "OutputB"};
  private static final String[] WORK_KEYS = {"ProcessingWork", "ProcessingWorkB"};
  private static final int[] INPUT_SLOTS = {0, 2};
  private static final int[] INPUT_SLOTS_REVERSED = {2, 0};
  private static final int[] OUTPUT_SLOTS = {1, 3};
  private static final int[] OUTPUT_SLOTS_REVERSED = {3, 1};
  private static final int[] NO_SLOTS = {};
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final String[] RECIPE_KEYS = {"WorkRecipe", "WorkRecipeB"};
  private final Lane[] lanes = {new Lane(), new Lane()};
  private final OvenExperience experience = new OvenExperience();
  private int workCursor;
  private RedstoneMode redstoneMode = RedstoneMode.IGNORED;
  private boolean connectionsInitialized;

  private static final class LuxSample {
    long tick = Long.MIN_VALUE;
    int input;
    int consumption;
  }

  private static final class Lane {
    ItemStack input = ItemStack.EMPTY;
    ItemStack output = ItemStack.EMPTY;
    int work;
    RecipeHolder<? extends AbstractCookingRecipe> recipe;
    CompoundTag recipeIdentity;
  }

  public RadiantOvenBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.RADIANT_OVEN.get(), pos, state);
  }

  public long getStoredLux() {
    return storage.getStoredLux();
  }

  public long getLuxCapacity() {
    return storage.getCapacity();
  }

  private LuxSample recordForTick(long tick) {
    LuxSample sample = luxSamples[(int) (tick & 1)];
    if (sample.tick != tick) {
      sample.tick = tick;
      sample.input = 0;
      sample.consumption = 0;
    }
    return sample;
  }

  private int lastCompletedLux(boolean input) {
    if (!(level instanceof ServerLevel server)) return 0;
    long tick = server.getGameTime() - 1;
    LuxSample sample = luxSamples[(int) (tick & 1)];
    if (sample.tick != tick) return 0;
    return input ? sample.input : sample.consumption;
  }

  @Override
  public LuxStorage getLuxStorage() {
    return storage;
  }

  @Override
  public boolean canReceiveLux(Direction face) {
    return RadiantOvenBlock.permitsLuxInput(getBlockState(), face);
  }

  @Override
  public long receiveLux(long amount, boolean simulate, Direction face) {
    if (!(level instanceof ServerLevel serverLevel) || !canReceiveLux(face)) return 0;
    long tick = serverLevel.getGameTime();
    long receivedThisTick = nativeReceiveTick == tick ? nativeReceived : 0;
    long received = storage.receiveLux(Math.min(amount, MAX_RECEIVE - receivedThisTick), simulate);
    if (!simulate && received > 0) {
      nativeReceiveTick = tick;
      nativeReceived = receivedThisTick + received;
      recordForTick(tick).input = (int) nativeReceived;
      setChanged();
    }
    return received;
  }

  public int getProcessingProgress() {
    return getProcessingProgress(0);
  }

  public int getProcessingProgress(int lane) {
    return lanes[lane].work;
  }

  public int getMaxProcessingProgress() {
    return REQUIRED_WORK;
  }

  public boolean isProcessing() {
    return getBlockState().getValue(RadiantOvenBlock.LIT);
  }

  @Override
  public void setChanged() {
    // Mark the chunk dirty here. The ticker handles comparator notifications.
    if (level instanceof ServerLevel server) server.blockEntityChanged(worldPosition);
  }

  public void cycleRedstoneMode() {
    if (!(level instanceof ServerLevel)) return;
    redstoneMode = redstoneMode.next();
    setChanged();
  }

  private record CookingMatch(
      RecipeHolder<? extends AbstractCookingRecipe> holder, ItemStack result) {}

  public static boolean canSmelt(Level level, ItemStack stack) {
    return findRecipe(level, stack) != null;
  }

  private static CookingMatch findRecipe(Level level, ItemStack stack) {
    if (level == null || stack.isEmpty()) return null;
    SingleRecipeInput input = new SingleRecipeInput(stack);
    var holder =
        level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).orElse(null);
    if (holder == null) return null;
    ItemStack result = holder.value().assemble(input, level.registryAccess());
    return result.isEmpty() ? null : new CookingMatch(holder, result);
  }

  private boolean canAccept(Lane lane, ItemStack result) {
    if (result.getCount() > result.getMaxStackSize()) return false;
    return lane.output.isEmpty()
        || (ItemStack.isSameItemSameComponents(lane.output, result)
            && result.getCount() <= lane.output.getMaxStackSize() - lane.output.getCount());
  }

  public void serverTick() {
    if (!(level instanceof ServerLevel server)) return;
    migrateLegacyExperience(server);
    comparator.update(server, this, storage);
    if (!connectionsInitialized) {
      connectionsInitialized = true;
      // Adjacent conduits may have loaded before this oven.
      for (Direction face : Direction.values()) {
        VineConduitBlock.refresh(server, worldPosition.relative(face));
      }
    }
    CookingMatch[] ready = new CookingMatch[LANE_COUNT];
    for (int i = 0; i < LANE_COUNT; i++) {
      Lane lane = lanes[i];
      CookingMatch match = findRecipe(server, lane.input);
      if (match == null) {
        resetWork(lane);
        continue;
      }
      if (lane.work > 0 && lane.recipe != match.holder()) {
        CompoundTag identity =
            MachineRecipeIdentity.capture(match.holder(), server.registryAccess());
        if (identity == null || !identity.equals(lane.recipeIdentity)) resetWork(lane);
      }
      lane.recipe = match.holder();
      if (canAccept(lane, match.result())) ready[i] = match;
    }

    if (redstoneMode != RedstoneMode.IGNORED
        && !redstoneMode.permitsOperation(server.hasNeighborSignal(worldPosition))) {
      setLit(false);
      return;
    }

    int available = (int) storage.extractLux(LUX_PER_TICK, true);
    int[] work = allocateWork(ready, available);
    int total = work[0] + work[1];
    int consumedThisTick = (int) storage.extractLux(total, false);
    recordForTick(server.getGameTime()).consumption += consumedThisTick;
    for (int i = 0; i < LANE_COUNT; i++) {
      if (work[i] == 0) continue;
      Lane lane = lanes[i];
      if (lane.work == 0) {
        lane.recipeIdentity =
            MachineRecipeIdentity.capture(ready[i].holder(), server.registryAccess());
      }
      lane.work += work[i];
      if (lane.work == REQUIRED_WORK) {
        ItemStack result = ready[i].result();
        lane.input.shrink(1);
        if (lane.output.isEmpty()) lane.output = result.copy();
        else lane.output.grow(result.getCount());
        var completed = ready[i].holder();
        experience.record(completed.id(), completed.value().getExperience());
        resetWork(lane);
      }
    }
    if (consumedThisTick > 0) setChanged();
    setLit(consumedThisTick > 0);
  }

  private int[] allocateWork(CookingMatch[] ready, int budget) {
    int[] work = new int[LANE_COUNT];
    // Alternate one unit at a time so odd budgets are fair and a finishing lane leaves
    // the rest of the tick's budget for the other lane.
    while (budget > 0) {
      boolean assigned = false;
      for (int offset = 0; offset < LANE_COUNT; offset++) {
        int i = (workCursor + offset) % LANE_COUNT;
        if (ready[i] == null || work[i] >= REQUIRED_WORK - lanes[i].work) continue;
        work[i]++;
        budget--;
        workCursor = (i + 1) % LANE_COUNT;
        assigned = true;
        break;
      }
      if (!assigned) break;
    }
    return work;
  }

  private void resetWork(Lane lane) {
    if (lane.work != 0) {
      lane.work = 0;
      setChanged();
    }
    lane.recipe = null;
    lane.recipeIdentity = null;
  }

  private void setLit(boolean lit) {
    BlockState state = getBlockState();
    if (state.getValue(RadiantOvenBlock.LIT) != lit) {
      level.setBlock(
          worldPosition,
          state.setValue(RadiantOvenBlock.LIT, lit),
          Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
  }

  @Override
  public Component getDisplayName() {
    return Component.translatable("block.solareum.radiant_oven");
  }

  @Override
  public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
    return new RadiantOvenMenu(
        id,
        inventory,
        this,
        new ContainerData() {
          @Override
          public int get(int index) {
            return switch (index) {
              case RadiantOvenMenu.STORED_LUX_LOW -> LuxMenuData.lowWord(getStoredLux());
              case RadiantOvenMenu.STORED_LUX_HIGH -> LuxMenuData.highWord(getStoredLux());
              case RadiantOvenMenu.CAPACITY_LOW -> LuxMenuData.lowWord(getLuxCapacity());
              case RadiantOvenMenu.CAPACITY_HIGH -> LuxMenuData.highWord(getLuxCapacity());
              case RadiantOvenMenu.PROGRESS_A -> getProcessingProgress(0);
              case RadiantOvenMenu.PROGRESS_B -> getProcessingProgress(1);
              case RadiantOvenMenu.PROGRESS_MAX -> getMaxProcessingProgress();
              case RadiantOvenMenu.LOCKED_MASK -> luxLockedMask();
              case RadiantOvenMenu.INPUT_MASK -> luxInputMask();
              case RadiantOvenMenu.LUX_INPUT -> lastCompletedLux(true);
              case RadiantOvenMenu.LUX_USAGE -> lastCompletedLux(false);
              case RadiantOvenMenu.REDSTONE_STATE ->
                  LuxMenuData.encodeRedstoneState(
                      redstoneMode, level.hasNeighborSignal(worldPosition));
              default -> 0;
            };
          }

          @Override
          public void set(int index, int value) {
            // The writable copy lives in the client menu.
          }

          @Override
          public int getCount() {
            return RadiantOvenMenu.DATA_COUNT;
          }
        });
  }

  private int luxInputMask() {
    int mask = 0;
    for (Direction face : Direction.values()) {
      if (canReceiveLux(face)) mask |= 1 << face.ordinal();
    }
    return mask;
  }

  private int luxLockedMask() {
    BlockState state = getBlockState();
    int mask = 0;
    for (Direction face : Direction.values()) {
      if (RadiantOvenBlock.isLuxFaceLocked(state, face)) mask |= 1 << face.ordinal();
    }
    return mask;
  }

  @Override
  public int getContainerSize() {
    return LANE_COUNT * 2;
  }

  @Override
  public boolean isEmpty() {
    for (Lane lane : lanes) {
      if (!lane.input.isEmpty() || !lane.output.isEmpty()) return false;
    }
    return true;
  }

  private Lane laneForSlot(int slot) {
    if (slot < 0 || slot >= getContainerSize()) throw new IndexOutOfBoundsException(slot);
    return lanes[slot / 2];
  }

  @Override
  public ItemStack getItem(int slot) {
    Lane lane = laneForSlot(slot);
    return slot % 2 == 0 ? lane.input : lane.output;
  }

  @Override
  public ItemStack removeItem(int slot, int count) {
    ItemStack removed = getItem(slot).split(Math.max(0, count));
    if (!removed.isEmpty()) {
      Lane lane = laneForSlot(slot);
      if (slot % 2 == 0 && lane.input.isEmpty()) resetWork(lane);
      setChanged();
    }
    return removed;
  }

  @Override
  public ItemStack removeItemNoUpdate(int slot) {
    ItemStack stack = getItem(slot);
    Lane lane = laneForSlot(slot);
    if (slot % 2 == 0) {
      lane.input = ItemStack.EMPTY;
      resetWork(lane);
    } else lane.output = ItemStack.EMPTY;
    return stack;
  }

  @Override
  public void setItem(int slot, ItemStack stack) {
    Lane lane = laneForSlot(slot);
    stack.limitSize(getMaxStackSize(stack));
    if (slot % 2 == 0) {
      if (!ItemStack.isSameItemSameComponents(lane.input, stack)) resetWork(lane);
      lane.input = stack;
    } else lane.output = stack;
    setChanged();
  }

  private boolean isInputSlot(int slot) {
    return slot >= 0 && slot < getContainerSize() && slot % 2 == 0;
  }

  @Override
  public boolean canPlaceItem(int slot, ItemStack stack) {
    return isInputSlot(slot) && canSmelt(level, stack);
  }

  @Override
  public int[] getSlotsForFace(Direction face) {
    // Reorder the slots on each hopper attempt to share work between lanes.
    return switch (face) {
      case UP ->
          lanes[0].input.getCount() <= lanes[1].input.getCount()
              ? INPUT_SLOTS
              : INPUT_SLOTS_REVERSED;
      case DOWN ->
          lanes[0].output.getCount() >= lanes[1].output.getCount()
              ? OUTPUT_SLOTS
              : OUTPUT_SLOTS_REVERSED;
      default -> NO_SLOTS;
    };
  }

  @Override
  public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
    // The hopper checks the recipe in canPlaceItem before checking this face.
    return face == Direction.UP && isInputSlot(slot);
  }

  @Override
  public boolean canTakeItem(Container destination, int slot, ItemStack stack) {
    return isOutputSlot(slot);
  }

  @Override
  public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
    return face == Direction.DOWN && isOutputSlot(slot);
  }

  private static boolean isOutputSlot(int slot) {
    return slot == OUTPUT_SLOTS[0] || slot == OUTPUT_SLOTS[1];
  }

  @Override
  public boolean stillValid(Player player) {
    return Container.stillValidBlockEntity(this, player);
  }

  @Override
  public void clearContent() {
    for (Lane lane : lanes) {
      lane.input = ItemStack.EMPTY;
      lane.output = ItemStack.EMPTY;
      resetWork(lane);
    }
    setChanged();
  }

  public void awardSmeltingExperience(ServerPlayer player) {
    if (level != player.serverLevel()) return;
    List<RecipeHolder<?>> recipes = popSmeltingExperience(player.serverLevel(), player.position());
    player.awardRecipes(recipes);
    List<ItemStack> items =
        List.of(lanes[0].input, lanes[0].output, lanes[1].input, lanes[1].output);
    for (RecipeHolder<?> recipe : recipes) {
      player.triggerRecipeCrafted(recipe, items);
    }
  }

  private void migrateLegacyExperience(ServerLevel server) {
    boolean migrated =
        experience.migrateLegacy(
            id -> {
              var holder = server.getRecipeManager().byKey(id).orElse(null);
              if (holder != null
                  && holder.value() instanceof AbstractCookingRecipe recipe
                  && recipe.getType() == RecipeType.SMELTING) return recipe.getExperience();
              LOGGER.warn(
                  "Cannot recover legacy Radiant Oven XP at {} for missing smelting recipe {}",
                  worldPosition,
                  id);
              return 0;
            });
    if (migrated) setChanged();
  }

  private List<RecipeHolder<?>> popSmeltingExperience(ServerLevel server, Vec3 position) {
    migrateLegacyExperience(server);
    var payout = experience.claim();
    if (payout.isEmpty()) return List.of();
    setChanged();

    List<RecipeHolder<?>> awarded = new ArrayList<>();
    for (var entry : payout.entrySet()) {
      int amount = OvenExperience.round(entry.getValue(), server.random);
      if (amount > 0) ExperienceOrb.award(server, position, amount);
      var holder = server.getRecipeManager().byKey(entry.getKey()).orElse(null);
      if (holder != null && holder.value().getType() == RecipeType.SMELTING) awarded.add(holder);
    }
    return awarded;
  }

  public void dropContents() {
    if (!(level instanceof ServerLevel server)) return;
    for (int slot = 0; slot < getContainerSize(); slot++) {
      ItemStack stack = getItem(slot);
      if (!stack.isEmpty()) Block.popResource(level, worldPosition, stack);
    }
    clearContent();
    popSmeltingExperience(server, Vec3.atCenterOf(worldPosition));
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    tag.putLong("StoredLux", storage.getStoredLux());
    tag.putInt("WorkCursor", workCursor);
    experience.save(tag);
    tag.putString(RedstoneMode.NBT_KEY, redstoneMode.getSerializedName());
    for (int i = 0; i < LANE_COUNT; i++) {
      Lane lane = lanes[i];
      tag.putInt(WORK_KEYS[i], lane.work);
      if (lane.work > 0 && lane.recipeIdentity != null)
        tag.put(RECIPE_KEYS[i], lane.recipeIdentity.copy());
      if (!lane.input.isEmpty()) tag.put(INPUT_KEYS[i], lane.input.save(registries));
      if (!lane.output.isEmpty()) tag.put(OUTPUT_KEYS[i], lane.output.save(registries));
    }
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);
    redstoneMode = RedstoneMode.fromSerializedName(tag.getString(RedstoneMode.NBT_KEY));
    experience.load(tag);
    for (int i = 0; i < LANE_COUNT; i++) {
      Lane lane = lanes[i];
      ItemStack loadedInput = ItemStack.parseOptional(registries, tag.getCompound(INPUT_KEYS[i]));
      int loadedWork = Math.max(0, Math.min(REQUIRED_WORK - 1, tag.getInt(WORK_KEYS[i])));
      // A live /data edit can replace the input while leaving its saved work intact.
      if (!lane.input.isEmpty() && !ItemStack.isSameItemSameComponents(lane.input, loadedInput))
        loadedWork = 0;
      lane.input = loadedInput;
      lane.output = ItemStack.parseOptional(registries, tag.getCompound(OUTPUT_KEYS[i]));
      lane.recipeIdentity =
          tag.contains(RECIPE_KEYS[i], Tag.TAG_COMPOUND)
              ? tag.getCompound(RECIPE_KEYS[i]).copy()
              : null;
      lane.work = lane.input.isEmpty() || lane.recipeIdentity == null ? 0 : loadedWork;
      lane.recipe = null;
    }
    storage.setStoredLux(tag.getLong("StoredLux"));
    workCursor = Math.floorMod(tag.getInt("WorkCursor"), LANE_COUNT);
  }
}
