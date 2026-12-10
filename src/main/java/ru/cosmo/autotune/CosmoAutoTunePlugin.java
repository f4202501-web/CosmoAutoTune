package ru.cosmo.autotune;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.List;

public class CosmoAutoTunePlugin extends JavaPlugin implements TabCompleter {

    private String currentMode;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getCommand("autotune") != null) {
            getCommand("autotune").setTabCompleter(this);
        }
        currentMode = getConfig().getString("mode", "balanced").toLowerCase();
        applyMode(currentMode);
        getLogger().info("CosmoAutoTune v1.1.0 (Paper/Folia Ready) запущен в режиме: " + currentMode.toUpperCase());
    }

    public boolean applyMode(String mode) {
        String m = mode.toLowerCase();
        int viewDist;
        int simDist;
        int cramming = getConfig().getInt("modes." + m + ".max-entity-cramming", 24);

        switch (m) {
            case "eco" -> {
                viewDist = getConfig().getInt("modes.eco.view-distance", 5);
                simDist = getConfig().getInt("modes.eco.simulation-distance", 4);
            }
            case "balanced" -> {
                viewDist = getConfig().getInt("modes.balanced.view-distance", 7);
                simDist = getConfig().getInt("modes.balanced.simulation-distance", 6);
            }
            case "ultra" -> {
                viewDist = getConfig().getInt("modes.ultra.view-distance", 10);
                simDist = getConfig().getInt("modes.ultra.simulation-distance", 8);
            }
            default -> {
                return false;
            }
        }

        this.currentMode = m;
        getConfig().set("mode", this.currentMode);
        saveConfig();

        Bukkit.getGlobalRegionScheduler().run(this, task -> {
            for (World world : Bukkit.getWorlds()) {
                world.setViewDistance(viewDist);
                world.setSimulationDistance(simDist);
                world.setGameRule(GameRule.MAX_ENTITY_CRAMMING, cramming);
            }
        });
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("autotune")) return false;
        if (!sender.hasPermission("cosmoautotune.admin")) return true;

        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            currentMode = getConfig().getString("mode", "balanced").toLowerCase();
            applyMode(currentMode);
            sender.sendMessage("§a§l[CosmoAutoTune] §fКонфигурация перезагружена! Активный режим: §e" + currentMode.toUpperCase());
            return true;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("mode")) {
            if (applyMode(args[1])) {
                sender.sendMessage("§a§l[CosmoAutoTune] §fРежим оптимизации переключён на: §e" + currentMode.toUpperCase());
            } else {
                sender.sendMessage("§cДоступные режимы: §eeco §7(слабые ПК/пик онлайна), §ebalanced §7(стандарт), §eultra §7(мощное железо)");
            }
            return true;
        }

        sender.sendMessage("§a§l[CosmoAutoTune v1.1.0] §fТекущий режим: §e" + currentMode.toUpperCase());
        sender.sendMessage("§7Переключить: §f/autotune mode <eco | balanced | ultra>");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!sender.hasPermission("cosmoautotune.admin")) return Collections.emptyList();
        if (args.length == 1) return List.of("mode", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("mode")) return List.of("eco", "balanced", "ultra");
        return Collections.emptyList();
    }
}
