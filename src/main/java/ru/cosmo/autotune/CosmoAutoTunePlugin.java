package ru.cosmo.autotune;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class CosmoAutoTunePlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        Plugin cosmoRam = Bukkit.getPluginManager().getPlugin("CosmoRam");
        if (cosmoRam == null || !cosmoRam.isEnabled()) {
            getLogger().severe("ОШИБКА: Для работы CosmoAutoTune требуется плагин CosmoRam!");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info("CosmoAutoTune v1.0 подключен к CosmoRam и готов к работе!");

        Bukkit.getScheduler().runTaskLater(this, () -> {
            applyOptimization();
            if (getConfig().getBoolean("optimize-core-configs", true)) {
                optimizeCoreFiles();
            }
        }, 100L);
    }

    public void applyOptimization() {
        int viewDist = getConfig().getInt("view-distance", 7);
        int simDist = getConfig().getInt("simulation-distance", 6);
        int cramming = getConfig().getInt("max-entity-cramming", 24);

        for (World world : Bukkit.getWorlds()) {
            world.setViewDistance(viewDist);
            world.setSimulationDistance(simDist);
            world.setGameRule(GameRule.MAX_ENTITY_CRAMMING, cramming);
        }
    }

    public boolean optimizeCoreFiles() {
        boolean changed = false;
        File root = Bukkit.getWorldContainer();

        File propsFile = new File(root, "server.properties");
        if (propsFile.exists()) {
            try {
                List<String> lines = Files.readAllLines(propsFile.toPath(), StandardCharsets.UTF_8);
                List<String> updated = new ArrayList<>();
                for (String line : lines) {
                    if (line.startsWith("sync-chunk-writes=true")) {
                        updated.add("sync-chunk-writes=false");
                        changed = true;
                    } else if (line.startsWith("view-distance=")) {
                        String target = "view-distance=" + getConfig().getInt("view-distance", 7);
                        updated.add(target);
                        if (!line.equals(target)) changed = true;
                    } else if (line.startsWith("simulation-distance=")) {
                        String target = "simulation-distance=" + getConfig().getInt("simulation-distance", 6);
                        updated.add(target);
                        if (!line.equals(target)) changed = true;
                    } else {
                        updated.add(line);
                    }
                }
                if (changed) {
                    Files.write(propsFile.toPath(), updated, StandardCharsets.UTF_8);
                }
            } catch (IOException e) {
                getLogger().warning("Не удалось обновить server.properties: " + e.getMessage());
            }
        }

        File spigotFile = new File(root, "spigot.yml");
        if (spigotFile.exists()) {
            YamlConfiguration spigot = YamlConfiguration.loadConfiguration(spigotFile);
            double itemMerge = spigot.getDouble("world-settings.default.merge-radius.item", 2.5);
            if (Double.compare(itemMerge, 3.5) == -1) {
                spigot.set("world-settings.default.merge-radius.item", 3.5);
                spigot.set("world-settings.default.merge-radius.exp", 5.0);
                try {
                    spigot.save(spigotFile);
                    changed = true;
                } catch (IOException e) {
                    getLogger().warning("Не удалось сохранить spigot.yml: " + e.getMessage());
                }
            }
        }

        File paperWorldFile = new File(root, "config/paper-world-defaults.yml");
        if (paperWorldFile.exists()) {
            YamlConfiguration paper = YamlConfiguration.loadConfiguration(paperWorldFile);
            int collisions = paper.getInt("collisions.max-entity-collisions", 8);
            if (Integer.compare(collisions, 4) == 1) {
                paper.set("collisions.max-entity-collisions", 4);
                try {
                    paper.save(paperWorldFile);
                    changed = true;
                } catch (IOException e) {
                    getLogger().warning("Не удалось сохранить paper-world-defaults.yml: " + e.getMessage());
                }
            }
        }

        if (changed) {
            getLogger().info("Конфиги ядра (server.properties / spigot.yml / paper-world-defaults.yml) оптимизированы!");
        }
        return changed;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("autotune")) return false;
        if (!sender.hasPermission("cosmoautotune.admin")) {
            sender.sendMessage(color("&cУ вас нет прав на эту команду."));
            return true;
        }

        reloadConfig();
        applyOptimization();
        boolean filesUpdated = false;
        if (getConfig().getBoolean("optimize-core-configs", true)) {
            filesUpdated = optimizeCoreFiles();
        }

        int viewDist = getConfig().getInt("view-distance", 7);
        int simDist = getConfig().getInt("simulation-distance", 6);
        int cramming = getConfig().getInt("max-entity-cramming", 24);
        String prefix = color(getConfig().getString("prefix", "&d&l[CosmoAutoTune] &f"));

        sender.sendMessage(prefix + color("Настройки применены: View &e" + viewDist +
                "&f, Sim &e" + simDist + "&f, Cramming &e" + cramming + "&f!"));
        if (filesUpdated) {
            sender.sendMessage(prefix + color("&aКонфиги ядра обновлены (вступят в силу после рестарта)."));
        }
        return true;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
