/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.entity;

import meteordevelopment.meteorclient.mc.TypeIds;
import meteordevelopment.meteorclient.mc.Vanilla;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Matches entities, items and block entities by namespaced identifier strings.
 *
 * <p>Type constants differ between Minecraft versions. Matching by identifier keeps the same
 * behaviour everywhere: a type that does not exist in a given version simply never matches.</p>
 */
public final class TypeMatch {
    private TypeMatch() {}

    public static String id(Object type) {
        return Vanilla.typeId(type);
    }

    /** True when {@code type}'s identifier is present in {@code ids}. */
    public static boolean isIn(Collection<String> ids, Object type) {
        return containsId(ids, id(type));
    }

    /** True when the identifier (with or without the {@code minecraft:} prefix) is present. */
    public static boolean containsId(Collection<String> ids, String id) {
        if (ids == null || id == null || id.isEmpty()) return false;
        String shortId = id.substring(id.indexOf(':') + 1);
        for (String value : ids) {
            if (value == null) continue;
            if (value.equals(id) || value.equals(shortId)) return true;
        }
        return false;
    }

    /** Converts typed registry objects into identifier strings for string-list defaults. */
    public static List<String> ids(Collection<?> types) {
        List<String> ids = new ArrayList<>(types.size());
        for (Object type : types) {
            String id = id(type);
            if (!id.isEmpty()) ids.add(id);
        }
        return ids;
    }

    public static boolean isWeapon(Object stackOrItem) {
        return isIn(TypeIds.WEAPONS, stackOrItem);
    }

    public static boolean isShulkerBox(Object item) {
        return isIn(TypeIds.SHULKER_BOXES, item);
    }
}
