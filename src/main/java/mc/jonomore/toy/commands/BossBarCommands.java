package mc.jonomore.toy.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import mc.jonomore.toy.bossbar.CompassBar;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.function.Function;

public class BossBarCommands {
  public static LiteralArgumentBuilder<CommandSourceStack> createCommand(Plugin plugin) {
    return Commands.literal("bar")
      .then(Commands.literal("compass")
        .executes(ctx -> {
          if (ctx.getSource().getSender() instanceof Player player) {
            CompassBar.toggle(plugin, player);
          }
          return Command.SINGLE_SUCCESS;
        })
        .then(Commands.literal("north")
          .executes(ctx -> target(plugin, ctx, "north", p -> null)))
        .then(Commands.literal("spawn")
          .executes(ctx -> target(plugin, ctx, "world spawn", p -> p.getWorld().getSpawnLocation())))
        .then(Commands.literal("here")
          .executes(ctx -> target(plugin, ctx, "your current position", Player::getLocation)))
        .then(Commands.literal("target")
          .then(Commands.argument("x", DoubleArgumentType.doubleArg())
            .then(Commands.argument("z", DoubleArgumentType.doubleArg())
              .executes(ctx -> {
                double x = DoubleArgumentType.getDouble(ctx, "x");
                double z = DoubleArgumentType.getDouble(ctx, "z");
                return target(plugin, ctx, "%.1f, %.1f".formatted(x, z),
                  p -> new Location(p.getWorld(), x, p.getY(), z));
              }))))
      );
  }

  private static int target(Plugin plugin, CommandContext<CommandSourceStack> ctx, String what,
                            Function<Player, Location> where) {
    if (ctx.getSource().getSender() instanceof Player player) {
      if (!CompassBar.isShowing(player)) CompassBar.showBar(plugin, player);
      CompassBar.setTarget(player, where.apply(player));
      player.sendMessage(MiniMessage.miniMessage().deserialize("Compass now points to <yellow>" + what + "</yellow>."));
    }
    return Command.SINGLE_SUCCESS;
  }
}
