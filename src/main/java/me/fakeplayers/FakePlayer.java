package me.fakeplayers;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.TextDisplay;

final class FakePlayer {
    final String name;
    final UUID uuid;
    String world;
    double x, y, z;
    float yaw, pitch;
    String skinValue, skinSignature;
    String prefix = "";

    Mannequin body;
    TextDisplay hologram;

    FakePlayer(String name) {
        this.name = name;
        this.uuid = UUID.nameUUIDFromBytes(("FakePlayer:" + name.toLowerCase()).getBytes(StandardCharsets.UTF_8));
    }

    void setLocation(Location l) {
        world = l.getWorld().getName();
        x = l.getX();
        y = l.getY();
        z = l.getZ();
        yaw = l.getYaw();
        pitch = l.getPitch();
    }
}
