package meteordevelopment.meteorclient.commands.commands;

import meteordevelopment.meteorclient.mc.Vanilla;
import meteordevelopment.meteorclient.commands.Command;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.world.item.ItemStack;

public class GiveCommand extends Command {
    public GiveCommand() {
        super("give", "Gives you any item.");
    }
}
