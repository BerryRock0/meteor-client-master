/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.systems.waypoints.Waypoint;
import meteordevelopment.meteorclient.systems.waypoints.Waypoints;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;

public class WaypointCommand extends Command {
    public WaypointCommand() {
        super("waypoint", "Manages waypoints.", "wp");
    }

    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        if (args.isEmpty()) { error("Usage: .waypoint <list|get|add|delete|toggle> ..."); return; }
        String sub = args.get(0).toLowerCase();
        switch (sub) {
            case "list" -> {
                if (Waypoints.get().isEmpty()) error("No created waypoints.");
                else {
                    info(ChatFormatting.WHITE + "Created Waypoints:");
                    for (Waypoint waypoint : Waypoints.get()) {
                        info("Name: (highlight)'%s'(default), Dimension: (highlight)%s(default), Pos: (highlight)%s(default)", waypoint.name.get(), waypoint.dimension.get(), waypointPos(waypoint));
                    }
                }
            }
            case "get" -> {
                if (args.size() < 2) { error("Usage: .waypoint get <name>"); return; }
                Waypoint waypoint = getWaypoint(String.join(" ", args.subList(1,args.size())));
                if (waypoint == null) { error("Waypoint not found."); return; }
                info("Name: " + ChatFormatting.WHITE + waypoint.name.get());
                info("Actual Dimension: " + ChatFormatting.WHITE + waypoint.dimension.get());
                info("Position: " + ChatFormatting.WHITE + waypointFullPos(waypoint));
                info("Visible: " + (waypoint.visible.get() ? ChatFormatting.GREEN + "True" : ChatFormatting.RED + "False"));
            }
            case "add" -> {
                if (args.size() < 2) { error("Usage: .waypoint add [x y z] <name>"); return; }
                BlockPos pos;
                String name;
                if (args.size() >= 5 && isInt(args.get(1)) && isInt(args.get(2)) && isInt(args.get(3))) {
                    pos = new BlockPos(Integer.parseInt(args.get(1)), Integer.parseInt(args.get(2)), Integer.parseInt(args.get(3)));
                    name = String.join(" ", args.subList(4, args.size()));
                } else {
                    if (mc.player == null) return;
                    pos = mc.player.blockPosition().above(2);
                    name = String.join(" ", args.subList(1, args.size()));
                }
                Waypoint waypoint = new Waypoint.Builder().name(name).pos(pos).dimension(PlayerUtils.getDimension()).build();
                Waypoints.get().add(waypoint);
                info("Created waypoint with name: (highlight)%s(default)", waypoint.name.get());
            }
            case "delete" -> {
                if (args.size() < 2) { error("Usage: .waypoint delete <name>"); return; }
                Waypoint waypoint = getWaypoint(String.join(" ", args.subList(1,args.size())));
                if (waypoint == null) { error("Waypoint not found."); return; }
                info("The waypoint (highlight)'%s'(default) has been deleted.", waypoint.name.get());
                Waypoints.get().remove(waypoint);
            }
            case "toggle" -> {
                if (args.size() < 2) { error("Usage: .waypoint toggle <name>"); return; }
                Waypoint waypoint = getWaypoint(String.join(" ", args.subList(1,args.size())));
                if (waypoint == null) { error("Waypoint not found."); return; }
                waypoint.visible.set(!waypoint.visible.get());
                Waypoints.get().save();
                info("Toggled waypoint (highlight)%s(default).", waypoint.name.get());
            }
            default -> error("Unknown subcommand (highlight)%s(default).", sub);
        }
    }

    private static boolean isInt(String s) {
        try { Integer.parseInt(s); return true; } catch (NumberFormatException e) { return false; }
    }

    private static Waypoint getWaypoint(String name) {
        for (Waypoint wp : Waypoints.get()) {
            if (wp.name.get().equalsIgnoreCase(name)) return wp;
        }
        return null;
    }

    private String waypointPos(Waypoint waypoint) {
        return "X: " + waypoint.pos.get().getX() + " Z: " + waypoint.pos.get().getZ();
    }

    private String waypointFullPos(Waypoint waypoint) {
        return "X: " + waypoint.pos.get().getX() + ", Y: " + waypoint.pos.get().getY() + ", Z: " + waypoint.pos.get().getZ();
    }
}
