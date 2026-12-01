package dev.tqqn.referee.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.*;
import dev.tqqn.referee.match.Match;
import dev.tqqn.referee.player.Role;
import dev.tqqn.referee.state.AbstractState;
import dev.tqqn.referee.state.MatchState;
import dev.tqqn.referee.state.buildin.WaitingState;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

/**
 * Built-in admin commands to move a match through its states while testing or running events.
 * Registered by {@link Match#start()} unless the match turns them off with {@code adminCommands()}.
 *
 * @author Tqqn (tqqn.dev)
 * Created on 01/12/2026
 */
@CommandAlias("referee|ref")
@CommandPermission(MatchCommand.PERMISSION)
public final class MatchCommand extends BaseCommand {

    public static final String PERMISSION = "referee.admin";

    private final Match<?> match;

    public MatchCommand(Match<?> match) {
        this.match = match;
    }

    @Default
    @Description("Lists the Referee admin commands.")
    public void help(CommandSender sender) {
        send(sender, "<gold>---- <yellow>Referee <gold>----");
        send(sender, "<yellow>/referee info <gray>- the current state, timer and players");
        send(sender, "<yellow>/referee nextstate <gray>- skip to the next state");
        send(sender, "<yellow>/referee previousstate <gray>- go back to the previous state");
        send(sender, "<yellow>/referee freeze <gray>- pause or resume the current state's timer");
        send(sender, "<yellow>/referee quickstart <gray>- start the lobby countdown at 10 seconds");
        send(sender, "<yellow>/referee forcestart <gray>- the same, even without enough players");
    }

    @Subcommand("info")
    @Description("Shows the current state, timer and players.")
    public void info(CommandSender sender) {
        if (!running(sender)) return;
        final MatchState state = match.getState().orElseThrow();
        String timer = "no timer";
        if (state instanceof AbstractState<?> timed) {
            if (timed.getDuration() > 0) timer = timed.getTimeLeft() + "s left";
            if (timed.isFrozen()) timer += ", frozen";
        }
        final long spectators = match.getPlayers().values().stream().filter(p -> p.getRole() == Role.SPECTATOR).count();
        send(sender, "<gray>State: <white>" + state.name() + " <dark_gray>(" + timer + ")");
        send(sender, "<gray>Status: <white>" + match.getStatus());
        send(sender, "<gray>Players: <white>" + match.getAlive().size() + " playing<gray>, <white>" + spectators + " spectating");
    }

    @Subcommand("nextstate|skip")
    @Description("Skips to the next state.")
    public void nextState(CommandSender sender) {
        if (!running(sender)) return;
        match.peekNextState().ifPresentOrElse(next -> {
            match.nextState();
            success(sender, "Skipped to the " + next.name() + " state.");
        }, () -> error(sender, "There is no next state."));
    }

    @Subcommand("previousstate|back")
    @Description("Goes back to the previous state.")
    public void previousState(CommandSender sender) {
        if (!running(sender)) return;
        match.previousState().ifPresentOrElse(
                previous -> success(sender, "Went back to the " + previous.name() + " state."),
                () -> error(sender, "There is no previous state."));
    }

    @Subcommand("freeze")
    @Description("Pauses or resumes the current state's timer.")
    public void freeze(CommandSender sender) {
        if (!running(sender)) return;
        final boolean frozen = match.toggleFreeze();
        final String message = "<aqua>" + sender.getName() + " " + (frozen ? "<red>froze" : "<green>unfroze") + " <aqua>the game.";
        Bukkit.getOnlinePlayers().stream().filter(p -> p.hasPermission(PERMISSION)).forEach(p -> send(p, message));
        if (!(sender instanceof org.bukkit.entity.Player)) send(sender, message);
    }

    @Subcommand("quickstart")
    @Description("Starts the lobby countdown at 10 seconds.")
    public void quickStart(CommandSender sender) {
        final WaitingState<?> lobby = lobby(sender);
        if (lobby == null) return;
        if (!match.canStart()) {
            error(sender, "Not enough players. Use /referee forcestart to start anyway.");
            return;
        }
        lobby.forceStart();
        success(sender, "Quick started the game.");
    }

    @Subcommand("forcestart")
    @Description("Starts the lobby countdown at 10 seconds, even without enough players.")
    public void forceStart(CommandSender sender) {
        final WaitingState<?> lobby = lobby(sender);
        if (lobby == null) return;
        lobby.forceStart();
        success(sender, "Force started the game.");
    }

    private boolean running(CommandSender sender) {
        if (match.getState().isPresent()) return true;
        error(sender, "The match isn't running.");
        return false;
    }

    private WaitingState<?> lobby(CommandSender sender) {
        if (!running(sender)) return null;
        if (match.getState().orElseThrow() instanceof WaitingState<?> lobby) return lobby;
        error(sender, "The match isn't in the lobby.");
        return null;
    }

    private static void success(CommandSender sender, String message) {
        send(sender, "<green>" + message);
    }

    private static void error(CommandSender sender, String message) {
        send(sender, "<red>" + message);
    }

    private static void send(CommandSender sender, String miniMessage) {
        sender.sendMessage(MiniMessage.miniMessage().deserialize(miniMessage));
    }
}
