package vsnowy.command;

import java.sql.SQLException;
import java.util.Optional;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import vsnowy.packet.WeatherPacketHandler;

public class SnowCommand {
    private final ProxyServer server;
    private final WeatherPacketHandler weatherPacketHandler;

    public SnowCommand(ProxyServer server, WeatherPacketHandler weatherPacketHandler) {
        this.server = server;
        this.weatherPacketHandler = weatherPacketHandler;
    }

    public BrigadierCommand createCommand() {
        LiteralCommandNode<CommandSource> rootNode = BrigadierCommand.literalArgumentBuilder("snow")
                // .requires(source -> source.hasPermission("snow.use"))
                .then(buildActionBranch("enable", true))
                .then(buildActionBranch("disable", false))
                .build();

        return new BrigadierCommand(rootNode);
    }

    private LiteralArgumentBuilder<CommandSource> buildActionBranch(String actionName, boolean enable) {
        return BrigadierCommand.literalArgumentBuilder(actionName)
                .executes(ctx -> handleSelf(ctx, enable))
                .then(BrigadierCommand.requiredArgumentBuilder("player", StringArgumentType.word())
                        .requires(source -> source.hasPermission("snow.others"))
                        .suggests((ctx, builder) -> {
                            String remaining = builder.getRemainingLowerCase();
                            server.getAllPlayers().stream()
                                    .map(Player::getUsername)
                                    .filter(name -> name.toLowerCase().startsWith(remaining))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(ctx -> handleOther(ctx, enable)));
    }

    // /snow enable | /snow disable
    private int handleSelf(CommandContext<CommandSource> ctx, boolean enable) {
        if (!(ctx.getSource() instanceof Player player)) {
            ctx.getSource()
                    .sendMessage(Component.text(
                            "Из консоли укажите ник: /snow " + (enable ? "enable" : "disable") + " <игрок>",
                            NamedTextColor.RED));
            return 0;
        }

        toggleSnowForPlayer(player, enable);
        player.sendMessage(
                Component.text("Снег " + (enable ? "включен" : "выключен") + ". Необходимо перезайти, чтобы изменения вступили в силу.", NamedTextColor.GREEN));
        return 1;
    }

    // /snow enable <player> | /snow disable <player>
    private int handleOther(CommandContext<CommandSource> ctx, boolean enable) {
        CommandSource source = ctx.getSource();
        String targetName = ctx.getArgument("player", String.class);
        Optional<Player> targetOpt = server.getPlayer(targetName);

        if (targetOpt.isEmpty()) {
            source.sendMessage(Component.text("Игрок " + targetName + " не найден на сервере.", NamedTextColor.RED));
            return 0;
        }

        Player target = targetOpt.get();
        toggleSnowForPlayer(target, enable);
        source.sendMessage(Component.text(
                "Снег " + (enable ? "включен" : "выключен") + " для игрока " + target.getUsername() + ".",
                NamedTextColor.GREEN));
        return 1;
    }

    private void toggleSnowForPlayer(Player player, boolean enable) {
        try {
            weatherPacketHandler.setSnow(player.getUniqueId().toString(), player.getUsername(), enable);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
