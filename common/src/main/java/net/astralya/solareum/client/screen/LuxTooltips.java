package net.astralya.solareum.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public final class LuxTooltips {
  public static final int HEADING = 0xFFAA00;
  public static final int DESCRIPTION = 0xAAAAAA;
  public static final int LABEL = 0xFFFFFF;
  public static final int STORED = 0x55FFFF;
  public static final int INPUT = 0x55FF55;
  public static final int OUTPUT = 0x5555FF;
  public static final int GENERATION = 0xFFFF55;
  public static final int CONSUMPTION = 0xFFAA00;
  public static final int DISABLED = 0xAAAAAA;
  public static final int WARNING = 0xFF5555;
  public static final int INSTRUCTION = 0x777777;

  private LuxTooltips() {}

  static String formatLux(long amount) {
    return String.format(Locale.ROOT, "%,d", amount);
  }

  public static Component text(String key, int color) {
    return Component.translatable(key).withStyle(style -> style.withColor(color));
  }

  public static Component number(long amount, int color) {
    return Component.literal(formatLux(amount)).withStyle(style -> style.withColor(color));
  }

  public static Component rate(String key, long amount, int color) {
    return Component.translatable(key, number(amount, color))
        .withStyle(style -> style.withColor(LABEL));
  }

  public static Component range(String key, long amount, long limit, int color) {
    return Component.translatable(key, number(amount, color), number(limit, color))
        .withStyle(style -> style.withColor(LABEL));
  }

  public static Component stored(String key, long stored, long capacity) {
    return range(key, stored, capacity, STORED);
  }

  public static List<Component> redstone(
      RedstoneMode mode, boolean powered, boolean permitted, String permissionKey) {
    String prefix = "gui.solareum.redstone.";
    return List.of(
        text(prefix + "title", HEADING),
        Component.empty(),
        Component.translatable(
                prefix + "mode",
                Component.translatable(prefix + "mode." + mode.getSerializedName()))
            .withStyle(style -> style.withColor(LABEL)),
        Component.translatable(
                prefix + "signal",
                Component.translatable(
                    prefix + (powered ? "signal.detected" : "signal.not_detected")))
            .withStyle(style -> style.withColor(LABEL)),
        Component.translatable(
                permissionKey,
                text(
                    prefix + (permitted ? "permission.enabled" : "permission.disabled"),
                    permitted ? LABEL : DISABLED))
            .withStyle(style -> style.withColor(LABEL)),
        Component.empty(),
        text(prefix + "cycle", INSTRUCTION));
  }

  static Component face(String directionKey, String mode) {
    Component state =
        switch (mode) {
          case "input" -> text("gui.solareum.side.input", INPUT);
          case "output" -> text("gui.solareum.side.output", OUTPUT);
          case "input_output" ->
              Component.translatable(
                  "gui.solareum.side.input_output",
                  text("gui.solareum.side.input", INPUT),
                  text("gui.solareum.side.output", OUTPUT));
          default -> text("gui.solareum.side." + mode, DISABLED);
        };
    return Component.translatable(
            "gui.solareum.side_state", Component.translatable(directionKey), state)
        .withStyle(style -> style.withColor(LABEL));
  }

  static List<Component> faces(int inputMask, int outputMask, int lockedMask) {
    List<Component> lines = new ArrayList<>(Direction.values().length);
    for (Direction face : Direction.values()) {
      int bit = 1 << face.ordinal();
      boolean input = (inputMask & bit) != 0;
      boolean output = (outputMask & bit) != 0;
      boolean locked = (lockedMask & bit) != 0;
      String mode =
          locked
              ? "locked"
              : input ? (output ? "input_output" : "input") : output ? "output" : "none";
      lines.add(face("direction.solareum." + face.getSerializedName(), mode));
    }
    return lines;
  }
}
