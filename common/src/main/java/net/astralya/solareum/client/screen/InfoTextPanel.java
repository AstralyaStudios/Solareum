package net.astralya.solareum.client.screen;

import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.slf4j.Logger;

final class InfoTextPanel {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final float[] SCALES = {0.50F, 0.75F, 1.00F};
  private static final int DEFAULT_LEVEL = 1;
  private static final int TEXT_X = 11;
  private static final int TEXT_WIDTH = 86;
  private static final int ARROW_WIDTH = 5;
  private static final int ARROW_HEIGHT = 4;
  private static final String KEY = "gui.solareum.text_size.";
  private static int level = loadLevel();

  private final int textY;
  private final int textHeight;
  private final int arrowX;
  private final int upY;
  private final int downY;
  private int maxScroll;
  private int scroll;

  InfoTextPanel(int textY, int textHeight, int arrowX, int upY, int downY) {
    this.textY = textY;
    this.textHeight = textHeight;
    this.arrowX = arrowX;
    this.upY = upY;
    this.downY = downY;
  }

  record Group(Component label, Component value) {}

  void renderText(GuiGraphics graphics, Font font, int left, int top, Group... groups) {
    float scale = SCALES[level];
    float lineStep = level == DEFAULT_LEVEL ? 7 : font.lineHeight * scale;
    List<List<FormattedCharSequence>> lines = new ArrayList<>(groups.length);
    int lineCount = 0;
    for (int i = 0; i < groups.length; i++) {
      Group group = groups[i];
      int width = (int) ((i == 0 ? arrowX - TEXT_X - 2 : TEXT_WIDTH) / scale);
      List<FormattedCharSequence> groupLines = new ArrayList<>();
      Component joined = group.label().copy().append(" ").append(group.value());
      if (level == 2 && font.width(joined) <= width) {
        groupLines.add(joined.getVisualOrderText());
      } else {
        groupLines.addAll(font.split(group.label(), width));
        groupLines.addAll(font.split(group.value(), width));
      }
      lines.add(groupLines);
      lineCount += groupLines.size();
    }

    int gaps = groups.length - 1;
    float gap = Math.max(0, Math.min(3, (textHeight - lineCount * lineStep) / gaps));
    maxScroll = (int) Math.ceil(Math.max(0, lineCount * lineStep + gaps * gap - textHeight));
    scroll = Math.min(scroll, maxScroll);
    // Leave room for the arrows when text scrolls past them.
    int clipRight = maxScroll == 0 ? TEXT_X + TEXT_WIDTH : arrowX - 2;
    if (maxScroll > 0 && clipRight < TEXT_X + TEXT_WIDTH) {
      lines = wrapForScrolling(groups, font, (int) ((clipRight - TEXT_X) / scale));
      lineCount = lines.stream().mapToInt(List::size).sum();
      maxScroll = Math.max(0, (int) Math.ceil(lineCount * lineStep - textHeight));
      scroll = Math.min(scroll, maxScroll);
    }

    graphics.enableScissor(left + TEXT_X, top + textY, left + clipRight, top + textY + textHeight);
    float y = textY - scroll;
    for (List<FormattedCharSequence> group : lines) {
      for (FormattedCharSequence line : group) {
        graphics.pose().pushPose();
        graphics.pose().translate(TEXT_X, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, line, 0, 0, 0xFFFFFF, false);
        graphics.pose().popPose();
        y += lineStep;
      }
      y += gap;
    }
    graphics.disableScissor();
  }

  private static List<List<FormattedCharSequence>> wrapForScrolling(
      Group[] groups, Font font, int width) {
    List<List<FormattedCharSequence>> lines = new ArrayList<>(groups.length);
    for (Group group : groups) {
      List<FormattedCharSequence> groupLines = new ArrayList<>(font.split(group.label(), width));
      groupLines.addAll(font.split(group.value(), width));
      lines.add(groupLines);
    }
    return lines;
  }

  void renderArrows(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
    shadeArrow(graphics, left, top, upY, level == SCALES.length - 1, mouseX, mouseY);
    shadeArrow(graphics, left, top, downY, level == 0, mouseX, mouseY);
  }

  private void shadeArrow(
      GuiGraphics graphics, int left, int top, int y, boolean disabled, int mouseX, int mouseY) {
    boolean hovered = arrowAt(mouseX - left, mouseY - top) == y;
    if (disabled || hovered) {
      int x = left + arrowX;
      graphics.fill(
          x, top + y, x + ARROW_WIDTH, top + y + ARROW_HEIGHT, disabled ? 0xA02A2A2A : 0x35FFFFFF);
    }
  }

  void renderTooltip(GuiGraphics graphics, Font font, int x, int y, int mouseX, int mouseY) {
    int arrow = arrowAt(x, y);
    if (arrow >= 0) {
      graphics.renderTooltip(
          font,
          LuxTooltips.text(
              KEY + (arrow == upY ? "increase" : "decrease"),
              (arrow == upY ? level == SCALES.length - 1 : level == 0)
                  ? LuxTooltips.DISABLED
                  : LuxTooltips.INSTRUCTION),
          mouseX,
          mouseY);
    } else if (maxScroll > 0 && overText(x, y)) {
      graphics.renderTooltip(
          font, LuxTooltips.text(KEY + "scroll", LuxTooltips.INSTRUCTION), mouseX, mouseY);
    }
  }

  boolean click(double x, double y, int button) {
    int arrow = arrowAt(x, y);
    if (button != 0 || arrow < 0) return false;
    int next = net.minecraft.util.Mth.clamp(level + (arrow == upY ? 1 : -1), 0, SCALES.length - 1);
    if (next != level) {
      level = next;
      scroll = 0;
      Minecraft.getInstance()
          .getSoundManager()
          .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      saveLevel();
    }
    return true;
  }

  boolean scroll(double x, double y, double delta) {
    if (maxScroll == 0 || delta == 0 || !overText(x, y)) return false;
    scroll = net.minecraft.util.Mth.clamp(scroll - (int) Math.copySign(9, delta), 0, maxScroll);
    return true;
  }

  private int arrowAt(double x, double y) {
    if (x < arrowX || x >= arrowX + ARROW_WIDTH) return -1;
    if (y >= upY && y < upY + ARROW_HEIGHT) return upY;
    return y >= downY && y < downY + ARROW_HEIGHT ? downY : -1;
  }

  private boolean overText(double x, double y) {
    return x >= TEXT_X && x < TEXT_X + TEXT_WIDTH && y >= textY && y < textY + textHeight;
  }

  private static Path preferencePath() {
    return Platform.getConfigFolder().resolve("solareum-information-text-size.txt");
  }

  private static int loadLevel() {
    try {
      int saved = Integer.parseInt(Files.readString(preferencePath()).strip());
      return saved >= 0 && saved < SCALES.length ? saved : DEFAULT_LEVEL;
    } catch (NoSuchFileException | NumberFormatException ignored) {
      return DEFAULT_LEVEL;
    } catch (IOException exception) {
      LOGGER.warn("Could not read the Solareum information text size", exception);
      return DEFAULT_LEVEL;
    }
  }

  private static void saveLevel() {
    try {
      Path path = preferencePath();
      Files.createDirectories(path.getParent());
      Files.writeString(path, Integer.toString(level));
    } catch (IOException exception) {
      LOGGER.warn("Could not save the Solareum information text size", exception);
    }
  }
}
