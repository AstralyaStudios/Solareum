package net.astralya.solareum.block.custom;

import java.util.function.Consumer;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.entity.custom.RadiantOvenBlockEntity;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class RadiantOvenBlock extends Block implements EntityBlock {
  public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
  public static final BooleanProperty LIT = BlockStateProperties.LIT;
  private static final EnumProperty<FaceMode> RIGHT =
      EnumProperty.create("right_mode", FaceMode.class);
  private static final EnumProperty<FaceMode> LEFT =
      EnumProperty.create("left_mode", FaceMode.class);
  private static final EnumProperty<FaceMode> TOP = EnumProperty.create("top_mode", FaceMode.class);
  private static final EnumProperty<FaceMode> BOTTOM =
      EnumProperty.create("bottom_mode", FaceMode.class);

  private static Consumer<RadiantOvenBlockEntity> clientTick;

  private enum FaceMode implements StringRepresentable {
    NONE("none"),
    INPUT("input");

    private final String name;

    FaceMode(String name) {
      this.name = name;
    }

    @Override
    public String getSerializedName() {
      return name;
    }
  }

  public RadiantOvenBlock(BlockBehaviour.Properties properties) {
    super(properties);
    registerDefaultState(
        stateDefinition
            .any()
            .setValue(FACING, Direction.NORTH)
            .setValue(LIT, false)
            .setValue(RIGHT, FaceMode.NONE)
            .setValue(LEFT, FaceMode.NONE)
            .setValue(TOP, FaceMode.NONE)
            .setValue(BOTTOM, FaceMode.NONE));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    builder.add(FACING, LIT, RIGHT, LEFT, TOP, BOTTOM);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext context) {
    return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
  }

  private static EnumProperty<FaceMode> faceProperty(BlockState state, Direction face) {
    Direction front = state.getValue(FACING);
    if (face == Direction.UP) return TOP;
    if (face == Direction.DOWN) return BOTTOM;
    if (face == front.getClockWise()) return RIGHT;
    if (face == front.getCounterClockWise()) return LEFT;
    return null;
  }

  public static boolean permitsLuxInput(BlockState state, Direction face) {
    EnumProperty<FaceMode> property = faceProperty(state, face);
    return property != null && state.getValue(property) == FaceMode.INPUT;
  }

  public static boolean isLuxFaceLocked(BlockState state, Direction face) {
    return faceProperty(state, face) == null;
  }

  private static void configureFace(
      ServerLevel level, BlockPos pos, BlockState state, Direction face, Player player) {
    EnumProperty<FaceMode> property = faceProperty(state, face);
    if (property == null) {
      player.displayClientMessage(
          Component.translatable("message.solareum.radiant_oven.locked"), true);
      return;
    }

    FaceMode next = state.getValue(property) == FaceMode.NONE ? FaceMode.INPUT : FaceMode.NONE;
    if (!level.setBlock(
        pos, state.setValue(property, next), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
      return;
    }
    ModSounds.playWrenchClick(level, pos);
    BlockPos neighbor = pos.relative(face);
    if (level.hasChunkAt(neighbor)
        && level.getBlockState(neighbor).getBlock() instanceof VineConduitBlock) {
      LuxNetworkManager.invalidate(level, neighbor);
      VineConduitBlock.refresh(level, neighbor);
    }
    String message =
        next == FaceMode.INPUT
            ? "message.solareum.radiant_oven.input"
            : "message.solareum.radiant_oven.disabled";
    player.displayClientMessage(Component.translatable(message), true);
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    if (mirror == Mirror.NONE) return state;
    return state
        .rotate(mirror.getRotation(state.getValue(FACING)))
        .setValue(RIGHT, state.getValue(LEFT))
        .setValue(LEFT, state.getValue(RIGHT));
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
    return new RadiantOvenBlockEntity(pos, state);
  }

  public static void setClientTick(Consumer<RadiantOvenBlockEntity> tick) {
    clientTick = tick;
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (type != ModBlockEntityTypes.RADIANT_OVEN.get()) return null;
    if (level.isClientSide) {
      var tick = clientTick;
      return tick == null
          ? null
          : (tickLevel, pos, tickState, entity) -> tick.accept((RadiantOvenBlockEntity) entity);
    }
    return (tickLevel, pos, tickState, entity) -> ((RadiantOvenBlockEntity) entity).serverTick();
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
    if (stack.is(ModItems.WRENCH.get()) && !player.isSpectator()) {
      if (level instanceof ServerLevel server) {
        configureFace(server, pos, state, hit.getDirection(), player);
      }
      return level.isClientSide ? ItemInteractionResult.SUCCESS : ItemInteractionResult.CONSUME;
    }
    if (hand == InteractionHand.MAIN_HAND && player.getOffhandItem().is(ModItems.WRENCH.get())) {
      return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }
    if (level.getBlockEntity(pos) instanceof RadiantOvenBlockEntity oven) {
      if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(oven);
      return level.isClientSide ? ItemInteractionResult.SUCCESS : ItemInteractionResult.CONSUME;
    }
    return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
    if (player.getOffhandItem().is(ModItems.WRENCH.get())) return InteractionResult.PASS;
    if (level.getBlockEntity(pos) instanceof RadiantOvenBlockEntity oven) {
      if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(oven);
      return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
    return InteractionResult.PASS;
  }

  @Override
  protected void onRemove(
      BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
    if (!state.is(newState.getBlock())
        && level.getBlockEntity(pos) instanceof RadiantOvenBlockEntity oven) {
      oven.dropContents();
    }
    super.onRemove(state, level, pos, newState, moving);
  }
}
