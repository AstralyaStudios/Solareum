package net.astralya.solareum.item.custom;

import java.lang.reflect.Method;
import net.astralya.solareum.Solareum;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class SolarJournalItem extends Item {
  private static final ResourceLocation BOOK_ID =
      ResourceLocation.fromNamespaceAndPath(Solareum.MOD_ID, "solar_journal");

  public SolarJournalItem(Properties properties) {
    super(properties);
  }

  @Override
  public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    if (player instanceof ServerPlayer serverPlayer && !tryOpenBook(serverPlayer)) {
      serverPlayer.displayClientMessage(
          Component.translatable("message.solareum.solar_journal.open_failed"), true);
    }
    return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
  }

  private static boolean tryOpenBook(ServerPlayer player) {
    // Resolve the optional API only when a player uses the journal.
    try {
      Class<?> patchouliApi = Class.forName("vazkii.patchouli.api.PatchouliAPI");
      Method getApi = patchouliApi.getMethod("get");
      Class<?> apiType = getApi.getReturnType();
      Method openBook =
          apiType.getMethod("openBookGUI", ServerPlayer.class, ResourceLocation.class);
      openBook.invoke(getApi.invoke(null), player, BOOK_ID);
      return true;
    } catch (ReflectiveOperationException | LinkageError ignored) {
      return false;
    }
  }
}
