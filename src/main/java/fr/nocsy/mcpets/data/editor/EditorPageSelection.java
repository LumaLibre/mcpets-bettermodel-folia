package fr.nocsy.mcpets.data.editor;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EditorPageSelection {

    private static final Map<UUID, Integer> pageview = new ConcurrentHashMap<>();

    public static void set(Player p, int page) {
        pageview.put(p.getUniqueId(), page);
    }

    public static int get(Player p) {
        return pageview.computeIfAbsent(p.getUniqueId(), ignored -> 0);
    }
}
