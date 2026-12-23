/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules.combat;

import meteordevelopment.meteorclient.utils.entity.TypeMatch;
import meteordevelopment.meteorclient.mc.InventoryUtils;


import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.EntityAgeTest;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.meteorclient.utils.entity.clone.CloneEntity;
import meteordevelopment.meteorclient.utils.misc.MathUtils;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.TickRate;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class KillAura extends Module
{
	private final SettingGroup sgBehaviour = settings.createGroup("Behaviour");
	private final SettingGroup sgFilters = settings.createGroup("Filters");
    private final SettingGroup sgTargets = settings.createGroup("Targets");

	//Behaviour
    private final Setting<Double> range = sgBehaviour.add(new DoubleSetting.Builder()
        .name("range")
        .description("The maximum range the entity can be to attack it.")
        .defaultValue(4.5)
        .build()
    );

    private final Setting<Double> wallsRange = sgBehaviour.add(new DoubleSetting.Builder()
        .name("walls-range")
        .description("The maximum range the entity can be attacked through walls.")
        .defaultValue(3.5)
        .build()
    );	
	
	private final Setting<Integer> maxTargets = sgBehaviour.add(new IntSetting.Builder()
        .name("max-targets")
        .description("How many entities to target at once.")
        .defaultValue(1)
        .build()
    );	

	    private final Setting<Boolean> customDelay = sgBehaviour.add(new BoolSetting.Builder()
        .name("custom-delay")
        .description("Use a custom delay instead of the vanilla cooldown.")
        .defaultValue(false)
        .build()
    );    
	

	private final Setting<Integer> hitDelay = sgBehaviour.add(new IntSetting.Builder()
        .name("hit-delay")
        .description("How fast you hit the entity in ticks.")
        .defaultValue(11)
        .build()
    );
	
	private final Setting<RotationMode> rotation = sgBehaviour.add(new EnumSetting.Builder<RotationMode>()
        .name("rotate")
        .description("Determines when you should rotate towards the target.")
        .defaultValue(RotationMode.Always)
        .build()
    );
	
	private final Setting<SortPriority> priority = sgBehaviour.add(new EnumSetting.Builder<SortPriority>()
        .name("priority")
        .description("How to filter targets within range.")
        .defaultValue(SortPriority.ClosestAngle)
        .build()
    );


	
	//Filters
    private final Setting<EntityAgeTest> passiveMobAgeFilter = sgFilters.add(new EnumSetting.Builder<EntityAgeTest>()
        .name("passive-mob-age-filter")
        .description("Determines the age of passive mobs to target (animals, villagers).")
        .defaultValue(EntityAgeTest.Adult)
        .build()
    );

    private final Setting<EntityAgeTest> hostileMobAgeFilter = sgFilters.add(new EnumSetting.Builder<EntityAgeTest>()
        .name("hostile-mob-age-filter")
        .description("Determines the age of hostile mobs to target (zombies, piglins, hoglins, zoglins).")
        .defaultValue(EntityAgeTest.Both)
        .build()
    );

    private final Setting<Boolean> attackNamed = sgFilters.add(new BoolSetting.Builder()
        .name("attack-named")
        .description("Whether or not to attack mobs with a name.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> attackPassive = sgFilters.add(new BoolSetting.Builder()
        .name("attack-passive")
        .description("Will only attack sometimes passive mobs if they are targeting you.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> attackTamed = sgFilters.add(new BoolSetting.Builder()
        .name("attack-tamed")
        .description("Will avoid attacking mobs you tamed.")
        .defaultValue(false)
        .build()
    );	

	//Targets
	private final Setting<List<String>> entities = sgTargets.add(new StringListSetting.Builder()
        .name("entities")
        .description("Entities to attack.")
        .defaultValue("player")
        .build()
    );


    private final List<Entity> targets = new ArrayList<>();
    private int switchTimer, hitTimer;
    public boolean attacking;

    public KillAura() {
        super(Categories.Combat, "kill-aura", "Attacks specified entities around you.");
    }

    @Override
    public void onActivate()
    {}

    @Override
    public void onDeactivate()
    {
        targets.clear();
        stopAttacking();
    }

    @EventHandler
    private void onTick(TickEvent.Pre event)
    {
        if (!mc.player.isAlive() || PlayerUtils.getGameMode() == GameType.SPECTATOR)
        {
            stopAttacking();
            return;
        }

        targets.clear();
        TargetUtils.getList(targets, this::entityCheck, priority.get(), maxTargets.get());

        if (targets.isEmpty())
        {
            stopAttacking();
            return;
        }

        Entity primary = targets.getFirst();
        
        attacking = true;
        
        if (rotation.get() == RotationMode.Always)
            Rotations.rotate(Rotations.getYaw(primary), Rotations.getPitch(primary, Target.Body));

        if (delayCheck())
			targets.forEach(this::attack);
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send event)
    {}

    private void stopAttacking()
    {
        if (!attacking)
			return;

        attacking = false;
    }

    private boolean entityCheck(Entity entity)
    {
		AABB hitbox = entity.getBoundingBox();
		
        if (entity.equals(mc.player) || entity.equals(mc.getCameraEntity()))
			return false;
			
        if ((entity instanceof LivingEntity livingEntity && livingEntity.isDeadOrDying()) || !entity.isAlive())
            return false;

        if (!PlayerUtils.isWithin(
            MathUtils.clamp(mc.player.getX(), hitbox.minX, hitbox.maxX),
            MathUtils.clamp(mc.player.getY(), hitbox.minY, hitbox.maxY),
            MathUtils.clamp(mc.player.getZ(), hitbox.minZ, hitbox.maxZ),
            range.get()
        )) 
        return false;

        if (!TypeMatch.isIn(entities.get(), entity.getType()))
			return false;
			
        if (entity.hasCustomName())
			return attackNamed.get();

			
        if (!PlayerUtils.canSeeEntity(entity) && !PlayerUtils.isWithin(entity, wallsRange.get()))
			return false;
        
        if (entity instanceof OwnableEntity tameable) 
			if(tameable.getOwner() != null && tameable.getOwner().equals(mc.player))
				return attackTamed.get();

        if (Vanilla.isEnderman(entity) && !Vanilla.isCreepy(entity))
			return attackPassive.get();
				
        if ((entity instanceof Piglin || entity instanceof ZombifiedPiglin || entity instanceof Wolf) && !((Mob) entity).isAggressive())
            return attackPassive.get();
        
        if (entity instanceof Player player)
        {
            if (player.isCreative())
				return false;
				
            if (!Friends.get().shouldAttack(player))
				return false;
				
            if (player instanceof CloneEntity clone && clone.noHit)
				return false;
        }
        
        if (entity instanceof LivingEntity livingEntity)
        {
            // Hostile mobs with baby variants (zombies, piglins, hoglins, zoglins)
            if (entity instanceof Zombie || entity instanceof Piglin || entity instanceof Hoglin || entity instanceof Zoglin)
                return hostileMobAgeFilter.get().test(livingEntity);

            // Passive mobs with baby variants (animals, villagers)
            if (entity instanceof AgeableMob && (!(entity instanceof Frog || entity instanceof Parrot)))
                passiveMobAgeFilter.get().test(livingEntity);
        }
        return true;
    }

    private boolean delayCheck() 
    {
        if (switchTimer > 0)
        {
            switchTimer--;
            return false;
        }

        float delay = (customDelay.get()) ? hitDelay.get() : 0.5f;
        if (customDelay.get())
        {
            if (hitTimer < delay)
            {
                hitTimer++;
                return false;
            }

            return true;
        }

        return mc.player.getAttackStrengthScale(delay) >= 1;
    }

    private void attack(Entity target)
    {
        if (rotation.get() == RotationMode.OnHit)
            Rotations.rotate(Rotations.getYaw(target), Rotations.getPitch(target, Target.Body));

        mc.gameMode.attack(mc.player, target);
        Vanilla.swing(mc.player, InteractionHand.MAIN_HAND);

        hitTimer = 0;
    }

    public Entity getTarget()
    {
        if (!targets.isEmpty())
			return targets.getFirst();

        return null;
    }

    @Override
    public String getInfoString()
    {
        if (!targets.isEmpty())
			return EntityUtils.getName(getTarget());

        return null;
    }

    public enum AttackItems
    {
        Weapons,
        All
    }

    public enum RotationMode
    {
        Always,
        OnHit,
        None
    }
}
