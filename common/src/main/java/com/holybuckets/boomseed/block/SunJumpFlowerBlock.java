package com.holybuckets.boomseed.block;

import com.holybuckets.boomseed.block.be.ModBlockEntities;
import com.holybuckets.boomseed.block.be.SunJumpFlowerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SunJumpFlowerBlock extends FlowerBlock implements EntityBlock, BonemealableBlock {

    public static final BooleanProperty SPRUNG = BooleanProperty.create("sprung");

    public static final int LAUNCH_BLOCKS = 8;
    public static final int SUPER_LAUNCH_BLOCKS = 24;
    private static final double VANILLA_JUMP_VELOCITY = 0.42;
    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;
    private static final int STEW_EFFECT_SECONDS = 5;
    private static final double ARM_RANGE = 1.75;
    private static final double LAUNCH_RANGE = 1.2;
    private static final double NEARBY_PLAYER_RANGE = 32.0;

    private final double launchVelocity;

    public SunJumpFlowerBlock(Properties properties, int launchBlocks) {
        super(MobEffects.JUMP, STEW_EFFECT_SECONDS, properties);
        this.launchVelocity = velocityForHeight(launchBlocks);
        registerDefaultState(defaultBlockState().setValue(SPRUNG, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SPRUNG);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SunJumpFlowerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, be) -> {
            if (be instanceof SunJumpFlowerBlockEntity flower) flower.serverTick(tickLevel, pos, tickState);
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(placer instanceof Player player)) return;
        if (!shouldSpringOnPlace(level, pos, player)) return;
        if (level.getBlockEntity(pos) instanceof SunJumpFlowerBlockEntity flower) flower.springNow(player);
    }

    private static boolean shouldSpringOnPlace(Level level, BlockPos pos, Player player) {
        BlockPos at = player.blockPosition();
        if (at.getX() != pos.getX() || at.getZ() != pos.getZ() || at.getY() < pos.getY()) return false;
        return level.canSeeSky(pos) && canLaunch(player);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        entity.resetFallDistance();
    }

    public static boolean hasNearbyPlayer(Level level, BlockPos pos) {
        return level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, NEARBY_PLAYER_RANGE);
    }

    public static List<LivingEntity> findArmTargets(Level level, BlockPos pos) {
        return findTargets(level, pos, ARM_RANGE);
    }

    public static List<LivingEntity> findLaunchTargets(Level level, BlockPos pos) {
        return findTargets(level, pos, LAUNCH_RANGE);
    }

    private static List<LivingEntity> findTargets(Level level, BlockPos pos, double distance) {
        if (!level.canSeeSky(pos)) return List.of();
        AABB range = new AABB(pos).inflate(distance);
        return level.getEntitiesOfClass(LivingEntity.class, range, SunJumpFlowerBlock::canLaunch);
    }

    private static boolean canLaunch(LivingEntity entity) {
        if (entity.isSpectator() || entity.isCrouching()) return false;
        return entity.isAlive();
    }

    public static void setSprung(Level level, BlockPos pos, BlockState ignored, boolean sprung) {
        BlockState current = level.getBlockState(pos);
        if (!current.hasProperty(SPRUNG) || current.getValue(SPRUNG) == sprung) return;
        level.setBlock(pos, current.setValue(SPRUNG, sprung), UPDATE_CLIENTS);
    }

    public static void launch(Level level, BlockPos pos, BlockState state, LivingEntity... extraTargets) {
        setSprung(level, pos, state, true);
        level.playSound(null, pos, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 1.0f, 1.2f);

        Set<LivingEntity> targets = new LinkedHashSet<>(findLaunchTargets(level, pos));
        targets.addAll(List.of(extraTargets));
        double velocity = state.getBlock() instanceof SunJumpFlowerBlock flower ? flower.launchVelocity : VANILLA_JUMP_VELOCITY;
        for (LivingEntity target : targets) {
            launchEntity(target, velocity);
        }
    }

    private static double velocityForHeight(int blocks) {
        double velocity = VANILLA_JUMP_VELOCITY;
        while (heightFor(velocity) < blocks) velocity += 0.01;
        return velocity;
    }

    private static double heightFor(double velocity) {
        double height = 0;
        while (velocity > 0) {
            height += velocity;
            velocity = (velocity - GRAVITY) * DRAG;
        }
        return height;
    }

    private static void launchEntity(LivingEntity entity, double velocity) {
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x, velocity, motion.z);
        entity.resetFallDistance();
        entity.hurtMarked = true;

        if (entity instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient) {
        return !spreadTargets(level, pos, state).isEmpty();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        List<BlockPos> targets = spreadTargets(level, pos, state);
        if (targets.isEmpty()) return;
        BlockPos target = targets.get(random.nextInt(targets.size()));
        level.setBlock(target, defaultBlockState(), UPDATE_ALL);
    }

    private List<BlockPos> spreadTargets(LevelReader level, BlockPos pos, BlockState state) {
        List<BlockPos> targets = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos target = pos.relative(direction);
            if (!level.getBlockState(target).isAir()) continue;
            if (!defaultBlockState().canSurvive(level, target)) continue;
            targets.add(target);
        }
        return targets;
    }

}
