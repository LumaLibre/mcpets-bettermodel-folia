package fr.nocsy.mcpets.data.editor;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class Editor {

    @Getter
    private static final Map<UUID, Editor> editors = new ConcurrentHashMap<>();

    @Getter
    private Player player;
    @Setter
    @Getter
    private EditorState state;


    private Editor(Player p) {
        this.player = p;
        this.state = EditorState.GLOBAL_EDITOR;
    }

    public static Editor getEditor(Player p) {
        return editors.computeIfAbsent(p.getUniqueId(), ignored -> new Editor(p));
    }

    public static void refreshEditor(Player p) {
        editors.remove(p.getUniqueId());
    }

    public void openEditor() {
        state.openView(player);
    }
}
