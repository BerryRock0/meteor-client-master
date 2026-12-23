/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.entity;

import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

public final class EntityWaterState {
    public static final Map<Entity, Boolean> FORCED_IN_WATER = Collections.synchronizedMap(new WeakHashMap<>());

    private EntityWaterState() {}
}
