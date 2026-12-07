package net.astralya.solareum.client;

import static net.astralya.solareum.client.screen.LuxTooltips.CONSUMPTION;
import static net.astralya.solareum.client.screen.LuxTooltips.DESCRIPTION;
import static net.astralya.solareum.client.screen.LuxTooltips.GENERATION;
import static net.astralya.solareum.client.screen.LuxTooltips.HEADING;
import static net.astralya.solareum.client.screen.LuxTooltips.INPUT;
import static net.astralya.solareum.client.screen.LuxTooltips.INSTRUCTION;
import static net.astralya.solareum.client.screen.LuxTooltips.LABEL;
import static net.astralya.solareum.client.screen.LuxTooltips.OUTPUT;
import static net.astralya.solareum.client.screen.LuxTooltips.STORED;
import static net.astralya.solareum.client.screen.LuxTooltips.number;
import static net.astralya.solareum.client.screen.LuxTooltips.rate;
import static net.astralya.solareum.client.screen.LuxTooltips.text;

import dev.architectury.event.events.client.ClientTooltipEvent;
import java.util.ArrayList;
import java.util.List;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.entity.custom.MossCapacitorBlockEntity;
import net.astralya.solareum.block.entity.custom.RadiantOvenBlockEntity;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity.Environment;
import net.astralya.solareum.energy.network.LuxNetworkManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class SolareumItemTooltips {
  private static final String KEY = "tooltip.solareum.";

  private SolareumItemTooltips() {}

  public static void register() {
    ClientTooltipEvent.ITEM.register((stack, lines, flag) -> append(stack, lines));
  }

  private static void append(ItemStack stack, List<Component> lines) {
    var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
    if (!Solareum.MOD_ID.equals(id.getNamespace()) || lines.isEmpty()) return;
    String item = id.getPath();
    List<Component> details = new ArrayList<>();
    details.add(text(KEY + item + ".description", DESCRIPTION));
    switch (item) {
      case "sunflower_collector",
          "moss_capacitor",
          "radiant_oven",
          "vine_conduit",
          "hand_crank_press",
          "wrench" -> {
        details.add(Component.empty());
        if (Screen.hasShiftDown()) addDetails(item, details);
        else details.add(text(KEY + "hold_shift", INSTRUCTION));
      }
      default -> {}
    }
    lines.addAll(1, details);
  }

  private static void addDetails(String item, List<Component> lines) {
    switch (item) {
      case "sunflower_collector" -> {
        lines.add(text(KEY + "specifications", HEADING));
        lines.add(rate(KEY + "capacity", SunflowerCollectorBlockEntity.CAPACITY, STORED));
        lines.add(rate(KEY + "max_output", SunflowerCollectorBlockEntity.MAX_EXTRACT, OUTPUT));
        lines.add(generation("clear", Environment.CLEAR));
        lines.add(generation("rain", Environment.RAIN));
        lines.add(generation("thunderstorm", Environment.THUNDERSTORM));
        instructions(lines, true, "collector_wrench");
      }
      case "moss_capacitor" -> {
        lines.add(text(KEY + "specifications", HEADING));
        lines.add(rate(KEY + "capacity", MossCapacitorBlockEntity.CAPACITY, STORED));
        lines.add(rate(KEY + "max_input", MossCapacitorBlockEntity.MAX_RECEIVE, INPUT));
        lines.add(rate(KEY + "max_output", MossCapacitorBlockEntity.MAX_EXTRACT, OUTPUT));
        instructions(lines, true, "capacitor_wrench");
      }
      case "radiant_oven" -> {
        lines.add(text(KEY + "specifications", HEADING));
        lines.add(rate(KEY + "capacity", RadiantOvenBlockEntity.CAPACITY, STORED));
        lines.add(rate(KEY + "max_input", RadiantOvenBlockEntity.MAX_RECEIVE, INPUT));
        lines.add(
            rate(KEY + "shared_consumption", RadiantOvenBlockEntity.LUX_PER_TICK, CONSUMPTION));
        lines.add(rate(KEY + "operation_cost", RadiantOvenBlockEntity.REQUIRED_WORK, CONSUMPTION));
        lines.add(rate(KEY + "lanes", RadiantOvenBlockEntity.LANE_COUNT, LABEL));
        instructions(lines, true, "oven_hoppers", "oven_redstone");
      }
      case "vine_conduit" -> {
        lines.add(text(KEY + "specifications", HEADING));
        lines.add(rate(KEY + "network_throughput", LuxNetworkManager.MAX_THROUGHPUT, OUTPUT));
        instructions(lines, true, "conduit_wrench");
      }
      case "hand_crank_press" ->
          instructions(lines, false, "press_insert", "press_crank", "press_collect");
      case "wrench" -> instructions(lines, false, "machine_wrench", "conduit_wrench");
      default -> {}
    }
  }

  private static Component generation(String key, Environment environment) {
    return Component.translatable(
            KEY + "generation_rate",
            Component.translatable("gui.solareum.collector.environment." + key),
            number(environment.generation(), GENERATION))
        .withStyle(style -> style.withColor(LABEL));
  }

  private static void instructions(List<Component> lines, boolean afterSpecs, String... keys) {
    if (afterSpecs) lines.add(Component.empty());
    lines.add(text(KEY + "interaction", HEADING));
    for (String key : keys) lines.add(text(KEY + key, INSTRUCTION));
  }
}
