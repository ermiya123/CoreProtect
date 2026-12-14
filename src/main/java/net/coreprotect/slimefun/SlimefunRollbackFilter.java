package net.coreprotect.slimefun;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.coreprotect.command.parser.MaterialParser;
import net.coreprotect.database.statement.BlockStatement;
import net.coreprotect.model.action.LookupActions;
import net.coreprotect.model.item.InventorySources;
import net.coreprotect.utility.SlimefunItemId;

/** Selection over recorded Slimefun block identities; unknown records never match. */
public final class SlimefunRollbackFilter {
    public static final int CANDIDATE_LIMIT = 2_000;

    private final Set<String> included;
    private final Set<String> excluded;
    private final String[] remainingArgs;

    private SlimefunRollbackFilter(Set<String> included, Set<String> excluded, List<String> remaining) {
        this.included = Collections.unmodifiableSet(included);
        this.excluded = Collections.unmodifiableSet(excluded);
        this.remainingArgs = remaining.toArray(new String[0]);
    }

    /** Only complete include/exclude tokens are accepted; mixed vanilla lists are refused. */
    public static SlimefunRollbackFilter parse(String[] args) {
        Set<String> included = new HashSet<>();
        Set<String> excluded = new HashSet<>();
        List<String> remaining = new ArrayList<>();
        boolean hasOtherTarget = false;
        for (int index = 0; index < args.length; index++) {
            String raw = args[index];
            if (index == 0 || raw == null) {
                remaining.add(raw);
                continue;
            }
            String normalized = raw.trim().toLowerCase(Locale.ROOT);
            String include = MaterialParser.stripIncludePrefix(normalized);
            String exclude = MaterialParser.stripExcludePrefix(normalized);
            String value = include != null ? include : exclude;
            if (value != null && value.startsWith("sf:")) {
                String[] parts = value.split(",", -1);
                for (String part : parts) {
                    if (!part.startsWith("sf:") || !SlimefunItemId.safeForDisplay(part.substring(3))) {
                        throw new IllegalArgumentException("Invalid Slimefun filter: " + raw);
                    }
                    (include != null ? included : excluded).add(part.substring(3).toUpperCase(Locale.ROOT));
                }
            }
            else {
                if (normalized.contains("sf:")) throw new IllegalArgumentException("Use i:sf:<ID> or e:sf:<ID>");
                if (value != null) hasOtherTarget = true;
                remaining.add(raw);
            }
        }
        if (included.isEmpty() && excluded.isEmpty()) return null;
        if (hasOtherTarget) throw new IllegalArgumentException("Do not mix Slimefun and vanilla include/exclude filters");
        return new SlimefunRollbackFilter(included, excluded, remaining);
    }

    public String[] remainingArgs() {
        return remainingArgs.clone();
    }

    public boolean hasExclusions() {
        return !excluded.isEmpty();
    }

    public boolean matchesBlockRow(Object[] row) {
        if (row == null || row.length <= 14 || !(row[14] instanceof Integer)
                || (Integer) row[14] != InventorySources.BLOCK
                || !(row[8] instanceof Integer)
                || ((Integer) row[8] != LookupActions.BLOCK_BREAK && (Integer) row[8] != LookupActions.BLOCK_PLACE)
                || !(row[12] instanceof byte[])) return false;
        List<Object> metadata = BlockStatement.deserializeMetadata((byte[]) row[12]);
        return matches(SlimefunBlockIdentity.idFromMetadata(metadata));
    }

    public boolean matches(String id) {
        if (!SlimefunItemId.safeForDisplay(id)) return false;
        String normalized = id.toUpperCase(Locale.ROOT);
        return (included.isEmpty() || included.contains(normalized)) && !excluded.contains(normalized);
    }
}
