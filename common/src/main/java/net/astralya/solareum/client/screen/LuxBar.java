package net.astralya.solareum.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public record LuxBar(ResourceLocation texture, int u, int v, int x, int y, int width, int height) {
  public int filledHeight(long stored, long capacity) {
    return filledLength(stored, capacity, height);
  }

  public void render(GuiGraphics graphics, int left, int top, long stored, long capacity) {
    int filled = filledHeight(stored, capacity);
    if (filled == 0) return;
    int offset = height - filled;
    graphics.blit(texture, left + x, top + y + offset, u, v + offset, width, filled);
  }

  public void renderHorizontal(
      GuiGraphics graphics, int left, int top, long stored, long capacity) {
    int filled = filledLength(stored, capacity, width);
    if (filled > 0) graphics.blit(texture, left + x, top + y, u, v, filled, height);
  }

  private static int filledLength(long stored, long capacity, int length) {
    if (capacity <= 0) return 0;
    return Math.round(Mth.clamp((float) stored / capacity, 0, 1) * length);
  }

  public boolean isHovered(int left, int top, double mouseX, double mouseY) {
    return mouseX >= left + x
        && mouseX < left + x + width
        && mouseY >= top + y
        && mouseY < top + y + height;
  }

  public Component tooltip(long stored, long capacity) {
    return LuxTooltips.stored("gui.solareum.stored_lux", stored, capacity);
  }
}
