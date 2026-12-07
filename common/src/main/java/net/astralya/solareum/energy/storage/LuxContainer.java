package net.astralya.solareum.energy.storage;

import net.minecraft.core.Direction;

/** Face permissions govern external transfers. Each machine can still use its own buffer. */
public interface LuxContainer {
  enum Role {
    SOURCE,
    STORAGE,
    CONSUMER
  }

  LuxStorage getLuxStorage();

  /** Routing eligibility is separate from face permissions. */
  default Role getLuxRole() {
    return Role.CONSUMER;
  }

  /** Input permission is independent of available buffer space. */
  default boolean canReceiveLux(Direction face) {
    return false;
  }

  default boolean canExtractLux(Direction face) {
    return false;
  }

  /**
   * Simulate without changing state. On the server, actual extraction counts against the shared
   * output limit for this tick and marks storage dirty only if Lux moved.
   */
  default long extractLux(long amount, boolean simulate, Direction face) {
    return 0;
  }

  /**
   * Receive up to the requested amount within capacity and the shared input limit for this tick.
   * Simulate without changing state. Apply real receipts on the server and mark storage dirty if
   * Lux moved. Leave the sender untouched so it can debit the amount actually received.
   */
  default long receiveLux(long amount, boolean simulate, Direction face) {
    return 0;
  }
}
