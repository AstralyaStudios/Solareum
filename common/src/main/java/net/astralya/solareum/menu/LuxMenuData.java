package net.astralya.solareum.menu;

import net.astralya.solareum.block.redstone.RedstoneMode;
import net.minecraft.world.inventory.ContainerData;

/** Vanilla sends each menu data slot as a signed short. */
public final class LuxMenuData {
  public static final long MAX_VALUE = 0xFFFF_FFFFL;
  private static final long WORD_MASK = 0xFFFFL;

  private static final int SIGNAL_PRESENT = 1;
  private static final int OPERATION_DISABLED = 2;
  private static final int MODE_SHIFT = 2;
  private static final RedstoneMode[] REDSTONE_MODES = RedstoneMode.values();

  private LuxMenuData() {}

  /** Encodes 0 through 4,294,967,295 Lux across two slots, low word first. */
  public static int lowWord(long lux) {
    return (short) checked(lux);
  }

  public static int highWord(long lux) {
    return (short) (checked(lux) >>> 16);
  }

  public static long decode(int lowWord, int highWord) {
    return (lowWord & WORD_MASK) | ((highWord & WORD_MASK) << 16);
  }

  public static long read(ContainerData data, int lowIndex) {
    return decode(data.get(lowIndex), data.get(lowIndex + 1));
  }

  public static int encodeRedstoneState(RedstoneMode mode, boolean powered) {
    return (mode.ordinal() << MODE_SHIFT)
        | (powered ? SIGNAL_PRESENT : 0)
        | (mode.permitsOperation(powered) ? 0 : OPERATION_DISABLED);
  }

  public static RedstoneMode redstoneMode(int state) {
    int mode = state >>> MODE_SHIFT;
    return mode < REDSTONE_MODES.length ? REDSTONE_MODES[mode] : RedstoneMode.IGNORED;
  }

  public static boolean redstoneSignalPresent(int state) {
    return (state & SIGNAL_PRESENT) != 0;
  }

  public static boolean redstonePermitsOperation(int state) {
    return (state & OPERATION_DISABLED) == 0;
  }

  private static long checked(long lux) {
    if (lux < 0 || lux > MAX_VALUE) {
      throw new IllegalArgumentException("Lux quantity outside the menu data range: " + lux);
    }
    return lux;
  }
}
