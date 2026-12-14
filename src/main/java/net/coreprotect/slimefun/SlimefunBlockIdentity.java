package net.coreprotect.slimefun;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.bukkit.inventory.ItemStack;

import net.coreprotect.utility.SlimefunItemId;

/** Identity attached to a directly placed Slimefun item, not a machine snapshot. */
public final class SlimefunBlockIdentity {
    public static final String METADATA_KEY = "coreprotect:slimefun-placement-v1";
    private final String id;

    private SlimefunBlockIdentity(String id) {
        this.id = id;
    }

    public static SlimefunBlockIdentity fromItem(ItemStack item) {
        String id = item != null && item.hasItemMeta() ? SlimefunItemId.fromMeta(item.getItemMeta()) : null;
        return id == null ? null : new SlimefunBlockIdentity(id);
    }

    public Map<String, Object> metadataEntry() {
        return Collections.singletonMap(METADATA_KEY, Collections.singletonMap("id", id));
    }

    public static boolean isMetadataEntry(Object entry) {
        return entry instanceof Map && ((Map<?, ?>) entry).containsKey(METADATA_KEY);
    }

    /** Returns an ID only if the record has exactly one valid, consistent identity. */
    public static String idFromMetadata(List<Object> metadata) {
        if (metadata == null) return null;
        String id = null;
        int found = 0;
        for (Object entry : metadata) {
            if (!(entry instanceof Map)) continue;
            Map<?, ?> envelope = (Map<?, ?>) entry;
            for (String key : new String[] { METADATA_KEY, MachineBreakSnapshot.METADATA_KEY }) {
                if (!envelope.containsKey(key)) continue;
                found++;
                Object payload = envelope.get(key);
                Object value = payload instanceof Map ? ((Map<?, ?>) payload).get("id") : null;
                if (!(value instanceof String) || !SlimefunItemId.safeForDisplay((String) value)) return null;
                id = (String) value;
            }
        }
        return found == 1 ? id : null;
    }
}
