package nl.jdries.modspec;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ModSpecPlugin extends JavaPlugin implements Listener, CommandExecutor {

    private final Map<UUID, Location> returnLocations = new HashMap<>();
    private final java.util.Set<UUID> allowedNormTeleport = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private File stateFile;

    @Override
    public void onEnable() {
        stateFile = new File(getDataFolder(), "state.yml");
        loadState();

        getServer().getPluginManager().registerEvents(this, this);
        registerCommand("spec");
        registerCommand("norm");
        getLogger().info("ModSpec enabled.");
    }

    @Override
    public void onDisable() {
        saveState();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players.");
            return true;
        }

        return switch (command.getName().toLowerCase()) {
            case "spec" -> handleSpec(player);
            case "norm" -> handleNorm(player);
            default -> false;
        };
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("modspec.use")) return;
        if (player.hasPermission("modspec.bypass")) return;

        // Only restrict explicit teleport commands, not portals/pearls/game mechanics.
        TeleportCause cause = event.getCause();
        if (cause != TeleportCause.COMMAND && cause != TeleportCause.PLUGIN && cause != TeleportCause.SPECTATE) return;

        // Allow the /norm return teleport.
        if (allowedNormTeleport.remove(player.getUniqueId())) return;

        // Block command/plugin teleports for mods who are not in spec mode.
        if (!returnLocations.containsKey(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage("You can only teleport while in spectator mode. Use /spec first.");
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (returnLocations.containsKey(event.getPlayer().getUniqueId())) {
            saveState();
        }
    }

    private boolean handleSpec(Player player) {
        if (returnLocations.containsKey(player.getUniqueId())) {
            player.sendMessage("You already have a stored return point. Use /norm first.");
            return true;
        }

        returnLocations.put(player.getUniqueId(), player.getLocation().clone());
        saveState();
        player.setGameMode(GameMode.SPECTATOR);
        player.sendMessage("Spectator mode enabled. Your return point has been saved.");
        return true;
    }

    private boolean handleNorm(Player player) {
        Location returnLocation = returnLocations.remove(player.getUniqueId());
        if (returnLocation == null) {
            player.sendMessage("No stored return point was found.");
            return true;
        }

        if (returnLocation.getWorld() == null) {
            player.sendMessage("Your stored return world is unavailable.");
            returnLocations.put(player.getUniqueId(), returnLocation);
            saveState();
            return true;
        }

        allowedNormTeleport.add(player.getUniqueId());
        player.teleport(returnLocation);
        player.setGameMode(GameMode.SURVIVAL);
        saveState();
        player.sendMessage(
            "Returned to "
                + returnLocation.getBlockX() + ", "
                + returnLocation.getBlockY() + ", "
                + returnLocation.getBlockZ()
                + " and switched back to survival mode."
        );
        return true;
    }

    private void registerCommand(String name) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(this);
        }
    }

    private void loadState() {
        returnLocations.clear();
        if (!stateFile.exists()) {
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(stateFile);
        ConfigurationSection players = yaml.getConfigurationSection("players");
        if (players == null) {
            return;
        }

        for (String key : players.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                Location location = players.getLocation(key);
                if (location != null) {
                    returnLocations.put(uuid, location);
                }
            } catch (IllegalArgumentException ignored) {
                getLogger().warning("Skipping invalid UUID in state file: " + key);
            }
        }
    }

    private void saveState() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().warning("Failed to create plugin data folder.");
            return;
        }

        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Location> entry : returnLocations.entrySet()) {
            yaml.set("players." + entry.getKey(), entry.getValue());
        }

        try {
            yaml.save(stateFile);
        } catch (IOException e) {
            getLogger().warning("Failed to save state.yml: " + e.getMessage());
        }
    }
}
