package net.astralya.solareum.block.redstone;

import net.minecraft.util.StringRepresentable;

public enum RedstoneMode implements StringRepresentable {
  IGNORED("ignored"),
  HIGH("high"),
  LOW("low");

  public static final String NBT_KEY = "RedstoneMode";
  private static final StringRepresentable.EnumCodec<RedstoneMode> CODEC =
      StringRepresentable.fromEnum(RedstoneMode::values);

  private final String serializedName;

  RedstoneMode(String serializedName) {
    this.serializedName = serializedName;
  }

  @Override
  public String getSerializedName() {
    return serializedName;
  }

  public static RedstoneMode fromSerializedName(String name) {
    return CODEC.byName(name, IGNORED);
  }

  public boolean permitsOperation(boolean powered) {
    return switch (this) {
      case IGNORED -> true;
      case HIGH -> powered;
      case LOW -> !powered;
    };
  }

  public RedstoneMode next() {
    return switch (this) {
      case IGNORED -> HIGH;
      case HIGH -> LOW;
      case LOW -> IGNORED;
    };
  }
}
