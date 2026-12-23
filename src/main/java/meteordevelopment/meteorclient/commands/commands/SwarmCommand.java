/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.commands.commands;

import it.unimi.dsi.fastutil.objects.ObjectIntImmutablePair;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.swarm.Swarm;
import meteordevelopment.meteorclient.systems.modules.misc.swarm.SwarmConnection;
import meteordevelopment.meteorclient.systems.modules.misc.swarm.SwarmWorker;
import meteordevelopment.meteorclient.utils.misc.text.MeteorClickEvent;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Random;

public class SwarmCommand extends Command {
    private @Nullable ObjectIntPair<String> pendingConnection;

    public SwarmCommand() {
        super("swarm", "Sends commands to connected swarm workers.");
    }


    @Override
    public void run(String label, java.util.List<String> args) throws Exception {
        Swarm swarm = Modules.get().get(Swarm.class);
        if (args.isEmpty()) { error("Usage: .swarm <disconnect|join|connections|follow|goto|stop|exec|scatter> ..."); return; }
        String sub = args.get(0).toLowerCase();
        switch (sub) {
            case "disconnect" -> {
                if (swarm.isActive()) swarm.close();
                else error("The swarm module must be active to use this command.");
            }
            case "join" -> {
                if (args.size() >= 2 && args.get(1).equalsIgnoreCase("confirm")) {
                    if (pendingConnection == null) { error("No pending swarm connections."); return; }
                    swarm.enable();
                    swarm.close();
                    swarm.mode.set(Swarm.Mode.Worker);
                    swarm.worker = new SwarmWorker(pendingConnection.left(), pendingConnection.rightInt());
                    pendingConnection = null;
                    try { info("Connected to (highlight)%s.", swarm.worker.getConnection()); }
                    catch (NullPointerException _) { error("Error connecting to swarm host."); swarm.close(); swarm.toggle(); }
                    return;
                }
                if (args.size() < 3) { error("Usage: .swarm join <ip> <port>"); return; }
                String ip = args.get(1);
                int port = Integer.parseInt(args.get(2));
                pendingConnection = new ObjectIntImmutablePair<>(ip, port);
                info("Are you sure you want to connect to '%s:%s'?", ip, port);
                info(net.minecraft.network.chat.Component.literal("Click here to confirm").setStyle(Style.EMPTY
                    .applyFormats(ChatFormatting.UNDERLINE, ChatFormatting.GREEN)
                    .withClickEvent(new MeteorClickEvent(".swarm join confirm"))));
            }
            case "connections" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (swarm.isHost()) {
                    if (swarm.host.getConnectionCount() > 0) {
                        ChatUtils.info("--- Swarm Connections (highlight)(%s/%s)(default) ---", swarm.host.getConnectionCount(), swarm.host.getConnections().length);
                        for (int i = 0; i < swarm.host.getConnections().length; i++) {
                            SwarmConnection connection = swarm.host.getConnections()[i];
                            if (connection != null) ChatUtils.info("(highlight)Worker %s(default): %s.", i, connection.getConnection());
                        }
                    } else warning("No active connections");
                } else if (swarm.isWorker()) {
                    info("Connected to (highlight)%s", swarm.worker.getConnection());
                }
            }
            case "follow" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (swarm.isHost()) {
                    swarm.host.sendMessage(label + " " + String.join(" ", args) + (args.size() == 1 ? " " + mc.player.getName().getString() : ""));
                } else if (swarm.isWorker()) {
                    if (args.size() < 2) { error("Usage: .swarm follow <player>"); return; }
                    String name = args.get(1);
                    PathManagers.get().follow(entity -> entity.getName().getString().equalsIgnoreCase(name));
                }
            }
            case "goto" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (args.size() < 3) { error("Usage: .swarm goto <x> <z>"); return; }
                if (swarm.isHost()) swarm.host.sendMessage(label + " " + String.join(" ", args));
                else if (swarm.isWorker()) PathManagers.get().moveTo(new BlockPos(Integer.parseInt(args.get(1)), 0, Integer.parseInt(args.get(2))), true);
            }
            case "stop" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (swarm.isHost()) swarm.host.sendMessage(label + " " + String.join(" ", args));
                else if (swarm.isWorker()) PathManagers.get().stop();
            }
            case "exec" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (args.size() < 2) { error("Usage: .swarm exec <command...>"); return; }
                String cmd = String.join(" ", args.subList(1, args.size()));
                if (swarm.isHost()) swarm.host.sendMessage(".swarm exec " + cmd);
                else if (swarm.isWorker()) ChatUtils.sendPlayerMsg(cmd);
            }
            case "scatter" -> {
                if (!swarm.isActive()) { error("The swarm module must be active to use this command."); return; }
                if (args.size() < 2) { error("Usage: .swarm scatter <radius>"); return; }
                int radius = Integer.parseInt(args.get(1));
                if (swarm.isHost()) swarm.host.sendMessage(label + " " + String.join(" ", args));
                else if (swarm.isWorker()) scatter(radius);
            }
            default -> error("Unknown swarm subcommand (highlight)%s(default).", sub);
        }
    }

    private void scatter(int radius) {
        Random random = new Random();

        double a = random.nextDouble() * 2 * Math.PI;
        double r = radius * Math.sqrt(random.nextDouble());
        double x = mc.player.getX() + r * Math.cos(a);
        double z = mc.player.getZ() + r * Math.sin(a);

        PathManagers.get().stop();
        PathManagers.get().moveTo(new BlockPos((int) x, 0, (int) z), true);
    }
}
