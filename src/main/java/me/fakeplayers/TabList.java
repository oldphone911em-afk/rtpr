package me.fakeplayers;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import java.util.EnumSet;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

final class TabList {
    void add(Player viewer, FakePlayer fake, Component display, int ping) {
        UserProfile profile = new UserProfile(fake.uuid, fake.name);
        if (fake.skinValue != null) {
            profile.getTextureProperties().add(
                    new TextureProperty("textures", fake.skinValue, fake.skinSignature));
        }
        var info = new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(
                profile, true, ping, GameMode.SURVIVAL, display, null);
        var packet = new WrapperPlayServerPlayerInfoUpdate(EnumSet.of(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_DISPLAY_NAME), info);
        PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
    }

    void remove(Player viewer, FakePlayer fake) {
        PacketEvents.getAPI().getPlayerManager()
                .sendPacket(viewer, new WrapperPlayServerPlayerInfoRemove(fake.uuid));
    }
}
