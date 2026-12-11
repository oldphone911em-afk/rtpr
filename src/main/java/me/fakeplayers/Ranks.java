package me.fakeplayers;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;

/** The only class that touches LuckPerms, so the plugin still loads without it. */
final class Ranks {
    private final LuckPerms api = LuckPermsProvider.get();

    /** Tells LuckPerms this name exists, so /lp user <name> ... works on a fake player. */
    void register(UUID uuid, String name) {
        api.getUserManager().savePlayerData(uuid, name);
    }

    CompletableFuture<String> prefix(UUID uuid) {
        return api.getUserManager().loadUser(uuid).thenApply(user -> {
            String prefix = user.getCachedData().getMetaData().getPrefix();
            return prefix == null ? "" : prefix;
        });
    }
}
