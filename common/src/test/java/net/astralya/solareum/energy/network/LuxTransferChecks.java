package net.astralya.solareum.energy.network;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.astralya.solareum.energy.storage.LuxContainer;
import net.astralya.solareum.energy.storage.LuxStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class LuxTransferChecks {
  private LuxTransferChecks() {}

  public static void run() {
    var source = new Endpoint(LuxContainer.Role.SOURCE, 100, 20);
    var consumer = new Endpoint(LuxContainer.Role.CONSUMER, 0, 100);
    var storage = new Endpoint(LuxContainer.Role.STORAGE, 0, 100);
    check(source.extractLux(20, true, Direction.EAST) == 20);
    check(consumer.receiveLux(20, true, Direction.WEST) == 20);
    check(source.storage.getStoredLux() == 100 && consumer.storage.getStoredLux() == 0);

    check(LuxTransfer.deliver(source, Direction.EAST, consumer, Direction.WEST, 12) == 12);
    check(LuxTransfer.deliver(source, Direction.UP, storage, Direction.DOWN, 20) == 8);
    check(LuxTransfer.deliver(source, Direction.EAST, consumer, Direction.WEST, 20) == 0);
    check(
        source.storage.getStoredLux()
                + consumer.storage.getStoredLux()
                + storage.storage.getStoredLux()
            == 100);

    var anotherStorage = new Endpoint(LuxContainer.Role.STORAGE, 0, 100);
    check(LuxTransfer.deliver(storage, Direction.EAST, anotherStorage, Direction.WEST, 8) == 0);
    check(storage.storage.getStoredLux() == 8 && anotherStorage.storage.getStoredLux() == 0);
    storage.outputEnabled = false;
    check(LuxTransfer.deliver(storage, Direction.EAST, consumer, Direction.WEST, 8) == 0);
    check(storage.storage.getStoredLux() == 8 && consumer.storage.getStoredLux() == 12);
  }

  public static void cacheRebuild() throws ReflectiveOperationException {
    var constructor = LuxNetworkManager.class.getDeclaredConstructor();
    constructor.setAccessible(true);
    var manager = constructor.newInstance();
    var cache =
        LuxNetworkManager.class.getDeclaredMethod("cacheNetwork", LuxNetwork.class, long.class);
    var evict = LuxNetworkManager.class.getDeclaredMethod("remove", LuxNetwork.class);
    cache.setAccessible(true);
    evict.setAccessible(true);
    var deliveriesField = LuxNetworkManager.class.getDeclaredField("deliveries");
    deliveriesField.setAccessible(true);
    @SuppressWarnings("unchecked")
    var deliveries = (Map<BlockPos, Long>) deliveriesField.get(manager);
    var ingress = new BlockPos(15, 64, 0);
    var otherIngress = new BlockPos(16, 64, 0);
    var snapshots =
        Map.of(
            0L,
            new LuxNetwork.ChunkSnapshot(false, new WeakReference<>(null)),
            1L,
            new LuxNetwork.ChunkSnapshot(false, new WeakReference<>(null)));
    deliveries.put(ingress, 325L);
    deliveries.put(otherIngress, 75L);
    var original = new LuxNetwork(Set.of(ingress, otherIngress), List.of(), snapshots);
    cache.invoke(manager, original, 5L);
    check(original.transferred == LuxNetworkManager.MAX_THROUGHPUT);
    evict.invoke(manager, original);
    for (String name : List.of("networks", "networksByChunk")) {
      var index = LuxNetworkManager.class.getDeclaredField(name);
      index.setAccessible(true);
      check(((Map<?, ?>) index.get(manager)).isEmpty());
    }
    var split = new LuxNetwork(Set.of(ingress), List.of(), snapshots);
    cache.invoke(manager, split, 5L);
    check(split.transferred == 325);
    evict.invoke(manager, split);
    var rebuilt = new LuxNetwork(Set.of(ingress, otherIngress), List.of(), snapshots);
    cache.invoke(manager, rebuilt, 5L);
    check(rebuilt.transferred == LuxNetworkManager.MAX_THROUGHPUT);
  }

  private static void check(boolean result) {
    if (!result) throw new AssertionError("Lux transfer conservation or routing check failed");
  }

  private static final class Endpoint implements LuxContainer {
    private final LuxStorage storage = new LuxStorage(100, 100, 100);
    private final Role role;
    private long remaining;
    private boolean outputEnabled = true;

    Endpoint(Role role, long stored, long remaining) {
      this.role = role;
      this.remaining = remaining;
      storage.setStoredLux(stored);
    }

    @Override
    public LuxStorage getLuxStorage() {
      return storage;
    }

    @Override
    public Role getLuxRole() {
      return role;
    }

    @Override
    public boolean canReceiveLux(Direction face) {
      return role != Role.SOURCE;
    }

    @Override
    public boolean canExtractLux(Direction face) {
      return role != Role.CONSUMER;
    }

    @Override
    public long receiveLux(long amount, boolean simulate, Direction face) {
      return storage.receiveLux(amount, simulate);
    }

    @Override
    public long extractLux(long amount, boolean simulate, Direction face) {
      if (!outputEnabled) return 0;
      long extracted = storage.extractLux(Math.min(remaining, amount), simulate);
      if (!simulate) remaining -= extracted;
      return extracted;
    }
  }
}
