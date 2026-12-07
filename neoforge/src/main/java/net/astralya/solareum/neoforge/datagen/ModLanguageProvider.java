package net.astralya.solareum.neoforge.datagen;

import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.ModBlocks;
import net.astralya.solareum.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {
  public ModLanguageProvider(PackOutput output) {
    super(output, Solareum.MOD_ID, "en_us");
  }

  @Override
  protected void addTranslations() {
    add("itemGroup.solareum", "Solareum");

    add("recipe.solareum.hand_crank_press", "Hand Crank Press");

    add("subtitles.solareum.radiant_oven", "Radiant Oven hums");
    add("subtitles.solareum.wrench", "Wrench clicks");

    add(ModBlocks.HAND_CRANK_PRESS.get(), "Hand Crank Press");
    add(ModBlocks.SUNFLOWER_COLLECTOR.get(), "Sunflower Collector");
    add(ModBlocks.RADIANT_OVEN.get(), "Radiant Oven");
    add(ModBlocks.MOSS_CAPACITOR.get(), "Moss Capacitor");
    add(ModBlocks.VINE_CONDUIT.get(), "Vine Conduit");

    add(ModItems.BIO_FIBER.get(), "Bio-Fiber");
    add(ModItems.BIO_FIBER_SHEET.get(), "Bio-Fiber Sheet");
    add(ModItems.CONDUCTIVE_PLATE.get(), "Conductive Plate");
    add(ModItems.COPPER_COIL.get(), "Copper Coil");
    add(ModItems.PHOTOVOLTAIC_CELL.get(), "Photovoltaic Cell");
    add(ModItems.WRENCH.get(), "Wrench");
    add(ModItems.SOLAR_JOURNAL.get(), "Solar Journal");

    add(
        "tooltip.solareum.bio_fiber.description",
        "Plant fiber pressed from leaves, vines, or bamboo.");
    add(
        "tooltip.solareum.bio_fiber_sheet.description",
        "A pressed fiber sheet for crafting Lux components and machines.");
    add(
        "tooltip.solareum.conductive_plate.description",
        "An electrical component manufactured from copper and redstone.");
    add(
        "tooltip.solareum.photovoltaic_cell.description",
        "Converts sunlight into Lux as part of a solar collector.");
    add(
        "tooltip.solareum.copper_coil.description",
        "A wound copper component for crafting Lux machines.");
    add("tooltip.solareum.wrench.description", "Configures Lux ports and conduit connections.");
    add(
        "tooltip.solareum.hand_crank_press.description",
        "Presses raw materials into crafting components by hand.");
    add(
        "tooltip.solareum.sunflower_collector.description",
        "Generates Lux from daylight with access to the sky.");
    add(
        "tooltip.solareum.radiant_oven.description",
        "Uses Lux to smelt items in independent lanes.");
    add(
        "tooltip.solareum.vine_conduit.description",
        "Carries Lux between compatible machine ports.");
    add(
        "tooltip.solareum.moss_capacitor.description",
        "Stores Lux for later delivery to machines.");
    add("tooltip.solareum.hold_shift", "Hold Shift for details");
    add("tooltip.solareum.specifications", "Specifications");
    add("tooltip.solareum.interaction", "How to Use");
    add("tooltip.solareum.capacity", "Capacity: %s Lux");
    add("tooltip.solareum.max_output", "Max Output (all faces): %s Lux/t");
    add("tooltip.solareum.max_input", "Max Input (all faces): %s Lux/t");
    add("tooltip.solareum.generation_rate", "%s: %s Lux/t");
    add("tooltip.solareum.shared_consumption", "Max Processing Use (shared): %s Lux/t");
    add("tooltip.solareum.operation_cost", "Cost per Smelt: %s Lux");
    add("tooltip.solareum.lanes", "Processing Lanes: %s");
    add("tooltip.solareum.network_throughput", "Max Throughput per Connected Network: %s Lux/t");
    add(
        "tooltip.solareum.collector_wrench",
        "Use a Wrench on a horizontal face to toggle its Lux output.");
    add(
        "tooltip.solareum.capacitor_wrench",
        "Use a Wrench on a face to cycle between input, output, and none.");
    add(
        "tooltip.solareum.oven_hoppers",
        "Hoppers insert ingredients from above and extract results below.");
    add(
        "tooltip.solareum.oven_redstone",
        "Use Redstone Control in the Oven menu to conditionally pause smelting.");
    add(
        "tooltip.solareum.conduit_wrench",
        "Use a Wrench on a conduit connection to toggle automatic linking.");
    add(
        "tooltip.solareum.machine_wrench",
        "Use on a configurable machine face to change its Lux mode.");
    add(
        "tooltip.solareum.press_insert",
        "Use a valid ingredient on the press to put one item in the tray.");
    add(
        "tooltip.solareum.press_crank",
        "With an empty main hand, sneak and use the press to crank.");
    add(
        "tooltip.solareum.press_collect",
        "With an empty main hand, use the press while standing to empty the tray.");

    add("gui.solareum.info.energy", "Energy Information");
    add("gui.solareum.info.side_information", "Side Information");

    add("gui.solareum.stored_lux", "Stored Lux: %s / %s");
    add("gui.solareum.capacitor.input_meter", "Input: %s Lux/t (max %s)");
    add("gui.solareum.capacitor.output_meter", "Output: %s Lux/t (max %s)");
    add("gui.solareum.capacitor.net_rate", "Net: %s Lux/t");
    add("gui.solareum.oven.input_rate", "Input: %s Lux/t (max %s)");
    add("gui.solareum.oven.cooking_rate", "Consumption: %s Lux/t (shared max %s)");

    add("gui.solareum.redstone.title", "Redstone Control");
    add("gui.solareum.redstone.mode", "Mode: %s");
    add("gui.solareum.redstone.mode.ignored", "Ignored");
    add("gui.solareum.redstone.mode.high", "High");
    add("gui.solareum.redstone.mode.low", "Low");
    add("gui.solareum.redstone.signal", "Signal: %s");
    add("gui.solareum.redstone.signal.detected", "Detected");
    add("gui.solareum.redstone.signal.not_detected", "Not Detected");
    add("gui.solareum.redstone.permission", "Processing permission: %s");
    add("gui.solareum.collector.generation_permission", "Generation permission: %s");
    add("gui.solareum.capacitor.output_permission", "Output permission: %s");
    add("gui.solareum.redstone.permission.enabled", "Enabled");
    add("gui.solareum.redstone.permission.disabled", "Disabled");
    add("gui.solareum.redstone.cycle", "Click to change mode.");

    add("direction.solareum.down", "Down");
    add("direction.solareum.up", "Up");
    add("direction.solareum.north", "North");
    add("direction.solareum.south", "South");
    add("direction.solareum.west", "West");
    add("direction.solareum.east", "East");
    add("gui.solareum.side_state", "%s: %s");
    add("gui.solareum.side.none", "None");
    add("gui.solareum.side.input", "Input");
    add("gui.solareum.side.output", "Output");
    add("gui.solareum.side.input_output", "%1$s / %2$s");
    add("gui.solareum.side.locked", "Locked");
    add("gui.solareum.side.read_only", "Shows configured Lux faces.");
    add("gui.solareum.side.wrench", "Use the Wrench to configure machine and conduit faces.");
    add("gui.solareum.capacitor.face_top", "Top");
    add("gui.solareum.capacitor.face_bottom", "Bottom");
    add("gui.solareum.capacitor.face_configuration", "Face Configuration");
    add(
        "gui.solareum.capacitor.face_description",
        "Shows configured faces. The meters show actual flow.");
    add("gui.solareum.capacitor.face_wrench", "Use the Wrench to change the configuration.");

    add("gui.solareum.collector.environment.clear", "Clear Daylight");
    add("gui.solareum.collector.environment.rain", "Rain");
    add("gui.solareum.collector.environment.thunderstorm", "Thunderstorm");
    add("gui.solareum.collector.environment.night", "Night");
    add("gui.solareum.collector.efficiency", "Solar Efficiency: %s%%");
    add("gui.solareum.collector.nominal_efficiency", "Nominal Solar Efficiency: %s%%");
    add("gui.solareum.collector.sky_label", "Sky Access:");
    add("gui.solareum.collector.sky_open", "Unobstructed");
    add("gui.solareum.collector.sky_blocked", "Obstructed");
    add("gui.solareum.collector.no_daylight", "Solar generation requires daylight.");
    add(
        "gui.solareum.collector.no_dimension",
        "Solar generation is unavailable in this dimension.");
    add("gui.solareum.collector.no_sky", "Sky access is obstructed.");

    add("gui.solareum.collector.stored_label", "Stored Lux:");
    add("gui.solareum.collector.stored_value", "%s / %s");
    add("gui.solareum.collector.generation_label", "Generation:");
    add("gui.solareum.collector.output_label", "Output:");
    add("gui.solareum.collector.rate_value", "%s Lux/t");
    add("gui.solareum.collector.potential", "Potential Generation: %s Lux/t");
    add("gui.solareum.collector.actual_generation", "Actual Generation: %s Lux/t");
    add("gui.solareum.capacitor.stored_label", "Stored Lux:");
    add("gui.solareum.capacitor.stored_value", "%s / %s");
    add("gui.solareum.capacitor.input_label", "Input:");
    add("gui.solareum.capacitor.output_label", "Output:");
    add("gui.solareum.capacitor.net_label", "Net:");
    add("gui.solareum.capacitor.rate_value", "%s Lux/t");
    add("gui.solareum.processing", "Processing: %s%%");

    add("message.solareum.vine_conduit.side", "Vine Conduit %s: %s");
    add("message.solareum.auto", "Auto");
    add("message.solareum.disabled", "Disabled");
    add("message.solareum.moss_capacitor.input", "Lux: Input");
    add("message.solareum.moss_capacitor.none", "Lux: Disabled");
    add("message.solareum.moss_capacitor.output", "Lux: Output");
    add("message.solareum.radiant_oven.disabled", "Lux: Disabled");
    add("message.solareum.radiant_oven.input", "Lux: Input");
    add("message.solareum.radiant_oven.locked", "This face cannot be configured.");
    add("message.solareum.sunflower_collector.disabled", "Lux: Disabled");
    add("message.solareum.sunflower_collector.locked", "This face cannot be configured.");
    add("message.solareum.sunflower_collector.output", "Lux: Output");

    add("gui.solareum.text_size.decrease", "Decrease Text Size");
    add("gui.solareum.text_size.increase", "Increase Text Size");
    add("gui.solareum.text_size.scroll", "Scroll to read more.");
    add("book.solareum.solar_journal", "Solar Journal");
    add(
        "book.solareum.solar_journal.landing",
        "A workshop guide to hand fabrication and the power of sunlight.");
    add(
        "message.solareum.solar_journal.open_failed",
        "Could not open the Solar Journal. Make sure Patchouli is installed.");
  }
}
