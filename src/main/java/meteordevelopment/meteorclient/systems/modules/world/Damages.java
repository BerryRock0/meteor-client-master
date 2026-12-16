/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.world;

import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.utils.entity.TypeMatch;
import java.util.List;

import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;

public class Damages extends Module
{
    private final SettingGroup sgEntities = settings.createGroup("Entities");
    private final SettingGroup sgItems = settings.createGroup("Items");

    public final Setting<List<String>> entities = sgEntities.add(new StringListSetting.Builder()
        .name("entities")
        .description("Select specific entities.")
        .build()
    );

    private final Setting<List<String>> items = sgItems.add(new StringListSetting.Builder()
        .name("items")
        .description("Select specific items.")
        .build()
    );

    public Damages()
    {
        super(Categories.World, "damages", "Removes damage to certain items/entities.");
    }

    public boolean inEntityList(Entity entity)
    {
        return isActive() && TypeMatch.isIn(entities.get(), entity.getType());
    }

    public boolean inItemsList(Item item)
    {
        return isActive() && TypeMatch.isIn(items.get(), item);
    }
}
