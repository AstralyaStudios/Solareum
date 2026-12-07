package net.astralya.solareum.menu;

import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity.Environment;
import net.astralya.solareum.block.redstone.RedstoneMode;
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

public final class SunflowerCollectorMenu extends AbstractContainerMenu {
  public static final int STORED_LUX_LOW = 0;
  public static final int STORED_LUX_HIGH = 1;
  public static final int CAPACITY_LOW = 2;
  public static final int CAPACITY_HIGH = 3;
  public static final int GENERATION = 4;
  public static final int OUTPUT = 5;
  public static final int SKY_ACCESS = 6;
  public static final int ENVIRONMENT = 7;
  public static final int POTENTIAL_GENERATION = 8;
  public static final int SUPPORTED_DIMENSION = 9;
  public static final int REDSTONE_STATE = 10;
  public static final int DATA_COUNT = 11;
  public static final int CYCLE_REDSTONE_BUTTON = 0;
  private static final int HOTBAR_START = 27;
  private static final int PLAYER_END = 36;
  private static final Environment[] ENVIRONMENTS = Environment.values();

  private final ContainerData data;
  private final SunflowerCollectorBlockEntity collector;

  public SunflowerCollectorMenu(int id, Inventory inventory) {
    this(id, inventory, null, new SimpleContainerData(DATA_COUNT));
  }

  public SunflowerCollectorMenu(
      int id, Inventory inventory, SunflowerCollectorBlockEntity collector, ContainerData data) {
    super(ModMenuTypes.SUNFLOWER_COLLECTOR.get(), id);
    checkContainerDataCount(data, DATA_COUNT);
    this.data = data;
    this.collector = collector;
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

  public int getGeneration() {
    return data.get(GENERATION);
  }

  public int getOutput() {
    return data.get(OUTPUT);
  }

  public boolean hasSkyAccess() {
    return data.get(SKY_ACCESS) != 0;
  }

  public Environment getEnvironment() {
    return ENVIRONMENTS[data.get(ENVIRONMENT)];
  }

  public int getPotentialGeneration() {
    return data.get(POTENTIAL_GENERATION);
  }

  public boolean supportsGeneration() {
    return data.get(SUPPORTED_DIMENSION) != 0;
  }

  public RedstoneMode getRedstoneMode() {
    return LuxMenuData.redstoneMode(data.get(REDSTONE_STATE));
  }

  public boolean hasRedstoneSignal() {
    return LuxMenuData.redstoneSignalPresent(data.get(REDSTONE_STATE));
  }

  public boolean isGenerationPermitted() {
    return LuxMenuData.redstonePermitsOperation(data.get(REDSTONE_STATE));
  }

  @Override
  public boolean clickMenuButton(Player player, int buttonId) {
    if (buttonId != CYCLE_REDSTONE_BUTTON
        || !(player instanceof ServerPlayer serverPlayer)
        || player.isSpectator()
        || player.containerMenu != this
        || collector == null
        || !stillValid(player)) {
      return false;
    }
    collector.cycleRedstoneMode();
    serverPlayer.playNotifySound(
        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 0.25F, 1.0F);
    return true;
  }

  @Override
  public boolean stillValid(Player player) {
    return collector == null
        || (collector.getLevel() == player.level()
            && Container.stillValidBlockEntity(collector, player));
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
