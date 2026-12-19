/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

@Mixin(Entity.class)
public interface EntityAccessor {
    Map<Entity, Boolean> FORCED_IN_WATER = Collections.synchronizedMap(new WeakHashMap<>());

    @Invoker("setPos")
    void meteor$invokeSetPos(double x, double y, double z);

    @Accessor("id")
    int meteor$getId();

    @Accessor("id")
    void meteor$setId(int id);

    default void meteor$setInWater(boolean touchingWater) {
        FORCED_IN_WATER.put((Entity) (Object) this, touchingWater);
    }
}
