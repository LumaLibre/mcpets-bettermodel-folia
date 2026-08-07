package fr.nocsy.mcpets.data.editor;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EditorEditing {

    private static final Map<UUID, EditorEditing> editing = new ConcurrentHashMap<>();

    @Getter
    @Setter
    private String petId;
    @Getter
    @Setter
    private String mappedId;

    @Getter
    private HashMap<Integer, String> editorMapping = new HashMap<>();

    public static EditorEditing get(Player p) {
        return editing.computeIfAbsent(p.getUniqueId(), ignored -> new EditorEditing());
    }
}
