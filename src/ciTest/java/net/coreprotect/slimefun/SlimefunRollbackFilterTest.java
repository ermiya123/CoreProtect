package net.coreprotect.slimefun;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import net.coreprotect.database.DatabaseType;
import net.coreprotect.database.statement.BlockStatement;

class SlimefunRollbackFilterTest {
    @Test
    void includesAndExcludesRecordedIdsCaseInsensitively() {
        SlimefunRollbackFilter filter = SlimefunRollbackFilter.parse(new String[] {
                "rollback", "u:Steve", "i:sf:MACHINE,sf:OTHER", "e:sf:OTHER", "t:1h" });
        assertArrayEquals(new String[] { "rollback", "u:Steve", "t:1h" }, filter.remainingArgs());
        assertTrue(filter.matches("machine"));
        assertFalse(filter.matches("OTHER"));
        assertFalse(filter.matches("UNSELECTED"));
        assertFalse(filter.matches(null));
    }

    @Test
    void exclusionNeverTreatsAnUnknownRecordAsVanilla() {
        SlimefunRollbackFilter filter = SlimefunRollbackFilter.parse(new String[] { "rollback", "e:sf:MACHINE" });
        assertFalse(filter.matches(null));
        assertFalse(filter.matches("machine"));
        assertTrue(filter.matches("OTHER"));
        assertNull(SlimefunRollbackFilter.parse(new String[] { "rollback", "i:stone" }));
    }

    @Test
    void matchesOnlyBlockRowsWithRecordedIds() {
        SlimefunRollbackFilter filter = SlimefunRollbackFilter.parse(new String[] { "rollback", "i:sf:MACHINE" });
        byte[] metadata = BlockStatement.serializeMetadata(List.of(Map.of(SlimefunBlockIdentity.METADATA_KEY, Map.of("id", "MACHINE"))), DatabaseType.SQLITE);
        Object[] row = new Object[] { 1L, 1, 1, 1, 2, 3, 1, 0, 1, 0, 1, -1, metadata, null, 0, 0 };
        assertTrue(filter.matchesBlockRow(row));
        row[8] = 0;
        assertTrue(filter.matchesBlockRow(row));
        row[14] = 1;
        assertFalse(filter.matchesBlockRow(row));
        row[14] = 0;
        row[8] = 3;
        assertFalse(filter.matchesBlockRow(row));
        row[8] = 0;
        row[12] = null;
        assertFalse(filter.matchesBlockRow(row));
    }

    @Test
    void rejectsMalformedOrMixedFiltersRatherThanBroadeningRollback() {
        assertThrows(IllegalArgumentException.class, () -> SlimefunRollbackFilter.parse(new String[] { "rollback", "i:sf:" }));
        assertThrows(IllegalArgumentException.class, () -> SlimefunRollbackFilter.parse(new String[] { "rollback", "i:sf:MACHINE,stone" }));
        assertThrows(IllegalArgumentException.class, () -> SlimefunRollbackFilter.parse(new String[] { "rollback", "i:sf:MACHINE", "e:stone" }));
        assertThrows(IllegalArgumentException.class, () -> SlimefunRollbackFilter.parse(new String[] { "rollback", "sf:MACHINE" }));
    }
}
