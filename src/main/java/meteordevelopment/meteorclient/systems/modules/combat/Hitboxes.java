/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import java.util.List;
import meteordevelopment.meteorclient.utils.entity.TypeMatch;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import org.joml.Vector3d;

public class Hitboxes extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<List<String>> entities = sgGeneral.add(new StringListSetting.Builder()
        .name("entities")
        .description("Which entities to target.")
        .build()
    );

   public final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("Select hitbox expland mode.")
        .defaultValue(Mode.Margin)
        .build()
    );
    
    public final Setting<Double> value = sgGeneral.add(new DoubleSetting.Builder()
        .name("expand")
        .description("How much to expand the hitbox of the entity.")
        .defaultValue(0.5)
        .visible(() -> mode.get() == Mode.Margin)
        .build()
    );
    
    public final Setting<Vector3d> box = sgGeneral.add(new Vector3dSetting.Builder()
        .name("box")
        .description("Entites box.")
        .defaultValue(0, 0, 0)
        .visible(() -> mode.get() == Mode.Box)
        .build()
    );

    public Hitboxes() {
        super(Categories.Combat, "hitboxes", "Expands an entity's hitboxes.");
    }

    public double getEntityValue(Entity entity)
    {
        if (isActive() && TypeMatch.isIn(entities.get(), entity.getType()))
			return value.get();

        return 0;
    }
    
    public AABB getEntityBox(Entity entity)
    {
		if (isActive())
			return new AABB(entity.bb.minX - box.get().x, entity.bb.minY - box.get().y, entity.bb.minZ - box.get().z, entity.bb.maxX + box.get().x, entity.bb.maxY + box.get().y, entity.bb.maxZ + box.get().z);
			
		return entity.bb;		
	}
    
    public enum Mode
    {
        Margin,
        Box
    }
}
