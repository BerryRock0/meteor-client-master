/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.WorldCoordinate;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class BlockPosArgumentType implements ArgumentType<BlockPosArgumentType.PosArgument> {
    private static final Collection<String> EXAMPLES = Arrays.asList("0 0 0", "~ ~ ~", "^ ^ ^", "^1 ^ ^-5", "~0.5 ~1 ~-5");
    public static final SimpleCommandExceptionType UNLOADED_EXCEPTION = new SimpleCommandExceptionType(Component.literal("You can't use this command in unloaded chunks."));
    public static final SimpleCommandExceptionType OUT_OF_WORLD_EXCEPTION = new SimpleCommandExceptionType(Component.literal("Coordinates are out of world bounds."));
    public static final SimpleCommandExceptionType OUT_OF_BOUNDS_EXCEPTION = new SimpleCommandExceptionType(Component.literal("The specified block position is out of allowed range."));

    public static BlockPosArgumentType blockPos() {
        return new BlockPosArgumentType();
    }

    public static BlockPos getLoadedBlockPos(CommandContext<?> context, String name) throws CommandSyntaxException {
        BlockPos blockPos = getBlockPos(context, name);
        if (mc.level == null || !mc.level.hasChunk(blockPos.getX() >> 4, blockPos.getZ() >> 4)) {
            throw UNLOADED_EXCEPTION.create();
        } else if (!mc.level.isInWorldBounds(blockPos)) {
            throw OUT_OF_WORLD_EXCEPTION.create();
        } else {
            return blockPos;
        }
    }

    public static BlockPos getBlockPos(CommandContext<?> context, String name) {
        return context.getArgument(name, PosArgument.class).getBlockPos(context.getSource());
    }

    public static <S> BlockPos getValidBlockPos(CommandContext<S> context, String name) throws CommandSyntaxException {
        BlockPos blockPos = getBlockPos(context, name);
        if (!Level.isInSpawnableBounds(blockPos)) {
            throw OUT_OF_BOUNDS_EXCEPTION.create();
        } else {
            return blockPos;
        }
    }

    public PosArgument parse(StringReader stringReader) throws CommandSyntaxException {
        return stringReader.canRead() && stringReader.peek() == '^' ? LookingPosArgument.parse(stringReader) : DefaultPosArgument.parse(stringReader);
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (!(context.getSource() instanceof SuggestionContext suggestionProvider)) {
            return Suggestions.empty();
        } else {
            String string = builder.getRemaining();
            Collection<SuggestionContext.TextCoordinates> collection;
            if (!string.isEmpty() && string.charAt(0) == '^') {
                collection = Collections.singleton(SuggestionContext.TextCoordinates.DEFAULT_LOCAL);
            } else {
                collection = suggestionProvider.relevantCoordinates();
            }

            return SuggestionContext.suggestCoordinates(string, collection, builder, Commands.createValidator(reader -> parse(reader)));
        }
    }

    @Override
    public Collection<String> getExamples() {
        return EXAMPLES;
    }

    public interface PosArgument {
        <S> Vec3 getPosition(S var1);

        <S> Vec2 getRotation(S var1);

        default <S> BlockPos getBlockPos(S source) {
            return BlockPos.containing(this.getPosition(source));
        }

        boolean isXRelative();

        boolean isYRelative();

        boolean isZRelative();
    }

    public static class DefaultPosArgument implements PosArgument {
        private final WorldCoordinate x;
        private final WorldCoordinate y;
        private final WorldCoordinate z;

        public DefaultPosArgument(WorldCoordinate x, WorldCoordinate y, WorldCoordinate z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public static DefaultPosArgument parse(StringReader reader) throws CommandSyntaxException {
            int i = reader.getCursor();
            WorldCoordinate coordinateArgument = WorldCoordinate.parseDouble(reader, false);
            if (reader.canRead() && reader.peek() == ' ') {
                reader.skip();
                WorldCoordinate coordinateArgument2 = WorldCoordinate.parseDouble(reader, false);
                if (reader.canRead() && reader.peek() == ' ') {
                    reader.skip();
                    WorldCoordinate coordinateArgument3 = WorldCoordinate.parseDouble(reader, false);
                    return new DefaultPosArgument(coordinateArgument, coordinateArgument2, coordinateArgument3);
                } else {
                    reader.setCursor(i);
                    throw new SimpleCommandExceptionType(Component.literal("Incomplete / not a vector (expected 3 coords)")).createWithContext(reader);
                }
            } else {
                reader.setCursor(i);
                throw new SimpleCommandExceptionType(Component.literal("Incomplete / not a vector (expected 3 coords)")).createWithContext(reader);
            }
        }

        @Override
        public <S> Vec3 getPosition(S source) {
            Vec3 vec3d = source instanceof SuggestionContext sc ? sc.position() : Vec3.ZERO;
            return new Vec3(this.x.get(vec3d.x), this.y.get(vec3d.y), this.z.get(vec3d.z));
        }

        @Override
        public <S> Vec2 getRotation(S source) {
            Vec2 rotation = source instanceof SuggestionContext sc && sc.entity() != null ? sc.entity().getRotationVector() : Vec2.ZERO;
            return new Vec2((float) this.x.get(rotation.x), (float) this.y.get(rotation.y));
        }

        @Override
        public boolean isXRelative() {
            return this.x.isRelative();
        }

        @Override
        public boolean isYRelative() {
            return this.y.isRelative();
        }

        @Override
        public boolean isZRelative() {
            return this.z.isRelative();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            } else if (!(o instanceof DefaultPosArgument that)) {
                return false;
            } else {
                return this.x.equals(that.x) && this.y.equals(that.y) && this.z.equals(that.z);
            }
        }

        @Override
        public int hashCode() {
            int i = this.x.hashCode();
            i = 31 * i + this.y.hashCode();
            return 31 * i + this.z.hashCode();
        }
    }

    public static class LookingPosArgument implements PosArgument {
        private final double x;
        private final double y;
        private final double z;

        public LookingPosArgument(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public static LookingPosArgument parse(StringReader reader) throws CommandSyntaxException {
            int i = reader.getCursor();
            double d = readCoordinate(reader, i);
            if (reader.canRead() && reader.peek() == ' ') {
                reader.skip();
                double e = readCoordinate(reader, i);
                if (reader.canRead() && reader.peek() == ' ') {
                    reader.skip();
                    double f = readCoordinate(reader, i);
                    return new LookingPosArgument(d, e, f);
                } else {
                    reader.setCursor(i);
                    throw new SimpleCommandExceptionType(Component.literal("Incomplete / not a vector (expected 3 coords)")).createWithContext(reader);
                }
            } else {
                reader.setCursor(i);
                throw new SimpleCommandExceptionType(Component.literal("Incomplete / not a vector (expected 3 coords)")).createWithContext(reader);
            }
        }

        private static double readCoordinate(StringReader reader, int startingCursorPos) throws CommandSyntaxException {
            if (!reader.canRead()) {
                throw WorldCoordinate.ERROR_EXPECTED_DOUBLE.createWithContext(reader);
            } else if (reader.peek() != '^') {
                reader.setCursor(startingCursorPos);
                throw new SimpleCommandExceptionType(Component.literal("Mixed coord type (expected all local '^' or all world '~'/abs)")).createWithContext(reader);
            } else {
                reader.skip();
                return reader.canRead() && reader.peek() != ' ' ? reader.readDouble() : 0.0;
            }
        }

        @Override
        public <S> Vec3 getPosition(S source) {
            Vec2 rotation = source instanceof SuggestionContext sc && sc.entity() != null ? sc.entity().getRotationVector() : Vec2.ZERO;
            Vec3 pos = source instanceof SuggestionContext sc ? sc.position() : Vec3.ZERO;
            float f = Mth.cos((rotation.y + 90.0F) * (float) (Math.PI / 180.0));
            float g = Mth.sin((rotation.y + 90.0F) * (float) (Math.PI / 180.0));
            float h = Mth.cos(-rotation.x * (float) (Math.PI / 180.0));
            float i = Mth.sin(-rotation.x * (float) (Math.PI / 180.0));
            float j = Mth.cos((-rotation.x + 90.0F) * (float) (Math.PI / 180.0));
            float k = Mth.sin((-rotation.x + 90.0F) * (float) (Math.PI / 180.0));
            Vec3 vec3d2 = new Vec3(f * h, i, g * h);
            Vec3 vec3d3 = new Vec3(f * j, k, g * j);
            Vec3 vec3d4 = vec3d2.cross(vec3d3).scale(-1.0);
            double d = vec3d2.x * this.z + vec3d3.x * this.y + vec3d4.x * this.x;
            double e = vec3d2.y * this.z + vec3d3.y * this.y + vec3d4.y * this.x;
            double l = vec3d2.z * this.z + vec3d3.z * this.y + vec3d4.z * this.x;
            return new Vec3(pos.x + d, pos.y + e, pos.z + l);
        }

        @Override
        public <S> Vec2 getRotation(S source) {
            return Vec2.ZERO;
        }

        @Override
        public boolean isXRelative() {
            return true;
        }

        @Override
        public boolean isYRelative() {
            return true;
        }

        @Override
        public boolean isZRelative() {
            return true;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            } else if (!(o instanceof LookingPosArgument that)) {
                return false;
            } else {
                return this.x == that.x && this.y == that.y && this.z == that.z;
            }
        }

        @Override
        public int hashCode() {
            return Mth.floor(x) * 31 * Mth.floor(y) * Mth.floor(z);
        }
    }
}
