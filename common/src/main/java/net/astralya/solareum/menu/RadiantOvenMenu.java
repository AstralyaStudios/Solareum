package net.astralya.solareum.menu;

import net.astralya.solareum.block.entity.custom.RadiantOvenBlockEntity;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class RadiantOvenMenu extends AbstractContainerMenu {
  public static final int STORED_LUX_LOW = 0;
  public static final int STORED_LUX_HIGH = 1;
  public static final int CAPACITY_LOW = 2;
  public static final int CAPACITY_HIGH = 3;
  public static final int PROGRESS_A = 4;
  public static final int PROGRESS_B = 5;
  public static final int PROGRESS_MAX = 6;
  public static final int LOCKED_MASK = 7;
  public static final int INPUT_MASK = 8;
  public static final int LUX_INPUT = 9;
  public static final int LUX_USAGE = 10;
  public static final int REDSTONE_STATE = 11;
  public static final int DATA_COUNT = 12;
  public static final int CYCLE_REDSTONE_BUTTON = 0;
  private static final int PLAYER_START = 4;
  private static final int HOTBAR_START = 31;
  private static final int PLAYER_END = 40;
  private final Container container;
  private final ContainerData data;
  private final Level level;

  public RadiantOvenMenu(int id, Inventory inventory) {
    this(id, inventory, new SimpleContainer(4), new SimpleContainerData(DATA_COUNT));
  }

  public RadiantOvenMenu(int id, Inventory inventory, Container container, ContainerData data) {
    super(ModMenuTypes.RADIANT_OVEN.get(), id);
    checkContainerSize(container, 4);
    checkContainerDataCount(data, DATA_COUNT);
    this.container = container;
    this.data = data;
    level = inventory.player.level();
    // Keep Lane A in its original slots for inventories saved before Lane B.
    for (int lane = 0; lane < 2; lane++) {
      int y = lane == 0 ? 21 : 50;
      addSlot(
          new Slot(container, lane * 2, 49, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
              return canSmelt(stack);
            }
          });
      addSlot(
          new FurnaceResultSlot(inventory.player, container, lane * 2 + 1, 110, y) {
            @Override
            public void onTake(Player player, ItemStack stack) {
              super.onTake(player, stack);
              if (player instanceof ServerPlayer serverPlayer
                  && container instanceof RadiantOvenBlockEntity oven) {
                oven.awardSmeltingExperience(serverPlayer);
              }
            }
          });
    }
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) {
        addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
      }
    }
    for (int column = 0; column < 9; column++) {
      addSlot(new Slot(inventory, column, 8 + column * 18, 142));
    }
    addDataSlots(data);
  }

  public long getStoredLux() {
    return LuxMenuData.read(data, STORED_LUX_LOW);
  }

  public long getLuxCapacity() {
    return LuxMenuData.read(data, CAPACITY_LOW);
  }

  public int getProcessingProgress() {
    return getProcessingProgress(0);
  }

  public int getProcessingProgress(int lane) {
    if (lane < 0 || lane >= 2) throw new IndexOutOfBoundsException(lane);
    return data.get(lane == 0 ? PROGRESS_A : PROGRESS_B);
  }

  public int getMaxProcessingProgress() {
    return data.get(PROGRESS_MAX);
  }

  public int getLuxInputMask() {
    return data.get(INPUT_MASK);
  }

  public int getLuxLockedMask() {
    return data.get(LOCKED_MASK);
  }

  public int getLastCompletedLuxInput() {
    return data.get(LUX_INPUT);
  }

  public int getLastCompletedLuxConsumption() {
    return data.get(LUX_USAGE);
  }

  public RedstoneMode getRedstoneMode() {
    return LuxMenuData.redstoneMode(data.get(REDSTONE_STATE));
  }

  public boolean hasRedstoneSignal() {
    return LuxMenuData.redstoneSignalPresent(data.get(REDSTONE_STATE));
  }

  public boolean isProcessingPermitted() {
    return LuxMenuData.redstonePermitsOperation(data.get(REDSTONE_STATE));
  }

  @Override
  public boolean clickMenuButton(Player player, int buttonId) {
    if (buttonId != CYCLE_REDSTONE_BUTTON
        || !(player instanceof ServerPlayer serverPlayer)
        || player.isSpectator()
        || player.containerMenu != this
        || !(container instanceof RadiantOvenBlockEntity oven)
        || oven.getLevel() != player.level()
        || !stillValid(player)) {
      return false;
    }
    oven.cycleRedstoneMode();
    serverPlayer.playNotifySound(
        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 0.25F, 1.0F);
    return true;
  }

  private boolean canSmelt(ItemStack stack) {
    return RadiantOvenBlockEntity.canSmelt(level, stack);
  }

  private boolean moveToInputs(ItemStack stack) {
    Slot first = getSlot(0);
    Slot second = getSlot(2);
    int firstCount = first.getItem().getCount();
    int secondCount = second.getItem().getCount();
    int firstRoom = inputRoom(first, stack);
    int secondRoom = inputRoom(second, stack);

    // Plan the split first so each lane gets only one inventory update.
    int firstMoved = 0;
    int secondMoved = 0;
    while (firstMoved + secondMoved < stack.getCount()
        && (firstMoved < firstRoom || secondMoved < secondRoom)) {
      if (firstMoved < firstRoom
          && (secondMoved == secondRoom || firstCount + firstMoved <= secondCount + secondMoved)) {
        firstMoved++;
      } else {
        secondMoved++;
      }
    }
    if (firstMoved > 0) first.setByPlayer(stack.copyWithCount(firstCount + firstMoved));
    if (secondMoved > 0) second.setByPlayer(stack.copyWithCount(secondCount + secondMoved));
    stack.shrink(firstMoved + secondMoved);
    return firstMoved + secondMoved > 0;
  }

  private static int inputRoom(Slot slot, ItemStack stack) {
    ItemStack existing = slot.getItem();
    if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) return 0;
    return Math.max(0, slot.getMaxStackSize(stack) - existing.getCount());
  }

  @Override
  public boolean stillValid(Player player) {
    return container.stillValid(player);
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack original = stack.copy();
    if (index < PLAYER_START) {
      if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) return ItemStack.EMPTY;
      if (slot instanceof FurnaceResultSlot) slot.onQuickCraft(stack, original);
    } else if (canSmelt(stack)) {
      if (!moveToInputs(stack)) return ItemStack.EMPTY;
    } else if (index < HOTBAR_START) {
      if (!moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false)) return ItemStack.EMPTY;
    } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
      return ItemStack.EMPTY;
    }
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
    slot.onTake(player, stack);
    return original;
  }
}
