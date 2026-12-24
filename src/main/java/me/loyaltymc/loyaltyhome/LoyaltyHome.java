package me.loyaltymc.loyaltyhome;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class LoyaltyHome extends JavaPlugin implements Listener {

    private YamlConfiguration data;
    private File dataFile;
    private final Map<UUID, BukkitTask> teleporting = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        data = new YamlConfiguration();
        try {
            if (dataFile.exists()) data.load(dataFile);
        } catch (Exception e) {
            getLogger().severe("Could not load data.yml: " + e.getMessage());
            data = null; // do not overwrite saved homes
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
    }

    private void saveData() {
        try {
            data.save(dataFile);
        } catch (IOException e) {
            getLogger().severe("Could not save data.yml: " + e.getMessage());
        }
    }

    // Reads the player's level from the LoyaltyUP plugin
    private int getRank(Player p) {
        File file = new File(getDataFolder().getParentFile(), "LoyaltyUP/data.yml");
        if (!file.exists()) return 1;
        return YamlConfiguration.loadConfiguration(file).getInt(p.getUniqueId() + ".level", 1);
    }

    private int maxHomes(Player p) {
        ConfigurationSection section = getConfig().getConfigurationSection("homes-per-level");
        int rank = getRank(p);
        int bestLevel = 0;
        int homes = 1;
        if (section == null) return homes;
        for (String key : section.getKeys(false)) {
            int level;
            try {
                level = Integer.parseInt(key);
            } catch (NumberFormatException e) {
                continue;
            }
            if (level <= rank && level > bestLevel) {
                bestLevel = level;
                homes = section.getInt(key);
            }
        }
        return homes;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName();
        if (cmd.equals("lhreload")) {
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "LoyaltyHome config reloaded!");
            return true;
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Players only.");
            return true;
        }

        String base = p.getUniqueId() + ".homes";
        ConfigurationSection homes = data.getConfigurationSection(base);

        if (cmd.equals("homes")) {
            int count = homes == null ? 0 : homes.getKeys(false).size();
            String list = count == 0 ? "-" : String.join(", ", homes.getKeys(false));
            send(p, "list", "%count%", "" + count, "%max%", "" + maxHomes(p), "%homes%", list);
            return true;
        }

        String name = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "home";
        if (!name.matches("[a-z0-9_]{1,16}")) {
            send(p, "bad-name");
            return true;
        }
        String path = base + "." + name;

        if (cmd.equals("sethome")) {
            int count = homes == null ? 0 : homes.getKeys(false).size();
            int max = maxHomes(p);
            if (!data.contains(path) && count >= max) {
                send(p, "limit", "%max%", "" + max);
                return true;
            }
            Location l = p.getLocation();
            data.set(path + ".world", l.getWorld().getName());
            data.set(path + ".x", l.getX());
            data.set(path + ".y", l.getY());
            data.set(path + ".z", l.getZ());
            data.set(path + ".yaw", l.getYaw());
            data.set(path + ".pitch", l.getPitch());
            saveData();
            p.playSound(l, Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.5f);
            send(p, "set", "%home%", name);
            return true;
        }

        if (!data.contains(path)) {
            send(p, "no-home", "%home%", name);
            return true;
        }

        if (cmd.equals("delhome")) {
            data.set(path, null);
            saveData();
            send(p, "deleted", "%home%", name);
            return true;
        }

        startTeleport(p, path);
        return true;
    }

    private void startTeleport(Player p, String path) {
        UUID id = p.getUniqueId();
        if (teleporting.containsKey(id)) {
            send(p, "already");
            return;
        }
        long left = data.getLong(id + ".cooldown-until") - System.currentTimeMillis();
        if (left > 0 && !p.hasPermission("loyaltyhome.bypass")) {
            long seconds = (left + 999) / 1000;
            send(p, "cooldown", "%time%", (seconds / 60) + "m " + (seconds % 60) + "s");
            return;
        }
        World world = Bukkit.getWorld(data.getString(path + ".world", ""));
        if (world == null) {
            send(p, "no-world");
            return;
        }
        Location home = new Location(world,
                data.getDouble(path + ".x"), data.getDouble(path + ".y"), data.getDouble(path + ".z"),
                (float) data.getDouble(path + ".yaw"), (float) data.getDouble(path + ".pitch"));

        Location start = p.getLocation();
        int total = Math.max(1, getConfig().getInt("warmup-seconds", 5)) * 20;
        p.playSound(start, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1f);
        p.getWorld().playSound(start, Sound.BLOCK_PORTAL_TRIGGER, 0.4f, 1.4f);

        BukkitTask task = new BukkitRunnable() {
            int tick = 0;

            @Override
            public void run() {
                if (!p.isOnline() || p.isDead()) {
                    teleporting.remove(id);
                    cancel();
                    return;
                }
                if (getConfig().getBoolean("cancel-on-move", true)
                        && (p.getWorld() != start.getWorld() || p.getLocation().distanceSquared(start) > 0.6)) {
                    stopTeleport(p, "moved");
                    return;
                }
                if (tick >= total) {
                    teleporting.remove(id);
                    cancel();
                    finish(p, home);
                    return;
                }
                if (tick % 20 == 0) {
                    int secondsLeft = (total - tick) / 20;
                    float pitch = 0.8f + (float) tick / total;
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, pitch);
                    p.sendTitle(color("&b&l" + secondsLeft), color(getConfig().getString("messages.wait", "")), 0, 25, 5);
                }
                drawEffect(p, tick, total);
                tick += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
        teleporting.put(id, task);
    }

    // Two spirals rising around the player and a ring on the ground
    private void drawEffect(Player p, int tick, int total) {
        Location base = p.getLocation();
        World w = p.getWorld();
        double height = 2.4 * ((tick % 40) / 40.0);
        double angle = tick * 0.3;
        for (int i = 0; i < 2; i++) {
            double a = angle + i * Math.PI;
            w.spawnParticle(Particle.SOUL_FIRE_FLAME, base.clone().add(Math.cos(a), height, Math.sin(a)), 2, 0, 0, 0, 0);
            w.spawnParticle(Particle.END_ROD, base.clone().add(Math.cos(a), 2.4 - height, Math.sin(a)), 1, 0, 0, 0, 0);
        }
        double radius = 0.5 + 1.3 * tick / total;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 - angle;
            w.spawnParticle(Particle.PORTAL, base.clone().add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), 2, 0, 0, 0, 0);
        }
    }

    private void finish(Player p, Location home) {
        burst(p.getLocation());
        p.teleportAsync(home).thenAccept(success -> {
            if (!success) {
                send(p, "failed");
                return;
            }
            long cooldown = getConfig().getLong("cooldown-seconds", 600) * 1000L;
            data.set(p.getUniqueId() + ".cooldown-until", System.currentTimeMillis() + cooldown);
            saveData();
            burst(home);
            p.sendTitle(color("&a&lWELCOME HOME"), "", 5, 30, 10);
        });
    }

    private void burst(Location l) {
        World w = l.getWorld();
        Location center = l.clone().add(0, 1, 0);
        w.spawnParticle(Particle.TOTEM_OF_UNDYING, center, 80, 0.4, 0.8, 0.4, 0.4);
        w.spawnParticle(Particle.REVERSE_PORTAL, center, 100, 0.3, 0.8, 0.3, 0.2);
        w.spawnParticle(Particle.EXPLOSION, center, 1);
        w.playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
        w.playSound(l, Sound.BLOCK_BEACON_DEACTIVATE, 1f, 1.5f);
    }

    private void stopTeleport(Player p, String reason) {
        BukkitTask task = teleporting.remove(p.getUniqueId());
        if (task == null) return;
        task.cancel();
        p.resetTitle();
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.6f);
        send(p, reason);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && e.getFinalDamage() > 0
                && getConfig().getBoolean("cancel-on-damage", true)) {
            stopTeleport(p, "damaged");
        }
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private void send(Player p, String key, String... replace) {
        String text = getConfig().getString("messages." + key, key);
        for (int i = 0; i + 1 < replace.length; i += 2) {
            text = text.replace(replace[i], replace[i + 1]);
        }
        p.sendMessage(color(text));
    }
}
