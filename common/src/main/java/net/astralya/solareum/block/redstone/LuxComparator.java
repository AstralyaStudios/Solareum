package net.astralya.solareum.block.redstone;

import java.math.BigInteger;
import net.astralya.solareum.energy.storage.LuxContainer;
import net.astralya.solareum.energy.storage.LuxStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class LuxComparator {
  private int lastSignal = -1;

  public static int signal(long storedLux, long capacity) {
    if (storedLux <= 0 || capacity <= 0) return 0;
    if (storedLux >= capacity) return 15;
    if (storedLux <= Long.MAX_VALUE / 14) return 1 + (int) (14 * storedLux / capacity);
    return 1
        + BigInteger.valueOf(storedLux)
            .multiply(BigInteger.valueOf(14))
            .divide(BigInteger.valueOf(capacity))
            .intValue();
  }

  public static int read(Level level, BlockPos pos) {
    if (!(level.getBlockEntity(pos) instanceof LuxContainer machine)) return 0;
    LuxStorage storage = machine.getLuxStorage();
    return signal(storage.getStoredLux(), storage.getCapacity());
  }

  /** Notify neighbors outside transfers so redstone feedback cannot interrupt the debit. */
  public void update(ServerLevel level, BlockEntity machine, LuxStorage storage) {
    int signal = signal(storage.getStoredLux(), storage.getCapacity());
    if (signal == lastSignal) return;
    lastSignal = signal;
    level.updateNeighbourForOutputSignal(machine.getBlockPos(), machine.getBlockState().getBlock());
  }
}
