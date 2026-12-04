package net.astralya.solareum.sound;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.astralya.solareum.Solareum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class ModSounds {
  public static final DeferredRegister<SoundEvent> SOUNDS =
      DeferredRegister.create(Solareum.MOD_ID, Registries.SOUND_EVENT);

  public static final RegistrySupplier<SoundEvent> CRANK_PRESS = register("crank_press");
  public static final RegistrySupplier<SoundEvent> RADIANT_OVEN = register("radiant_oven");
  public static final RegistrySupplier<SoundEvent> WRENCH = register("wrench");

  private ModSounds() {}

  private static RegistrySupplier<SoundEvent> register(String name) {
    return SOUNDS.register(
        name,
        () ->
            SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(Solareum.MOD_ID, name)));
  }

  public static void playWrenchClick(ServerLevel level, BlockPos pos) {
    float pitch = 0.95F + level.getRandom().nextFloat() * 0.1F;
    level.playSound(null, pos, WRENCH.get(), SoundSource.BLOCKS, 0.5F, pitch);
  }

  public static void init() {
    SOUNDS.register();
  }
}
