package net.astralya.solareum.block.entity.custom;

import net.astralya.solareum.block.custom.MossCapacitorBlock;
import net.astralya.solareum.block.custom.MossCapacitorBlock.FaceMode;
import net.astralya.solareum.block.custom.VineConduitBlock;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.redstone.LuxComparator;
import net.astralya.solareum.block.redstone.RedstoneMode;
import net.astralya.solareum.energy.network.LuxTransfer;
import net.astralya.solareum.energy.storage.LuxContainer;
import net.astralya.solareum.energy.storage.LuxStorage;
import net.astralya.solareum.menu.LuxMenuData;
import net.astralya.solareum.menu.MossCapacitorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MossCapacitorBlockEntity extends BlockEntity
    implements LuxContainer, MenuProvider {
  public static final long CAPACITY = 250_000L;
  public static final long MAX_RECEIVE = 100L;
  public static final long MAX_EXTRACT = 100L;
  private static final String LUX_KEY = "StoredLux";

  private final LuxComparator comparator = new LuxComparator();
  private final LuxStorage storage = new LuxStorage(CAPACITY, MAX_RECEIVE, MAX_EXTRACT);
  private final TransferSample[] transferSamples = {new TransferSample(), new TransferSample()};
  private RedstoneMode redstoneMode = RedstoneMode.IGNORED;
  private boolean connectionsInitialized;
  private long nextActivationSoundTick;

  public MossCapacitorBlockEntity(BlockPos pos, BlockState state) {
    super(ModBlockEntityTypes.MOSS_CAPACITOR.get(), pos, state);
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
    return Role.STORAGE;
  }

  @Override
  public boolean canReceiveLux(Direction face) {
    return MossCapacitorBlock.faceMode(getBlockState(), face) == FaceMode.INPUT;
  }

  @Override
  public boolean canExtractLux(Direction face) {
    return MossCapacitorBlock.faceMode(getBlockState(), face) == FaceMode.OUTPUT;
  }

  @Override
  public long receiveLux(long amount, boolean simulate, Direction face) {
    if (!(level instanceof ServerLevel server) || !canReceiveLux(face)) return 0;
    long tick = server.getGameTime();
    TransferSample sample = transferSamples[(int) (tick & 1)];
    int used = sample.tick == tick ? sample.input : 0;
    long actual = storage.receiveLux(Math.min(amount, MAX_RECEIVE - used), simulate);
    if (!simulate && actual > 0) {
      sample.begin(tick);
      sample.input = used + (int) actual;
      boolean startedEmpty = storage.getStoredLux() == actual;
      setChanged();
      syncEnergyState();
      if (startedEmpty && tick >= nextActivationSoundTick) {
        nextActivationSoundTick = tick + 100;
        float pitch = 0.9F + server.getRandom().nextFloat() * 0.2F;
        server.playSound(
            null, worldPosition, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.25F, pitch);
      }
    }
    return actual;
  }

  @Override
  public long extractLux(long amount, boolean simulate, Direction face) {
    if (!(level instanceof ServerLevel server) || !canExtractLux(face)) return 0;
    // Redstone pauses extraction without disconnecting the conduit.
    if (redstoneMode != RedstoneMode.IGNORED
        && !redstoneMode.permitsOperation(server.hasNeighborSignal(worldPosition))) return 0;
    long tick = server.getGameTime();
    TransferSample sample = transferSamples[(int) (tick & 1)];
    int used = sample.tick == tick ? sample.output : 0;
    long actual = storage.extractLux(Math.min(amount, MAX_EXTRACT - used), simulate);
    if (!simulate && actual > 0) {
      sample.begin(tick);
      sample.output = used + (int) actual;
      setChanged();
      syncEnergyState();
    }
    return actual;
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
    if (level instanceof ServerLevel server) {
      comparator.update(server, this, storage);
      if (!connectionsInitialized) {
        connectionsInitialized = true;
        // Adjacent conduits may have loaded before this capacitor.
        for (Direction face : Direction.values()) {
          VineConduitBlock.refresh(server, worldPosition.relative(face));
        }
      }
      // Fix stale lighting after loading NBT or placing a copied blockstate.
      syncEnergyState();
      LuxTransfer.enqueue(server, worldPosition);
    }
  }

  private void syncEnergyState() {
    if (!(level instanceof ServerLevel server) || !server.hasChunkAt(worldPosition)) return;
    BlockState state = server.getBlockState(worldPosition);
    if (!(state.getBlock() instanceof MossCapacitorBlock)) return;
    boolean hasEnergy = storage.getStoredLux() > 0;
    if (state.getValue(MossCapacitorBlock.HAS_ENERGY) != hasEnergy) {
      // A light change should leave the routes through this block intact.
      server.setBlock(
          worldPosition,
          state.setValue(MossCapacitorBlock.HAS_ENERGY, hasEnergy),
          Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
  }

  private int completedTransfers() {
    if (!(level instanceof ServerLevel server)) return 0;
    // Use the previous tick until transfer has finished for the current one.
    long tick = server.getGameTime() - 1;
    TransferSample sample = transferSamples[(int) (tick & 1)];
    return sample.tick == tick
        ? MossCapacitorMenu.encodeCompletedTransfers(sample.input, sample.output)
        : 0;
  }

  private int faceMask(FaceMode mode) {
    int mask = 0;
    for (Direction direction : Direction.values()) {
      if (MossCapacitorBlock.faceMode(getBlockState(), direction) == mode) {
        mask |= 1 << direction.ordinal();
      }
    }
    return mask;
  }

  @Override
  public Component getDisplayName() {
    return getBlockState().getBlock().getName();
  }

  @Override
  public MossCapacitorMenu createMenu(int id, Inventory inventory, Player player) {
    return new MossCapacitorMenu(
        id,
        inventory,
        this,
        new ContainerData() {
          @Override
          public int get(int index) {
            return switch (index) {
              case MossCapacitorMenu.STORED_LUX_LOW -> LuxMenuData.lowWord(getStoredLux());
              case MossCapacitorMenu.STORED_LUX_HIGH -> LuxMenuData.highWord(getStoredLux());
              case MossCapacitorMenu.CAPACITY_LOW -> LuxMenuData.lowWord(getCapacity());
              case MossCapacitorMenu.CAPACITY_HIGH -> LuxMenuData.highWord(getCapacity());
              case MossCapacitorMenu.COMPLETED_TRANSFERS -> completedTransfers();
              case MossCapacitorMenu.MAX_INPUT -> (int) MAX_RECEIVE;
              case MossCapacitorMenu.MAX_OUTPUT -> (int) MAX_EXTRACT;
              case MossCapacitorMenu.INPUT_MASK -> faceMask(FaceMode.INPUT);
              case MossCapacitorMenu.OUTPUT_MASK -> faceMask(FaceMode.OUTPUT);
              case MossCapacitorMenu.REDSTONE_STATE ->
                  LuxMenuData.encodeRedstoneState(
                      redstoneMode, level.hasNeighborSignal(worldPosition));
              default -> 0;
            };
          }

          @Override
          public void set(int index, int value) {}

          @Override
          public int getCount() {
            return MossCapacitorMenu.DATA_COUNT;
          }
        });
  }

  private static final class TransferSample {
    private long tick = Long.MIN_VALUE;
    private int input;
    private int output;

    private void begin(long currentTick) {
      if (tick == currentTick) return;
      tick = currentTick;
      input = 0;
      output = 0;
    }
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
