package net.astralya.solareum.menu;

import net.astralya.solareum.block.custom.MossCapacitorBlock.FaceMode;
import net.astralya.solareum.block.entity.custom.MossCapacitorBlockEntity;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MossCapacitorMenu extends AbstractContainerMenu {
  public static final int STORED_LUX_LOW = 0;
  public static final int STORED_LUX_HIGH = 1;
  public static final int CAPACITY_LOW = 2;
  public static final int CAPACITY_HIGH = 3;
  public static final int COMPLETED_TRANSFERS = 4;
  public static final int MAX_INPUT = 5;
  public static final int MAX_OUTPUT = 6;
  public static final int INPUT_MASK = 7;
  public static final int OUTPUT_MASK = 8;
  public static final int REDSTONE_STATE = 9;
  public static final int DATA_COUNT = 10;
  public static final int CYCLE_REDSTONE_BUTTON = 0;
  private static final int RATE_BITS = 8;
  private static final int RATE_MASK = 0xFF;
  private static final int HOTBAR_START = 27;
  private static final int PLAYER_END = 36;

  private final ContainerData data;
  private final MossCapacitorBlockEntity capacitor;

  public MossCapacitorMenu(int id, Inventory inventory) {
    this(id, inventory, null, new SimpleContainerData(DATA_COUNT));
  }

  public MossCapacitorMenu(
      int id, Inventory inventory, MossCapacitorBlockEntity capacitor, ContainerData data) {
    super(ModMenuTypes.MOSS_CAPACITOR.get(), id);
    checkContainerDataCount(data, DATA_COUNT);
    this.data = data;
    this.capacitor = capacitor;
    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) {
        addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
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

  /** Pack both rates together so the net display cannot mix samples from different ticks. */
  public static int encodeCompletedTransfers(int input, int output) {
    return (short) ((output << RATE_BITS) | input);
  }

  public int getInput() {
    return data.get(COMPLETED_TRANSFERS) & RATE_MASK;
  }

  public int getOutput() {
    return (data.get(COMPLETED_TRANSFERS) >>> RATE_BITS) & RATE_MASK;
  }

  public int getNetTransfer() {
    return getInput() - getOutput();
  }

  public int getMaximumInput() {
    return data.get(MAX_INPUT);
  }

  public int getMaximumOutput() {
    return data.get(MAX_OUTPUT);
  }

  public FaceMode getFaceMode(Direction direction) {
    int bit = 1 << direction.ordinal();
    if ((data.get(INPUT_MASK) & bit) != 0) return FaceMode.INPUT;
    if ((data.get(OUTPUT_MASK) & bit) != 0) return FaceMode.OUTPUT;
    return FaceMode.NONE;
  }

  public RedstoneMode getRedstoneMode() {
    return LuxMenuData.redstoneMode(data.get(REDSTONE_STATE));
  }

  public boolean hasRedstoneSignal() {
    return LuxMenuData.redstoneSignalPresent(data.get(REDSTONE_STATE));
  }

  public boolean isOutputPermitted() {
    return LuxMenuData.redstonePermitsOperation(data.get(REDSTONE_STATE));
  }

  @Override
  public boolean clickMenuButton(Player player, int buttonId) {
    if (buttonId != CYCLE_REDSTONE_BUTTON
        || !(player instanceof ServerPlayer serverPlayer)
        || player.isSpectator()
        || player.containerMenu != this
        || capacitor == null
        || !stillValid(player)) {
      return false;
    }
    capacitor.cycleRedstoneMode();
    serverPlayer.playNotifySound(
        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 0.25F, 1.0F);
    return true;
  }

  @Override
  public boolean stillValid(Player player) {
    return capacitor == null
        || (capacitor.getLevel() == player.level()
            && Container.stillValidBlockEntity(capacitor, player));
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
    Slot slot = slots.get(index);
    if (!slot.hasItem()) return ItemStack.EMPTY;
    ItemStack stack = slot.getItem();
    ItemStack original = stack.copy();
    boolean moved =
        index < HOTBAR_START
            ? moveItemStackTo(stack, HOTBAR_START, PLAYER_END, false)
            : moveItemStackTo(stack, 0, HOTBAR_START, false);
    if (!moved) return ItemStack.EMPTY;
    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
    else slot.setChanged();
    slot.onTake(player, stack);
    return original;
  }
}
