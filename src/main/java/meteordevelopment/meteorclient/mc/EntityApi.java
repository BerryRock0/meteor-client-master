package meteordevelopment.meteorclient.mc;

import meteordevelopment.meteorclient.utils.entity.TypeMatch;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Minecraft-facing API adapter for entity-related operations.
 * BlockUtils/EntityUtils and other code can delegate here.
 */
public final class EntityApi {
    private EntityApi() {}

    public static boolean isAttackable(EntityType<?> type) {
        return !TypeMatch.isIn(TypeIds.ATTACKABLE_BLACKLIST, type);
    }

    public static boolean isRideable(EntityType<?> type) {
        return TypeMatch.isIn(TypeIds.RIDEABLE, type);
    }

    public static float getTotalHealth(LivingEntity target) {
        return target.getHealth() + target.getAbsorptionAmount();
    }

    public static int getPing(Player player) {
        if (mc.getConnection() == null) return 0;
        PlayerInfo playerListEntry = mc.getConnection().getPlayerInfo(player.getUUID());
        if (playerListEntry == null) return 0;
        return playerListEntry.getLatency();
    }

    public static GameType getGameMode(Player player) {
        if (player == null) return null;
        if (mc.getConnection() == null) return null;
        PlayerInfo playerListEntry = mc.getConnection().getPlayerInfo(player.getUUID());
        if (playerListEntry == null) return null;
        return playerListEntry.getGameMode();
    }

    public static boolean isAboveWater(Entity entity) {
        BlockPos.MutableBlockPos blockPos = entity.blockPosition().mutable();
        int bottom = mc.level.getMinY();

        while (blockPos.getY() > bottom) {
            BlockState state = mc.level.getBlockState(blockPos);
            if (Vanilla.blocksMotion(state)) break;
            if (state.getFluidState().is(FluidTags.WATER)) return true;
            blockPos.move(0, -1, 0);
        }

        return false;
    }

    public static boolean isInCobweb(Entity entity) {
        return mc.level.getBlockStatesIfLoaded(entity.getBoundingBox()).anyMatch(state -> state.is(Blocks.COBWEB));
    }
}
