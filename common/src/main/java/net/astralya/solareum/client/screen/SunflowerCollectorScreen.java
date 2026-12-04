package net.astralya.solareum.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity.Environment;
import net.astralya.solareum.menu.SunflowerCollectorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class SunflowerCollectorScreen
    extends AbstractContainerScreen<SunflowerCollectorMenu> {
  private static final ResourceLocation TEXTURE =
      ResourceLocation.fromNamespaceAndPath(
          Solareum.MOD_ID, "textures/gui/sunflower_collector.png");
  private static final String KEY = "gui.solareum.collector.";
  private static final int REDSTONE_X = 130;
  private static final int REDSTONE_Y = 13;
  private static final int REDSTONE_SIZE = 18;
  private static final List<EnvironmentIcon> ENVIRONMENT_ICONS =
      List.of(
          new EnvironmentIcon(Environment.CLEAR, 114, 47, 87, 169, 8, 8),
          new EnvironmentIcon(Environment.RAIN, 127, 48, 100, 170, 8, 7),
          new EnvironmentIcon(Environment.NIGHT, 141, 47, 114, 169, 6, 8),
          new EnvironmentIcon(Environment.THUNDERSTORM, 154, 47, 127, 169, 5, 8));
  private static final LuxBar STORED_BAR = new LuxBar(TEXTURE, 4, 166, 108, 64, 59, 4);
  private static final LuxBar EFFICIENCY_BAR = new LuxBar(TEXTURE, 4, 171, 108, 72, 59, 4);

  private final InfoTextPanel info = new InfoTextPanel(11, 65, 94, 10, 16);

  public SunflowerCollectorScreen(
      SunflowerCollectorMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    imageWidth = 176;
    imageHeight = 166;
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    if (redstoneHovered(mouseX, mouseY)) {
      graphics.blit(
          TEXTURE,
          leftPos + REDSTONE_X,
          topPos + REDSTONE_Y,
          65,
          166,
          REDSTONE_SIZE,
          REDSTONE_SIZE);
    }
    info.renderArrows(graphics, leftPos, topPos, mouseX, mouseY);
    EnvironmentIcon icon = ENVIRONMENT_ICONS.get(menu.getEnvironment().ordinal());
    graphics.blit(
        TEXTURE,
        leftPos + icon.x(),
        topPos + icon.y(),
        icon.u(),
        icon.v(),
        icon.width(),
        icon.height());
    STORED_BAR.renderHorizontal(
        graphics, leftPos, topPos, menu.getStoredLux(), menu.getLuxCapacity());
    EFFICIENCY_BAR.renderHorizontal(
        graphics,
        leftPos,
        topPos,
        menu.getPotentialGeneration(),
        SunflowerCollectorBlockEntity.MAX_GENERATION);
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    info.renderText(
        graphics,
        font,
        leftPos,
        topPos,
        group(
            "stored_label",
            LuxTooltips.stored(KEY + "stored_value", menu.getStoredLux(), menu.getLuxCapacity())),
        group(
            "generation_label",
            LuxTooltips.rate(KEY + "rate_value", menu.getGeneration(), LuxTooltips.GENERATION)),
        group(
            "output_label",
            LuxTooltips.rate(KEY + "rate_value", menu.getOutput(), LuxTooltips.OUTPUT)),
        group(
            "sky_label",
            LuxTooltips.text(
                KEY + (menu.hasSkyAccess() ? "sky_open" : "sky_blocked"),
                menu.hasSkyAccess() ? LuxTooltips.LABEL : LuxTooltips.WARNING)));
  }

  private static InfoTextPanel.Group group(String key, Component value) {
    return new InfoTextPanel.Group(Component.translatable(KEY + key), value);
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (button == 0 && redstoneHovered(mouseX, mouseY) && minecraft.gameMode != null) {
      minecraft.gameMode.handleInventoryButtonClick(
          menu.containerId, SunflowerCollectorMenu.CYCLE_REDSTONE_BUTTON);
      return true;
    }
    return info.click(mouseX - leftPos, mouseY - topPos, button)
        || super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
    return info.scroll(mouseX - leftPos, mouseY - topPos, vertical)
        || super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    super.render(graphics, mouseX, mouseY, partialTick);
    renderTooltip(graphics, mouseX, mouseY);
    if (redstoneHovered(mouseX, mouseY)) {
      graphics.renderComponentTooltip(
          font,
          LuxTooltips.redstone(
              menu.getRedstoneMode(),
              menu.hasRedstoneSignal(),
              menu.isGenerationPermitted(),
              KEY + "generation_permission"),
          mouseX,
          mouseY);
    } else if (over(107, 63, 61, 6, mouseX, mouseY)) {
      graphics.renderTooltip(
          font, STORED_BAR.tooltip(menu.getStoredLux(), menu.getLuxCapacity()), mouseX, mouseY);
    } else if (over(107, 71, 61, 6, mouseX, mouseY)) {
      graphics.renderComponentTooltip(font, efficiencyTooltip(), mouseX, mouseY);
    } else {
      for (EnvironmentIcon icon : ENVIRONMENT_ICONS) {
        if (over(icon.x() - 2, 45, 12, 12, mouseX, mouseY)) {
          String environmentKey =
              KEY + "environment." + icon.environment().name().toLowerCase(Locale.ROOT);
          graphics.renderComponentTooltip(
              font,
              List.of(
                  LuxTooltips.text(environmentKey, LuxTooltips.HEADING),
                  LuxTooltips.rate(
                      KEY + "nominal_efficiency",
                      efficiency(icon.environment().generation()),
                      LuxTooltips.GENERATION)),
              mouseX,
              mouseY);
          break;
        }
      }
    }
    info.renderTooltip(graphics, font, mouseX - leftPos, mouseY - topPos, mouseX, mouseY);
  }

  private List<Component> efficiencyTooltip() {
    int potential = menu.getPotentialGeneration();
    List<Component> lines = new ArrayList<>();
    lines.add(LuxTooltips.rate(KEY + "efficiency", efficiency(potential), LuxTooltips.GENERATION));
    lines.add(LuxTooltips.rate(KEY + "potential", potential, LuxTooltips.GENERATION));
    lines.add(
        LuxTooltips.rate(KEY + "actual_generation", menu.getGeneration(), LuxTooltips.GENERATION));
    if (potential == 0) {
      if (!menu.supportsGeneration())
        lines.add(LuxTooltips.text(KEY + "no_dimension", LuxTooltips.WARNING));
      else if (!menu.hasSkyAccess())
        lines.add(LuxTooltips.text(KEY + "no_sky", LuxTooltips.WARNING));
      else lines.add(LuxTooltips.text(KEY + "no_daylight", LuxTooltips.DESCRIPTION));
    }
    return lines;
  }

  private static int efficiency(int generation) {
    return generation * 100 / SunflowerCollectorBlockEntity.MAX_GENERATION;
  }

  private record EnvironmentIcon(
      Environment environment, int x, int y, int u, int v, int width, int height) {}

  private boolean redstoneHovered(double mouseX, double mouseY) {
    return over(REDSTONE_X, REDSTONE_Y, REDSTONE_SIZE, REDSTONE_SIZE, mouseX, mouseY);
  }

  private boolean over(int x, int y, int width, int height, double mouseX, double mouseY) {
    return mouseX >= leftPos + x
        && mouseX < leftPos + x + width
        && mouseY >= topPos + y
        && mouseY < topPos + y + height;
  }
}
