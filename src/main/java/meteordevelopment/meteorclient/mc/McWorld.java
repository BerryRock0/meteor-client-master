package meteordevelopment.meteorclient.mc;

import meteordevelopment.meteorclient.utils.world.CardinalDirection;
import meteordevelopment.meteorclient.utils.world.Dir;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

public final class McWorld {
    private McWorld() {}

    public static byte dir(Direction dir) {
        return switch (dir) {
            case UP -> Dir.UP;
            case DOWN -> Dir.DOWN;
            case NORTH -> Dir.NORTH;
            case SOUTH -> Dir.SOUTH;
            case WEST -> Dir.WEST;
            case EAST -> Dir.EAST;
        };
    }

    public static Direction toDirection(CardinalDirection dir) {
        return switch (dir) {
            case North -> Direction.NORTH;
            case East -> Direction.EAST;
            case South -> Direction.SOUTH;
            case West -> Direction.WEST;
        };
    }

    public static CardinalDirection fromDirection(Direction direction) {
        return switch (direction) {
            case NORTH -> CardinalDirection.North;
            case SOUTH -> CardinalDirection.South;
            case WEST -> CardinalDirection.East;
            case EAST -> CardinalDirection.West;
            case DOWN, UP -> null;
        };
    }

    public static boolean isTimePacket(Object packet) {
        return packet instanceof ClientboundSetTimePacket;
    }
}
