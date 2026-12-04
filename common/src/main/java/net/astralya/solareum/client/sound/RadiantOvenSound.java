package net.astralya.solareum.client.sound;

import dev.architectury.event.events.client.ClientTickEvent;
import java.util.HashMap;
import java.util.Map;
import net.astralya.solareum.block.custom.RadiantOvenBlock;
import net.astralya.solareum.block.entity.custom.RadiantOvenBlockEntity;
import net.astralya.solareum.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class RadiantOvenSound extends AbstractTickableSoundInstance {
  private static final float MAX_VOLUME = 0.10F;
  private static final int FADE_IN_TICKS = 30;
  private static final int FADE_OUT_TICKS = 10;
  private static final int START_DISTANCE = 16;
  private static final int RELEASE_DISTANCE = 20;
  private static final Map<BlockPos, RadiantOvenSound> ACTIVE = new HashMap<>();

  private RadiantOvenBlockEntity oven;
  private float fadeInTicks;
  private int fadeOutTicks;
  private float fadeOutStart;

  private RadiantOvenSound(RadiantOvenBlockEntity oven, Vec3 center) {
    super(ModSounds.RADIANT_OVEN.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
    this.oven = oven;
    x = center.x;
    y = center.y;
    z = center.z;
    volume = 0;
    pitch = 1;
    looping = true;
    delay = 0;
    attenuation = Attenuation.LINEAR;
  }

  public static void init() {
    RadiantOvenBlock.setClientTick(RadiantOvenSound::startIfOperating);
    ClientTickEvent.CLIENT_POST.register(RadiantOvenSound::releaseInactive);
  }

  private static void startIfOperating(RadiantOvenBlockEntity oven) {
    if (!oven.getBlockState().getValue(RadiantOvenBlock.LIT)) return;
    Minecraft client = Minecraft.getInstance();
    if (client.level != oven.getLevel()
        || client.player == null
        || client.options.getSoundSourceVolume(SoundSource.BLOCKS) <= 0
        || client.options.getSoundSourceVolume(SoundSource.MASTER) <= 0) return;

    BlockPos pos = oven.getBlockPos();
    if (ACTIVE.containsKey(pos)) return;
    Vec3 center = Vec3.atCenterOf(pos);
    if (!client.gameRenderer.getMainCamera().getPosition().closerThan(center, START_DISTANCE))
      return;

    RadiantOvenSound sound = new RadiantOvenSound(oven, center);
    SoundManager manager = client.getSoundManager();
    manager.play(sound);
    if (manager.isActive(sound)) ACTIVE.put(pos, sound);
  }

  private static void releaseInactive(Minecraft client) {
    SoundManager manager = client.getSoundManager();
    ACTIVE
        .entrySet()
        .removeIf(
            entry -> {
              RadiantOvenSound sound = entry.getValue();
              if (sound.isStopped()) return true;
              // An audio reload can drop the channel while the oven is still running.
              if (sound.canContinue(client, entry.getKey()) && manager.isActive(sound))
                return false;
              sound.finish();
              manager.stop(sound);
              return true;
            });
  }

  private boolean canContinue(Minecraft client, BlockPos pos) {
    return client.level != null
        && client.level == oven.getLevel()
        && client.player != null
        && !oven.isRemoved()
        && client.level.hasChunkAt(pos)
        && client.options.getSoundSourceVolume(SoundSource.BLOCKS) > 0
        && client
            .gameRenderer
            .getMainCamera()
            .getPosition()
            .closerThan(Vec3.atCenterOf(pos), RELEASE_DISTANCE);
  }

  @Override
  public boolean canStartSilent() {
    return true;
  }

  @Override
  public void tick() {
    if (isStopped()) return;
    if (oven.isRemoved()) {
      finish();
      return;
    }

    if (oven.getBlockState().getValue(RadiantOvenBlock.LIT)) {
      if (fadeOutTicks > 0) {
        fadeInTicks = (float) Math.sqrt(volume / MAX_VOLUME) * FADE_IN_TICKS;
        fadeOutTicks = 0;
      }
      fadeInTicks = Math.min(fadeInTicks + 1, FADE_IN_TICKS);
      float progress = fadeInTicks / FADE_IN_TICKS;
      volume = MAX_VOLUME * progress * progress;
    } else {
      if (fadeOutTicks == 0) fadeOutStart = volume;
      fadeOutTicks++;
      volume = fadeOutStart * (1 - (float) fadeOutTicks / FADE_OUT_TICKS);
      if (fadeOutTicks >= FADE_OUT_TICKS) finish();
    }
  }

  private void finish() {
    volume = 0;
    oven = null;
    stop();
  }
}
