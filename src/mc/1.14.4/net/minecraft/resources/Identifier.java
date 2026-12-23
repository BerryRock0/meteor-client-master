/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package net.minecraft.resources;

import com.mojang.serialization.DataResult;
import net.minecraft.IdentifierException;

/**
 * Compatibility shim: 26.x renamed {@code ResourceLocation} to {@code Identifier}.
 *
 * <p>In all older versions the same concept is called {@code ResourceLocation}. This shim extends
 * it so shared code can use the 26.x name everywhere, while every Minecraft API still receives a
 * genuine {@code ResourceLocation}.</p>
 */
public class Identifier extends ResourceLocation {
    public Identifier(String namespace, String path) { super(namespace, path); }
    public Identifier(String id) { this(namespaceOf(id), pathOf(id)); }

    private static String namespaceOf(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    private static String pathOf(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    public static Identifier parse(String id) {
        Identifier result = tryParse(id);
        if (result == null) throw new IdentifierException("Invalid identifier: " + id);
        return result;
    }

    public static Identifier tryParse(String id) {
        if (id == null) return null;
        int colon = id.indexOf(':');
        if (colon < 0) return tryCreate("minecraft", id);
        return tryCreate(id.substring(0, colon), id.substring(colon + 1));
    }

    public static Identifier withDefaultNamespace(String path) {
        return new Identifier("minecraft", path);
    }

    public static Identifier fromNamespaceAndPath(String namespace, String path) {
        return new Identifier(namespace, path);
    }

    public static DataResult<Identifier> read(String id) {
        Identifier result = tryParse(id);
        return result == null
            ? DataResult.error(() -> "Invalid identifier: " + id)
            : DataResult.success(result);
    }

        int start = reader.getCursor();
        while (reader.canRead() && isAllowed(reader.peek())) reader.skip();
        return parse(reader.getString().substring(start, reader.getCursor()));
    }

        Identifier result = read(reader);
        return result;
    }

    private static Identifier tryCreate(String namespace, String path) {
        try { return new Identifier(namespace, path); }
        catch (Throwable t) { return null; }
    }

    private static boolean isAllowed(char c) {
        return c == ':' || c == '/' || c == '.' || c == '_' || c == '-' ||
            (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
    }
}
