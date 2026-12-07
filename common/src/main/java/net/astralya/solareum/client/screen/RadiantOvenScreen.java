package net.astralya.solareum.client.screen;

import java.util.ArrayList;
import java.util.List;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.entity.custom.RadiantOvenBlockEntity;
import net.astralya.solareum.menu.RadiantOvenMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class RadiantOvenScreen extends AbstractContainerScreen<RadiantOvenMenu> {
  private static final ResourceLocation TEXTURE =
      new ResourceLocation(Solareum.MOD_ID, "textures/gui/radiant_oven.png");
  // The first 24 pixels of the atlas belong to the diagnostic strip.
  private static final int PANEL_U = 24;
  private static final int PANEL_HEIGHT = 166;
  private static final int DIAGNOSTIC_HEIGHT = 84;
  // Sample the progress fill from below the main panel in the atlas.
  private static final int ARROW_U = 84;
  private static final int ARROW_V = 166;
  private static final int ARROW_WIDTH = 23;
  private static final int ARROW_HEIGHT = 6;
  private static final int PROGRESS_X = 76;
  private static final int[] PROGRESS_Y = {26, 56};
  private static final LuxBar ENERGY_BAR = new LuxBar(TEXTURE, 110, 166, 164, 13, 4, 59);

  public RadiantOvenScreen(RadiantOvenMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    imageHeight = PANEL_HEIGHT;
    titleLabelY = 6;
    inventoryLabelY = 73;
  }

  public Rect2i diagnosticBounds() {
    return new Rect2i(leftPos - PANEL_U, topPos, PANEL_U, DIAGNOSTIC_HEIGHT);
  }

  @Override
  protected void init() {
    super.init();
    titleLabelX = (imageWidth - font.width(title)) / 2;
  }

  private static float fraction(int current, int maximum) {
    return maximum <= 0 ? 0 : Mth.clamp((float) current / maximum, 0, 1);
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    graphics.blit(TEXTURE, leftPos, topPos, PANEL_U, 0, imageWidth, PANEL_HEIGHT);
    graphics.blit(TEXTURE, leftPos - PANEL_U, topPos, 0, 0, PANEL_U, DIAGNOSTIC_HEIGHT);
    InfoIndicator hovered = hoveredIndicator(mouseX, mouseY);
    if (hovered != null) {
      graphics.blit(
          TEXTURE, leftPos - PANEL_U + 4, topPos + hovered.y + 4, hovered.accentU, 166, 18, 18);
    }
    for (int lane = 0; lane < PROGRESS_Y.length; lane++) {
      int progressWidth =
          Math.round(
              fraction(menu.getProcessingProgress(lane), menu.getMaxProcessingProgress())
                  * ARROW_WIDTH);
      if (progressWidth > 0) {
        graphics.blit(
            TEXTURE,
            leftPos + PROGRESS_X,
            topPos + PROGRESS_Y[lane],
            ARROW_U,
            ARROW_V,
            progressWidth,
            ARROW_HEIGHT);
      }
    }
    ENERGY_BAR.render(graphics, leftPos, topPos, menu.getStoredLux(), menu.getLuxCapacity());
  }

  @Override
  protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
    graphics.drawString(
        font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (button == 0
        && hoveredIndicator(mouseX, mouseY) == InfoIndicator.REDSTONE
        && minecraft.gameMode != null) {
      minecraft.gameMode.handleInventoryButtonClick(
          menu.containerId, RadiantOvenMenu.CYCLE_REDSTONE_BUTTON);
      return true;
    }
    return super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  protected boolean hasClickedOutside(
      double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
    if (mouseX >= guiLeft - PANEL_U
        && mouseX < guiLeft
        && mouseY >= guiTop + 4
        && mouseY < guiTop + DIAGNOSTIC_HEIGHT) return false;
    return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    renderBackground(graphics);
    super.render(graphics, mouseX, mouseY, partialTick);
    InfoIndicator hovered = hoveredIndicator(mouseX, mouseY);
    if (hovered != null) {
      graphics.renderComponentTooltip(font, info(hovered), mouseX, mouseY);
    }
    renderTooltip(graphics, mouseX, mouseY);
    if (ENERGY_BAR.isHovered(leftPos, topPos, mouseX, mouseY)) {
      graphics.renderTooltip(
          font, ENERGY_BAR.tooltip(menu.getStoredLux(), menu.getLuxCapacity()), mouseX, mouseY);
    }
    for (int lane = 0; lane < PROGRESS_Y.length; lane++) {
      if (!isHovering(PROGRESS_X, PROGRESS_Y[lane], ARROW_WIDTH, ARROW_HEIGHT, mouseX, mouseY))
        continue;
      graphics.renderTooltip(
          font,
          LuxTooltips.rate(
              "gui.solareum.processing",
              Math.round(
                  fraction(menu.getProcessingProgress(lane), menu.getMaxProcessingProgress())
                      * 100),
              LuxTooltips.CONSUMPTION),
          mouseX,
          mouseY);
      break;
    }
  }

  private List<Component> info(InfoIndicator indicator) {
    return switch (indicator) {
      case ENERGY ->
          List.of(
              LuxTooltips.text("gui.solareum.info.energy", LuxTooltips.HEADING),
              Component.empty(),
              LuxTooltips.stored(
                  "gui.solareum.stored_lux", menu.getStoredLux(), menu.getLuxCapacity()),
              LuxTooltips.range(
                  "gui.solareum.oven.input_rate",
                  menu.getLastCompletedLuxInput(),
                  RadiantOvenBlockEntity.MAX_RECEIVE,
                  LuxTooltips.INPUT),
              LuxTooltips.range(
                  "gui.solareum.oven.cooking_rate",
                  menu.getLastCompletedLuxConsumption(),
                  RadiantOvenBlockEntity.LUX_PER_TICK,
                  LuxTooltips.CONSUMPTION));
      case REDSTONE ->
          LuxTooltips.redstone(
              menu.getRedstoneMode(),
              menu.hasRedstoneSignal(),
              menu.isProcessingPermitted(),
              "gui.solareum.redstone.permission");
      case SIDE_INFO -> {
        List<Component> lines = new ArrayList<>();
        lines.add(LuxTooltips.text("gui.solareum.info.side_information", LuxTooltips.HEADING));
        lines.add(LuxTooltips.text("gui.solareum.side.read_only", LuxTooltips.DESCRIPTION));
        lines.add(Component.empty());
        lines.addAll(LuxTooltips.faces(menu.getLuxInputMask(), 0, menu.getLuxLockedMask()));
        lines.add(Component.empty());
        lines.add(LuxTooltips.text("gui.solareum.side.wrench", LuxTooltips.INSTRUCTION));
        yield lines;
      }
    };
  }

  private InfoIndicator hoveredIndicator(double mouseX, double mouseY) {
    if (mouseX < leftPos - PANEL_U || mouseX >= leftPos) return null;
    for (InfoIndicator indicator : InfoIndicator.values()) {
      if (mouseY >= topPos + indicator.y && mouseY < topPos + indicator.y + 26) {
        return indicator;
      }
    }
    return null;
  }

  private enum InfoIndicator {
    ENERGY(4, 29),
    REDSTONE(31, 47),
    SIDE_INFO(58, 65);

    final int y;
    final int accentU;

    InfoIndicator(int y, int accentU) {
      this.y = y;
      this.accentU = accentU;
    }
  }
}
