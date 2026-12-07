package net.astralya.solareum.client.screen;

import java.util.List;
import net.astralya.solareum.Solareum;
import net.astralya.solareum.block.custom.MossCapacitorBlock.FaceMode;
import net.astralya.solareum.menu.MossCapacitorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class MossCapacitorScreen extends AbstractContainerScreen<MossCapacitorMenu> {
  private static final ResourceLocation TEXTURE =
      new ResourceLocation(Solareum.MOD_ID, "textures/gui/moss_capacitor.png");
  private static final String KEY = "gui.solareum.capacitor.";
  private static final int PANEL_U = 24;
  private static final int ENERGY_Y = 4;
  private static final int REDSTONE_Y = 31;
  private static final int INDICATOR_HEIGHT = 26;
  private static final LuxBar STORAGE = new LuxBar(TEXTURE, 66, 167, 105, 8, 7, 69);
  private static final LuxBar INPUT = new LuxBar(TEXTURE, 102, 168, 123, 65, 45, 4);
  private static final LuxBar OUTPUT = new LuxBar(TEXTURE, 102, 173, 123, 72, 45, 4);
  private static final List<FaceSquare> FACES =
      List.of(
          new FaceSquare(Direction.UP, 137, 11, 13, 14),
          new FaceSquare(Direction.SOUTH, 153, 11, 14, 14),
          new FaceSquare(Direction.WEST, 120, 28, 14, 14),
          new FaceSquare(Direction.NORTH, 137, 28, 13, 14),
          new FaceSquare(Direction.EAST, 153, 28, 14, 14),
          new FaceSquare(Direction.DOWN, 137, 45, 13, 13));

  private final InfoTextPanel info = new InfoTextPanel(10, 65, 94, 8, 14);

  public MossCapacitorScreen(MossCapacitorMenu menu, Inventory inventory, Component title) {
    super(menu, inventory, title);
    imageWidth = 176;
    imageHeight = 166;
  }

  public List<Rect2i> diagnosticBounds() {
    return List.of(
        new Rect2i(leftPos - PANEL_U, topPos + ENERGY_Y, PANEL_U, INDICATOR_HEIGHT),
        new Rect2i(leftPos - PANEL_U, topPos + REDSTONE_Y, PANEL_U, INDICATOR_HEIGHT));
  }

  @Override
  protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    graphics.blit(TEXTURE, leftPos, topPos, PANEL_U, 0, imageWidth, imageHeight);
    info.renderArrows(graphics, leftPos, topPos, mouseX, mouseY);
    renderIndicator(graphics, ENERGY_Y, 29, mouseX, mouseY);
    renderIndicator(graphics, REDSTONE_Y, 47, mouseX, mouseY);
    for (FaceSquare square : FACES) {
      FaceMode mode = menu.getFaceMode(square.direction());
      if (mode == FaceMode.NONE) continue;
      int u = mode == FaceMode.INPUT ? 88 : 74;
      graphics.blit(
          TEXTURE,
          leftPos + square.x(),
          topPos + square.y(),
          square.width(),
          square.height(),
          u,
          167,
          13,
          13,
          256,
          256);
    }
    STORAGE.render(graphics, leftPos, topPos, menu.getStoredLux(), menu.getLuxCapacity());
    INPUT.renderHorizontal(graphics, leftPos, topPos, menu.getInput(), menu.getMaximumInput());
    OUTPUT.renderHorizontal(graphics, leftPos, topPos, menu.getOutput(), menu.getMaximumOutput());
  }

  private void renderIndicator(GuiGraphics graphics, int y, int hoverU, int mouseX, int mouseY) {
    int x = leftPos - PANEL_U;
    graphics.blit(TEXTURE, x, topPos + y, 0, y, PANEL_U, INDICATOR_HEIGHT);
    if (over(-PANEL_U, y, PANEL_U, INDICATOR_HEIGHT, mouseX, mouseY)) {
      graphics.blit(TEXTURE, x + 4, topPos + y + 4, hoverU, 166, 18, 18);
    }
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
            "input_label",
            LuxTooltips.rate(KEY + "rate_value", menu.getInput(), LuxTooltips.INPUT)),
        group(
            "output_label",
            LuxTooltips.rate(KEY + "rate_value", menu.getOutput(), LuxTooltips.OUTPUT)),
        group("net_label", netRate("rate_value")));
  }

  private static InfoTextPanel.Group group(String key, Component value) {
    return new InfoTextPanel.Group(Component.translatable(KEY + key), value);
  }

  @Override
  protected boolean hasClickedOutside(
      double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
    if (mouseX >= guiLeft - PANEL_U
        && mouseX < guiLeft
        && mouseY >= guiTop + ENERGY_Y
        && mouseY < guiTop + REDSTONE_Y + INDICATOR_HEIGHT) return false;
    return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
  }

  @Override
  public boolean mouseClicked(double mouseX, double mouseY, int button) {
    if (button == 0 && redstoneHovered(mouseX, mouseY) && minecraft.gameMode != null) {
      minecraft.gameMode.handleInventoryButtonClick(
          menu.containerId, MossCapacitorMenu.CYCLE_REDSTONE_BUTTON);
      return true;
    }
    return info.click(mouseX - leftPos, mouseY - topPos, button)
        || super.mouseClicked(mouseX, mouseY, button);
  }

  @Override
  public boolean mouseScrolled(double mouseX, double mouseY, double vertical) {
    return info.scroll(mouseX - leftPos, mouseY - topPos, vertical)
        || super.mouseScrolled(mouseX, mouseY, vertical);
  }

  @Override
  public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    renderBackground(graphics);
    super.render(graphics, mouseX, mouseY, partialTick);
    renderTooltip(graphics, mouseX, mouseY);
    if (over(-PANEL_U, ENERGY_Y, PANEL_U, INDICATOR_HEIGHT, mouseX, mouseY)) {
      graphics.renderComponentTooltip(font, energyTooltip(), mouseX, mouseY);
    } else if (redstoneHovered(mouseX, mouseY)) {
      graphics.renderComponentTooltip(
          font,
          LuxTooltips.redstone(
              menu.getRedstoneMode(),
              menu.hasRedstoneSignal(),
              menu.isOutputPermitted(),
              KEY + "output_permission"),
          mouseX,
          mouseY);
    } else if (over(104, 7, 9, 71, mouseX, mouseY)) {
      graphics.renderTooltip(
          font, STORAGE.tooltip(menu.getStoredLux(), menu.getLuxCapacity()), mouseX, mouseY);
    } else if (over(122, 64, 47, 6, mouseX, mouseY)) {
      graphics.renderTooltip(
          font,
          LuxTooltips.range(
              KEY + "input_meter", menu.getInput(), menu.getMaximumInput(), LuxTooltips.INPUT),
          mouseX,
          mouseY);
    } else if (over(122, 71, 47, 6, mouseX, mouseY)) {
      graphics.renderTooltip(
          font,
          LuxTooltips.range(
              KEY + "output_meter", menu.getOutput(), menu.getMaximumOutput(), LuxTooltips.OUTPUT),
          mouseX,
          mouseY);
    } else if (over(156, 48, 7, 7, mouseX, mouseY)) {
      graphics.renderComponentTooltip(
          font,
          List.of(
              LuxTooltips.text(KEY + "face_configuration", LuxTooltips.HEADING),
              LuxTooltips.text(KEY + "face_description", LuxTooltips.DESCRIPTION),
              Component.empty(),
              LuxTooltips.text(KEY + "face_wrench", LuxTooltips.INSTRUCTION)),
          mouseX,
          mouseY);
    } else {
      for (FaceSquare square : FACES) {
        if (over(square.x(), square.y(), square.width(), square.height(), mouseX, mouseY)) {
          graphics.renderTooltip(font, faceTooltip(square.direction()), mouseX, mouseY);
          break;
        }
      }
    }
    info.renderTooltip(graphics, font, mouseX - leftPos, mouseY - topPos, mouseX, mouseY);
  }

  private Component faceTooltip(Direction direction) {
    String directionKey =
        switch (direction) {
          case UP -> KEY + "face_top";
          case DOWN -> KEY + "face_bottom";
          default -> "direction.solareum." + direction.getSerializedName();
        };
    return LuxTooltips.face(directionKey, menu.getFaceMode(direction).getSerializedName());
  }

  private List<Component> energyTooltip() {
    return List.of(
        LuxTooltips.text("gui.solareum.info.energy", LuxTooltips.HEADING),
        Component.empty(),
        LuxTooltips.stored("gui.solareum.stored_lux", menu.getStoredLux(), menu.getLuxCapacity()),
        LuxTooltips.range(
            KEY + "input_meter", menu.getInput(), menu.getMaximumInput(), LuxTooltips.INPUT),
        LuxTooltips.range(
            KEY + "output_meter", menu.getOutput(), menu.getMaximumOutput(), LuxTooltips.OUTPUT),
        netRate("net_rate"));
  }

  private Component netRate(String key) {
    int net = menu.getNetTransfer();
    int color = net > 0 ? LuxTooltips.INPUT : net < 0 ? LuxTooltips.WARNING : LuxTooltips.LABEL;
    Component value =
        Component.literal((net > 0 ? "+" : "") + LuxTooltips.formatLux(net))
            .withStyle(style -> style.withColor(color));
    return Component.translatable(KEY + key, value)
        .withStyle(style -> style.withColor(LuxTooltips.LABEL));
  }

  private boolean redstoneHovered(double mouseX, double mouseY) {
    return over(-PANEL_U, REDSTONE_Y, PANEL_U, INDICATOR_HEIGHT, mouseX, mouseY);
  }

  private boolean over(int x, int y, int width, int height, double mouseX, double mouseY) {
    return mouseX >= leftPos + x
        && mouseX < leftPos + x + width
        && mouseY >= topPos + y
        && mouseY < topPos + y + height;
  }

  private record FaceSquare(Direction direction, int x, int y, int width, int height) {}
}
