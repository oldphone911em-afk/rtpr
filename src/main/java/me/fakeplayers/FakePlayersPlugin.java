package me.fakeplayers;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class FakePlayersPlugin extends JavaPlugin implements Listener {
    private final Map<String, FakePlayer> fakes = new LinkedHashMap<>();
    private final TabList tab = new TabList();
    private Ranks ranks;
    private NamespacedKey key;
    private File dataFile;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        key = new NamespacedKey(this, "fake");
        dataFile = new File(getDataFolder(), "players.yml");
        if (getServer().getPluginManager().isPluginEnabled("LuckPerms")) ranks = new Ranks();
        getServer().getPluginManager().registerEvents(this, this);
        load();
        // Every 5 seconds: respawn missing bodies and pick up rank changes
        getServer().getScheduler().runTaskTimer(this, () -> fakes.values().forEach(this::refresh), 20L, 100L);
    }

    @Override
    public void onDisable() {
        for (FakePlayer fake : fakes.values()) {
            despawn(fake);
            Bukkit.getOnlinePlayers().forEach(p -> tab.remove(p, fake));
        }
        Bukkit.getWorlds().forEach(w -> w.getPluginChunkTickets().getOrDefault(this, List.of())
                .forEach(c -> c.removePluginChunkTicket(this)));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        getServer().getScheduler().runTaskLater(this, () -> {
            if (player.isOnline()) fakes.values().forEach(f -> showInTab(player, f));
        }, 20L);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(key)) event.setCancelled(true);
    }

    // ---------- display ----------

    private Component text(String template, FakePlayer fake) {
        String s = template.replace("{prefix}", fake.prefix).replace("{name}", fake.name).replace('§', '&');
        return LegacyComponentSerializer.legacyAmpersand().deserialize(s);
    }

    private Component hologramText(FakePlayer fake) {
        return text(String.join("\n", getConfig().getStringList("hologram")), fake);
    }

    private void showInTab(Player viewer, FakePlayer fake) {
        tab.add(viewer, fake, text(getConfig().getString("tab-format", "{prefix}{name}"), fake),
                getConfig().getInt("ping", 40));
    }

    private void refresh(FakePlayer fake) {
        if (fake.body == null || !fake.body.isValid() || fake.hologram == null || !fake.hologram.isValid()) {
            spawn(fake);
        }
        if (ranks == null) return;
        ranks.prefix(fake.uuid).thenAccept(prefix -> getServer().getScheduler().runTask(this, () -> {
            if (fakes.get(fake.name.toLowerCase()) != fake || prefix.equals(fake.prefix)) return;
            fake.prefix = prefix;
            if (fake.hologram != null) fake.hologram.text(hologramText(fake));
            Bukkit.getOnlinePlayers().forEach(p -> showInTab(p, fake));
        }));
    }

    private void spawn(FakePlayer fake) {
        despawn(fake);
        World world = Bukkit.getWorld(fake.world);
        if (world == null) return;
        Location location = new Location(world, fake.x, fake.y, fake.z, fake.yaw, fake.pitch);
        location.getChunk().addPluginChunkTicket(this); // stays loaded, like a standing player

        fake.body = world.spawn(location, Mannequin.class, body -> {
            body.setPersistent(false);
            body.setImmovable(true);
            body.setGravity(false);
            body.setInvulnerable(true);
            body.setSilent(true);
            body.setDescription(null);
            if (fake.skinValue != null) {
                PlayerProfile profile = Bukkit.createProfile(fake.uuid, fake.name);
                profile.setProperty(new ProfileProperty("textures", fake.skinValue, fake.skinSignature));
                body.setProfile(ResolvableProfile.resolvableProfile(profile));
            }
            body.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
        fake.hologram = world.spawn(location.clone().add(0, 2.1, 0), TextDisplay.class, holo -> {
            holo.setPersistent(false);
            holo.setBillboard(Display.Billboard.CENTER);
            holo.text(hologramText(fake));
            holo.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
    }

    private void despawn(FakePlayer fake) {
        for (Entity e : new Entity[] {fake.body, fake.hologram}) {
            if (e != null) e.remove();
        }
        fake.body = null;
        fake.hologram = null;
    }

    private void releaseChunk(Chunk chunk) {
        boolean used = fakes.values().stream()
                .anyMatch(f -> f.body != null && f.body.getLocation().getChunk().equals(chunk));
        if (!used) chunk.removePluginChunkTicket(this);
    }

    private void move(FakePlayer fake, Location to) {
        Chunk old = fake.body == null ? null : fake.body.getLocation().getChunk();
        despawn(fake);
        fake.setLocation(to);
        spawn(fake);
        if (old != null) releaseChunk(old);
        save();
    }

    // ---------- commands ----------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        String sub = args[0].toLowerCase();
        if (sub.equals("list")) {
            sender.sendMessage("Fake players (" + fakes.size() + "): "
                    + String.join(", ", fakes.values().stream().map(f -> f.name).toList()));
            return true;
        }
        if (args.length < 2) return false;
        if (sub.equals("add")) {
            add(sender, args[1]);
            return true;
        }
        FakePlayer fake = fakes.get(args[1].toLowerCase());
        if (fake == null) {
            sender.sendMessage("No fake player called " + args[1]);
            return true;
        }
        switch (sub) {
            case "remove" -> {
                Chunk chunk = fake.body == null ? null : fake.body.getLocation().getChunk();
                despawn(fake);
                fakes.remove(fake.name.toLowerCase());
                if (chunk != null) releaseChunk(chunk);
                Bukkit.getOnlinePlayers().forEach(p -> tab.remove(p, fake));
                save();
                sender.sendMessage("Removed " + fake.name);
            }
            case "movehere" -> {
                if (sender instanceof Player p) {
                    move(fake, p.getLocation());
                    sender.sendMessage("Moved " + fake.name);
                } else sender.sendMessage("Run this in game.");
            }
            case "tp" -> {
                if (sender instanceof Player p && fake.body != null) p.teleport(fake.body.getLocation());
            }
            case "skin" -> {
                if (args.length < 3) return false;
                setSkin(sender, fake, args[2]);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void add(CommandSender sender, String name) {
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            sender.sendMessage("Name must be 3-16 letters, numbers or _");
            return;
        }
        if (fakes.containsKey(name.toLowerCase()) || Bukkit.getOfflinePlayerIfCached(name) != null) {
            sender.sendMessage("That name is already used by a fake or real player.");
            return;
        }
        FakePlayer fake = new FakePlayer(name);
        Location spawnPoint = Bukkit.getWorlds().getFirst().getSpawnLocation().add(0.5, 0, 0.5);
        spawnPoint.add((fakes.size() % 5) * 1.5, 0, (fakes.size() / 5) * 1.5); // do not stack them
        fake.setLocation(spawnPoint);
        fakes.put(name.toLowerCase(), fake);
        if (ranks != null) ranks.register(fake.uuid, fake.name);
        spawn(fake);
        Bukkit.getOnlinePlayers().forEach(p -> showInTab(p, fake));
        save();
        sender.sendMessage("Added " + name + " at spawn.");
    }

    private void setSkin(CommandSender sender, FakePlayer fake, String skinOwner) {
        Bukkit.createProfile(skinOwner).update().thenAccept(profile ->
                getServer().getScheduler().runTask(this, () -> {
                    ProfileProperty skin = profile.getProperties().stream()
                            .filter(p -> p.getName().equals("textures")).findFirst().orElse(null);
                    if (skin == null || fakes.get(fake.name.toLowerCase()) != fake) {
                        sender.sendMessage("Could not get that skin.");
                        return;
                    }
                    fake.skinValue = skin.getValue();
                    fake.skinSignature = skin.getSignature();
                    spawn(fake);
                    Bukkit.getOnlinePlayers().forEach(p -> {
                        tab.remove(p, fake);
                        showInTab(p, fake);
                    });
                    save();
                    sender.sendMessage("Skin changed.");
                }));
    }

    // ---------- storage ----------

    private void load() {
        ConfigurationSection root = YamlConfiguration.loadConfiguration(dataFile);
        for (String name : new ArrayList<>(root.getKeys(false))) {
            ConfigurationSection s = root.getConfigurationSection(name);
            if (s == null) continue;
            FakePlayer f = new FakePlayer(name);
            f.world = s.getString("world", "world");
            f.x = s.getDouble("x");
            f.y = s.getDouble("y");
            f.z = s.getDouble("z");
            f.yaw = (float) s.getDouble("yaw");
            f.pitch = (float) s.getDouble("pitch");
            f.skinValue = s.getString("skin.value");
            f.skinSignature = s.getString("skin.signature");
            if (ranks != null) ranks.register(f.uuid, f.name);
            fakes.put(name.toLowerCase(), f);
        }
    }

    private void save() {
        YamlConfiguration out = new YamlConfiguration();
        for (FakePlayer f : fakes.values()) {
            ConfigurationSection s = out.createSection(f.name);
            s.set("world", f.world);
            s.set("x", f.x);
            s.set("y", f.y);
            s.set("z", f.z);
            s.set("yaw", f.yaw);
            s.set("pitch", f.pitch);
            s.set("skin.value", f.skinValue);
            s.set("skin.signature", f.skinSignature);
        }
        try {
            out.save(dataFile);
        } catch (IOException e) {
            getLogger().warning("Could not save players.yml: " + e.getMessage());
        }
    }
}
