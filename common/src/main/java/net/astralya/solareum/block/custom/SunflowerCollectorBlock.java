package net.astralya.solareum.block.custom;

import java.util.Map;
import net.astralya.solareum.block.entity.ModBlockEntityTypes;
import net.astralya.solareum.block.entity.custom.SunflowerCollectorBlockEntity;
import net.astralya.solareum.block.redstone.LuxComparator;
import net.astralya.solareum.energy.network.LuxNetworkManager;
import net.astralya.solareum.item.ModItems;
import net.astralya.solareum.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class SunflowerCollectorBlock extends Block implements EntityBlock {
  private static final Map<Direction, BooleanProperty> OUTPUTS =
      Map.of(
          Direction.NORTH, BooleanProperty.create("north_output"),
          Direction.SOUTH, BooleanProperty.create("south_output"),
          Direction.EAST, BooleanProperty.create("east_output"),
          Direction.WEST, BooleanProperty.create("west_output"));

  public SunflowerCollectorBlock(BlockBehaviour.Properties properties) {
    super(properties);
    BlockState state = stateDefinition.any();
    for (BooleanProperty output : OUTPUTS.values()) state = state.setValue(output, false);
    registerDefaultState(state);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
    for (BooleanProperty output : OUTPUTS.values()) builder.add(output);
  }

  public static boolean permitsLuxOutput(BlockState state, Direction face) {
    return face != null && face.getAxis().isHorizontal() && state.getValue(OUTPUTS.get(face));
  }

  @Override
  protected BlockState rotate(BlockState state, Rotation rotation) {
    BlockState rotated = state;
    for (Direction face : Direction.Plane.HORIZONTAL) {
      rotated =
          rotated.setValue(OUTPUTS.get(rotation.rotate(face)), state.getValue(OUTPUTS.get(face)));
    }
    return rotated;
  }

  @Override
  protected BlockState mirror(BlockState state, Mirror mirror) {
    BlockState mirrored = state;
    for (Direction face : Direction.Plane.HORIZONTAL) {
      mirrored =
          mirrored.setValue(OUTPUTS.get(mirror.mirror(face)), state.getValue(OUTPUTS.get(face)));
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
    if (level.getBlockEntity(pos) instanceof SunflowerCollectorBlockEntity collector) {
      if (player instanceof ServerPlayer serverPlayer) serverPlayer.openMenu(collector);
      return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
    return InteractionResult.PASS;
  }

  private static void configureFace(
      ServerLevel level, BlockPos pos, BlockState state, Direction face, Player player) {
    if (face.getAxis().isVertical()) {
      player.displayClientMessage(
          Component.translatable("message.solareum.sunflower_collector.locked"), true);
      return;
    }
    BooleanProperty property = OUTPUTS.get(face);
    boolean enabled = !state.getValue(property);
    if (!level.setBlock(
        pos, state.setValue(property, enabled), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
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
        enabled
            ? "message.solareum.sunflower_collector.output"
            : "message.solareum.sunflower_collector.disabled";
    player.displayClientMessage(Component.translatable(message), true);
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
    return new SunflowerCollectorBlockEntity(pos, state);
  }

  @Override
  public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
      Level level, BlockState state, BlockEntityType<T> type) {
    if (level.isClientSide || type != ModBlockEntityTypes.SUNFLOWER_COLLECTOR.get()) return null;
    return (tickLevel, pos, tickState, entity) ->
        ((SunflowerCollectorBlockEntity) entity).serverTick();
  }
}
