/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.entity;

import meteordevelopment.meteorclient.mc.TypeIds;
import meteordevelopment.meteorclient.mc.Vanilla;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    /** Resolves an entity type by identifier, or null when it does not exist in this version. */
    public static EntityType<?> entityType(String id) {
        Object value = lookup("ENTITY_TYPE", id);
        return value instanceof EntityType<?> type ? type : null;
    }

    /** Resolves an item by identifier, or null when it does not exist in this version. */
    public static Item item(String id) {
        Object value = lookup("ITEM", id);
        return value instanceof Item item ? item : null;
    }

    public static Set<EntityType<?>> entityTypes(Collection<String> ids) {
        Set<EntityType<?>> types = new HashSet<>();
        for (String id : ids) {
            EntityType<?> type = entityType(id);
            if (type != null) types.add(type);
        }
        return types;
    }

    public static Set<Item> items(Collection<String> ids) {
        Set<Item> types = new HashSet<>();
        for (String id : ids) {
            Item item = item(id);
            if (item != null) types.add(item);
        }
        return types;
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

    private static Object lookup(String registryField, String id) {
        if (id == null || id.isEmpty()) return null;

        try {
            Class<?> registryClass;
            try {
                registryClass = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            } catch (ClassNotFoundException e) {
                registryClass = Class.forName("net.minecraft.core.Registry");
            }

            Object registry = registryClass.getField(registryField).get(null);

            Class<?> keyClass;
            try {
                keyClass = Class.forName("net.minecraft.resources.Identifier");
            } catch (ClassNotFoundException e) {
                keyClass = Class.forName("net.minecraft.util.ResourceLocation");
            }

            Constructor<?> constructor = null;
            for (Constructor<?> candidate : keyClass.getDeclaredConstructors()) {
                if (candidate.getParameterCount() == 1 && candidate.getParameterTypes()[0] == String.class) {
                    candidate.setAccessible(true);
                    constructor = candidate;
                    break;
                }
            }

            Method get = null;
            for (Method candidate : registry.getClass().getMethods()) {
                if (candidate.getName().equals("get") && candidate.getParameterCount() == 1
                    && candidate.getParameterTypes()[0].isAssignableFrom(keyClass)) {
                    get = candidate;
                    break;
                }
            }

            if (constructor == null || get == null) return null;

            String fullId = id.contains(":") ? id : "minecraft:" + id;
            return get.invoke(registry, constructor.newInstance(fullId));
        } catch (Throwable t) {
            return null;
        }
    }
}
