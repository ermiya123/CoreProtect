package net.coreprotect.slimefun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class SlimefunBlockIdentityTest {
    @Test
    void extractsOnlyOneValidPlacementOrBreakIdentity() {
        Object placement = Map.of(SlimefunBlockIdentity.METADATA_KEY, Map.of("id", "MACHINE"));
        Object broken = Map.of(MachineBreakSnapshot.METADATA_KEY, Map.of("id", "MACHINE"));
        assertEquals("MACHINE", SlimefunBlockIdentity.idFromMetadata(List.of(placement)));
        assertEquals("MACHINE", SlimefunBlockIdentity.idFromMetadata(List.of(broken)));
        assertNull(SlimefunBlockIdentity.idFromMetadata(List.of(placement, broken)));
        assertNull(SlimefunBlockIdentity.idFromMetadata(List.of(Map.of(SlimefunBlockIdentity.METADATA_KEY, Map.of("id", "bad id")))));
        assertNull(SlimefunBlockIdentity.idFromMetadata(null));
    }
}
