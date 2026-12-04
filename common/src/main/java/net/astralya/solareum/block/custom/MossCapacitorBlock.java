package net.astralya.solareum.block.custom;

import java.util.EnumMap;
import java.util.Map;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.entity.custom.MossCapacitorBlockEntity;
import net.astralya.solareum.block.redstone.LuxComparator;
import net.astralya.solareum.energy.network.LuxNetworkManager;
import net.astralya.solareum.item.ModItems;
import net.astralya.solareum.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class MossCapacitorBlock extends Block implements EntityBlock {
  public static final BooleanProperty HAS_ENERGY = BooleanProperty.create("has_energy");
  private static final Map<Direction, EnumProperty<FaceMode>> FACE_MODES = createFaceProperties();

  public enum FaceMode implements StringRepresentable {
    NONE("none"),
    INPUT("input"),
    OUTPUT("output");

    private final String name;

    FaceMode(String name) {
      this.name = name;
    }

    @Override
    public String getSerializedName() {
      return name;
    }
  }

  private static Map<Direction, EnumProperty<FaceMode>> createFaceProperties() {
    Map<Direction, EnumProperty<FaceMode>> properties = new EnumMap<>(Direction.class);
    for (Direction face : Direction.values()) {
      properties.put(face, EnumProperty.create(face.getSerializedName() + "_mode", FaceMode.class));
    }
    return Map.copyOf(properties);
  }

  public MossCapacitorBlock(Properties properties) {
    super(properties);
    BlockState state = stateDefinition.any().setValue(HAS_ENERGY, false);
    for (var property : FACE_MODES.values()) state = state.setValue(property, FaceMode.NONE);
    registerDefaultState(state);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(HAS_ENERGY);
    for (var property : FACE_MODES.values()) builder.add(property);
  }

  public static FaceMode faceMode(BlockState state, Direction face) {
    return face == null ? FaceMode.NONE : state.getValue(FACE_MODES.get(face));
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    BlockState rotated = state;
    for (Direction face : Direction.Plane.HORIZONTAL) {
      rotated = rotated.setValue(FACE_MODES.get(rotation.rotate(face)), faceMode(state, face));
    }
    return rotated;
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    BlockState mirrored = state;
    for (Direction face : Direction.Plane.HORIZONTAL) {
      mirrored = mirrored.setValue(FACE_MODES.get(mirror.mirror(face)), faceMode(state, face));
    }
    return mirrored;
  }

  @Override
  protected ItemInteractionResult useItemOn(
      ItemStack stack,
      BlockState state,
      Level level,
      BlockPos pos,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    if (!stack.is(ModItems.WRENCH.get()) || player.isSpectator()) {
      return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
    if (level instanceof ServerLevel server) {
      configureFace(server, pos, state, hit.getDirection(), player);
    }
    return level.isClientSide ? ItemInteractionResult.SUCCESS : ItemInteractionResult.CONSUME;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    // Skip the menu so vanilla can try the offhand Wrench.
    if (player.getOffhandItem().is(ModItems.WRENCH.get())) return InteractionResult.PASS;
    if (level.getBlockEntity(pos) instanceof MossCapacitorBlockEntity capacitor) {
      if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(capacitor);
      return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
    return InteractionResult.PASS;
  }

  private static void configureFace(
      ServerLevel level, BlockPos pos, BlockState state, Direction face, Player player) {
    BlockState updated = state.cycle(FACE_MODES.get(face));
    if (!level.setBlock(pos, updated, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return;

    ModSounds.playWrenchClick(level, pos);
    BlockPos neighbor = pos.relative(face);
    if (level.hasChunkAt(neighbor)
        && level.getBlockState(neighbor).getBlock() instanceof VineConduitBlock) {
      LuxNetworkManager.invalidate(level, neighbor);
      VineConduitBlock.refresh(level, neighbor);
    }
    player.displayClientMessage(
        Component.translatable(
            "message.solareum.moss_capacitor." + faceMode(updated, face).getSerializedName()),
        true);
  }

  @Override
  protected RenderShape getRenderShape(BlockState state) {
    return RenderShape.MODEL;
  }

  @Override
  protected boolean hasAnalogOutputSignal(BlockState state) {
    return true;
  }

  @Override
  protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
    return LuxComparator.read(level, pos);
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
    return new MossCapacitorBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (level.isClientSide || type != ModBlockEntityTypes.MOSS_CAPACITOR.get()) return null;
    return (tickLevel, pos, tickState, entity) -> ((MossCapacitorBlockEntity) entity).serverTick();
  }
}
