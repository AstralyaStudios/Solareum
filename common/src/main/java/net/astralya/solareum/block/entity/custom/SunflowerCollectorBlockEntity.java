package net.astralya.solareum.block.entity.custom;

import net.astralya.solareum.block.custom.SunflowerCollectorBlock;
import net.astralya.solareum.block.custom.VineConduitBlock;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.redstone.LuxComparator;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.astralya.solareum.energy.network.LuxTransfer;
import net.astralya.solareum.energy.storage.LuxContainer;
import net.astralya.solareum.energy.storage.LuxStorage;
import net.astralya.solareum.menu.LuxMenuData;
import net.astralya.solareum.menu.SunflowerCollectorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class SunflowerCollectorBlockEntity extends BlockEntity
    implements LuxContainer, MenuProvider {
  public static final long CAPACITY = 1_000;
  public static final int MAX_GENERATION = 20;
  public static final long MAX_RECEIVE = 20;
  public static final long MAX_EXTRACT = 20;
  private static final String LUX_KEY = "StoredLux";

  private final LuxComparator comparator = new LuxComparator();
  private final LuxStorage storage = new LuxStorage(CAPACITY, MAX_RECEIVE, MAX_EXTRACT);
  private final LuxSample[] luxSamples = {new LuxSample(), new LuxSample()};
  private SolarConditions conditions = new SolarConditions(Environment.CLEAR, false, false, 0);
  private RedstoneMode redstoneMode = RedstoneMode.IGNORED;
  private long extractTick = Long.MIN_VALUE;
  private long extracted;
  private boolean connectionsInitialized;

  public SunflowerCollectorBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.SUNFLOWER_COLLECTOR.get(), pos, state);
  }

  public long getStoredLux() {
    return storage.getStoredLux();
  }

  public long getCapacity() {
    return storage.getCapacity();
  }

  @Override
  public LuxStorage getLuxStorage() {
    return storage;
  }

  @Override
  public Role getLuxRole() {
    return Role.SOURCE;
  }

  @Override
  public boolean canExtractLux(Direction face) {
    return SunflowerCollectorBlock.permitsLuxOutput(getBlockState(), face);
  }

  @Override
  public long extractLux(long amount, boolean simulate, Direction face) {
    if (!(level instanceof ServerLevel server) || !canExtractLux(face)) return 0;
    long tick = server.getGameTime();
    long used = extractTick == tick ? extracted : 0;
    long actual = storage.extractLux(Math.min(amount, MAX_EXTRACT - used), simulate);
    if (!simulate && actual > 0) {
      extractTick = tick;
      extracted = used + actual;
      sampleForTick(tick).output = (int) extracted;
      setChanged();
    }
    return actual;
  }

  public long getCurrentGenerationRate() {
    return level instanceof ServerLevel server ? readConditions(server).potentialGeneration() : 0;
  }

  private SolarConditions readConditions(ServerLevel server) {
    BlockPos above = worldPosition.above();
    boolean skyAccess = server.canSeeSky(above);
    boolean supportedDimension =
        server.dimensionType().hasSkyLight() && !server.dimensionType().hasFixedTime();
    Environment environment;
    // isDay() treats thunderstorms as darkness. The collector still works in daytime storms.
    if (Math.floorMod(server.getDayTime(), 24_000L) >= 12_000L) {
      environment = Environment.NIGHT;
    } else if (server.isThundering()) {
      environment = Environment.THUNDERSTORM;
    } else if (server.isRaining()
        && server.getBiome(above).value().getPrecipitationAt(above) == Biome.Precipitation.RAIN) {
      environment = Environment.RAIN;
    } else {
      environment = Environment.CLEAR;
    }
    int potential = 0;
    if (skyAccess && supportedDimension) {
      // Rain only lowers output if it reaches the collector.
      potential =
          environment == Environment.RAIN && !server.isRainingAt(above)
              ? MAX_GENERATION
              : environment.generation;
    }
    return new SolarConditions(environment, skyAccess, supportedDimension, potential);
  }

  private LuxSample sampleForTick(long tick) {
    LuxSample sample = luxSamples[(int) (tick & 1)];
    if (sample.tick != tick) {
      sample.tick = tick;
      sample.generation = 0;
      sample.output = 0;
    }
    return sample;
  }

  private int lastCompletedLux(boolean generation) {
    if (!(level instanceof ServerLevel server)) return 0;
    // Use the previous tick until transfer has finished for the current one.
    long tick = server.getGameTime() - 1;
    LuxSample sample = luxSamples[(int) (tick & 1)];
    if (sample.tick != tick) return 0;
    return generation ? sample.generation : sample.output;
  }

  @Override
  public void setChanged() {
    // Mark the chunk dirty here. The ticker handles comparator notifications.
    if (level instanceof ServerLevel server) server.blockEntityChanged(worldPosition);
  }

  public void cycleRedstoneMode() {
    if (!(level instanceof ServerLevel)) return;
    redstoneMode = redstoneMode.next();
    setChanged();
  }

  public void serverTick() {
    if (!(level instanceof ServerLevel serverLevel)) return;
    comparator.update(serverLevel, this, storage);
    if (!connectionsInitialized) {
      connectionsInitialized = true;
      // Adjacent conduits may have loaded before this collector.
      for (Direction face : Direction.values()) {
        VineConduitBlock.refresh(serverLevel, worldPosition.relative(face));
      }
    }
    conditions = readConditions(serverLevel);
    boolean generationPermitted =
        redstoneMode == RedstoneMode.IGNORED
            || redstoneMode.permitsOperation(serverLevel.hasNeighborSignal(worldPosition));
    int generation =
        generationPermitted ? (int) storage.receiveLux(conditions.potentialGeneration(), false) : 0;
    sampleForTick(serverLevel.getGameTime()).generation += generation;
    LuxTransfer.enqueue(serverLevel, worldPosition);
    if (generation > 0) setChanged();
  }

  @Override
  public Component getDisplayName() {
    return getBlockState().getBlock().getName();
  }

  @Override
  public SunflowerCollectorMenu createMenu(int id, Inventory inventory, Player player) {
    return new SunflowerCollectorMenu(
        id,
        inventory,
        this,
        new ContainerData() {
          @Override
          public int get(int index) {
            return switch (index) {
              case SunflowerCollectorMenu.STORED_LUX_LOW -> LuxMenuData.lowWord(getStoredLux());
              case SunflowerCollectorMenu.STORED_LUX_HIGH -> LuxMenuData.highWord(getStoredLux());
              case SunflowerCollectorMenu.CAPACITY_LOW -> LuxMenuData.lowWord(getCapacity());
              case SunflowerCollectorMenu.CAPACITY_HIGH -> LuxMenuData.highWord(getCapacity());
              case SunflowerCollectorMenu.GENERATION -> lastCompletedLux(true);
              case SunflowerCollectorMenu.OUTPUT -> lastCompletedLux(false);
              case SunflowerCollectorMenu.SKY_ACCESS -> conditions.skyAccess() ? 1 : 0;
              case SunflowerCollectorMenu.ENVIRONMENT -> conditions.environment().ordinal();
              case SunflowerCollectorMenu.POTENTIAL_GENERATION -> conditions.potentialGeneration();
              case SunflowerCollectorMenu.SUPPORTED_DIMENSION ->
                  conditions.supportedDimension() ? 1 : 0;
              case SunflowerCollectorMenu.REDSTONE_STATE ->
                  LuxMenuData.encodeRedstoneState(
                      redstoneMode, level.hasNeighborSignal(worldPosition));
              default -> 0;
            };
          }

          @Override
          public void set(int index, int value) {}

          @Override
          public int getCount() {
            return SunflowerCollectorMenu.DATA_COUNT;
          }
        });
  }

  public enum Environment {
    CLEAR(MAX_GENERATION),
    RAIN(10),
    NIGHT(0),
    THUNDERSTORM(5);

    private final int generation;

    Environment(int generation) {
      this.generation = generation;
    }

    public int generation() {
      return generation;
    }
  }

  private record SolarConditions(
      Environment environment,
      boolean skyAccess,
      boolean supportedDimension,
      int potentialGeneration) {}

  private static final class LuxSample {
    private long tick = Long.MIN_VALUE;
    private int generation;
    private int output;
  }

  @Override
  protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.saveAdditional(tag, registries);
    tag.putLong(LUX_KEY, storage.getStoredLux());
    tag.putString(RedstoneMode.NBT_KEY, redstoneMode.getSerializedName());
  }

  @Override
  protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
    super.loadAdditional(tag, registries);
    storage.setStoredLux(tag.getLong(LUX_KEY));
    redstoneMode = RedstoneMode.fromSerializedName(tag.getString(RedstoneMode.NBT_KEY));
  }
}
