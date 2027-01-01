package sk.gshow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds the game arena in the real world, so the giveaway looks 3D:
 * a platform of blocks with armour stands standing on it, with names above their heads.
 */
public final class Arena {
    /** Blocks we placed, so we can take them away again. */
    private static final List<BlockPos> PLACED = new ArrayList<>();
    private static final List<ArmorStand> ACTORS = new ArrayList<>();

    private Arena() { }

    public static void build() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        clear();
        BlockPos base = mc.player.blockPosition().offset(6, 2, 6);
        BlockState floor = switch (State.game) {
            case 3 -> Blocks.OBSIDIAN.defaultBlockState();
            case 4, 5, 19 -> Blocks.BLUE_ICE.defaultBlockState();
            case 13, 21 -> Blocks.STONE_BRICKS.defaultBlockState();
            case 16 -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            default -> Blocks.WHITE_CONCRETE.defaultBlockState();
        };
        int size = 8;
        for (int x = -size; x <= size; x++) {
            for (int z = -size; z <= size; z++) {
                set(mc, base.offset(x, 0, z), floor);
            }
        }
        // rail around the edge, so it reads as a stage
        BlockState edge = Blocks.ORANGE_CONCRETE.defaultBlockState();
        for (int i = -size; i <= size; i++) {
            set(mc, base.offset(i, 0, -size - 1), edge);
            set(mc, base.offset(i, 0, size + 1), edge);
            set(mc, base.offset(-size - 1, 0, i), edge);
            set(mc, base.offset(size + 1, 0, i), edge);
        }
        List<String> cast = State.cast.isEmpty() ? new ArrayList<>(State.players.keySet()) : State.cast;
        int n = Math.min(cast.size(), 20);
        for (int i = 0; i < n; i++) {
            int gx = (i % 5) - 2;
            int gz = (i / 5) - 1;
            stand(mc, base.offset(gx * 3, 1, gz * 3), cast.get(i));
        }
    }

    private static void stand(Minecraft mc, BlockPos pos, String name) {
        ArmorStand stand = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        stand.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        stand.setCustomName(Component.literal(name));
        stand.setCustomNameVisible(true);
        stand.setNoGravity(true);
        stand.setInvulnerable(true);
        stand.setInvisible(false);
        mc.level.addEntity(stand);
        ACTORS.add(stand);
    }

    private static void set(Minecraft mc, BlockPos pos, BlockState state) {
        mc.level.setBlock(pos, state, 3);
        PLACED.add(pos);
    }

    /** Puts the world back the way it was. */
    public static void clear() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (ArmorStand stand : ACTORS) stand.discard();
            for (BlockPos pos : PLACED) mc.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        ACTORS.clear();
        PLACED.clear();
    }
}
