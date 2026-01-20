package com.gmail.badfalcon610.frozenfight.command;

import com.gmail.badfalcon610.frozenfight.FrozenFight;
import com.gmail.badfalcon610.frozenfight.item.FFItem;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FFTabCompleter implements TabCompleter {

    private final FrozenFight plugin;

    public FFTabCompleter(FrozenFight plugin) {
        this.plugin = plugin;
    }

    private List<String> getTeams() {
        return plugin.getConfig().getStringList("Team.Names");
    }

    private List<String> getItems() {
        FFItem[] items = FFItem.values();
        List<String> list = new ArrayList<>();
        for (FFItem item : items) {
            list.add(item.name());
        }
        return list;
    }

    private List<String> getColors() {
        List<String> list = new ArrayList<>();
        for (NamedTextColor color : NamedTextColor.NAMES.values()) {
            list.add(color.toString().toUpperCase());
        }
        return list;
    }

    private List<String> getArmors() {
        return Arrays.asList("LEATHER", "CHAINMAIL", "IRON", "GOLDEN", "DIAMOND", "NETHERITE");
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                 @NotNull Command command,
                                                 @NotNull String alias,
                                                 @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (!command.getName().equalsIgnoreCase("ff")) {
            return completions;
        }

        if (args.length == 1) {
            List<String> subcommands = Arrays.asList(
                    "help", "item", "ready", "result", "set", "spect", "stop", "teams", "update"
            );
            return filterStartsWith(subcommands, args[0]);
        }

        if (args.length >= 2) {
            switch (args[0].toLowerCase()) {
                case "item" -> {
                    if (args.length == 2) {
                        return filterStartsWith(Arrays.asList("add", "dur", "list", "rem", "toggle", "type"), args[1]);
                    }
                    if (args.length == 3 && Arrays.asList("add", "dur", "toggle", "rem", "type").contains(args[1].toLowerCase())) {
                        return filterStartsWith(getItems(), args[2]);
                    }
                }
                case "set" -> {
                    if (args.length == 2) {
                        return filterStartsWith(Arrays.asList("lobby", "spawn"), args[1]);
                    }
                    if (args.length == 3 && args[1].equalsIgnoreCase("spawn")) {
                        return filterStartsWith(getTeams(), args[2]);
                    }
                }
                case "spect" -> {
                    if (args.length == 2) {
                        return filterStartsWith(Arrays.asList("add", "remove", "height"), args[1]);
                    }
                    if (args.length == 3 && (args[1].equalsIgnoreCase("add") || args[1].equalsIgnoreCase("remove"))) {
                        return null; // Return null for player name completion
                    }
                }
                case "teams" -> {
                    if (args.length == 2) {
                        return filterStartsWith(Arrays.asList("add", "list", "remove"), args[1]);
                    }
                    if (args.length == 3 && args[1].equalsIgnoreCase("remove")) {
                        return filterStartsWith(getTeams(), args[2]);
                    }
                    if (args.length == 4 && args[1].equalsIgnoreCase("add")) {
                        return filterStartsWith(getColors(), args[3]);
                    }
                    if (args.length == 5 && args[1].equalsIgnoreCase("add")) {
                        return filterStartsWith(getArmors(), args[4]);
                    }
                }
            }
        }

        return completions;
    }

    private List<String> filterStartsWith(List<String> options, String prefix) {
        List<String> filtered = new ArrayList<>();
        String lowerPrefix = prefix.toLowerCase();
        for (String option : options) {
            if (option.toLowerCase().startsWith(lowerPrefix)) {
                filtered.add(option);
            }
        }
        return filtered;
    }
}
