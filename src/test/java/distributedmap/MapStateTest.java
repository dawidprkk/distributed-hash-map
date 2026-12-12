package distributedmap;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapStateTest {

    @Test
    void putReturnsPreviousValue() {
        MapState state = new MapState();

        assertNull(state.apply(MapCommand.put("a", "1")));
        assertEquals("1", state.apply(MapCommand.put("a", "2")));
        assertEquals("2", state.get("a"));
    }

    @Test
    void removeDeletesKey() {
        MapState state = new MapState();
        state.apply(MapCommand.put("a", "1"));

        assertEquals("1", state.apply(MapCommand.remove("a")));
        assertFalse(state.containsKey("a"));
        assertNull(state.apply(MapCommand.remove("a")));
    }

    @Test
    void snapshotIsACopy() {
        MapState state = new MapState();
        state.apply(MapCommand.put("a", "1"));

        Map<String, String> snapshot = state.snapshot();
        state.apply(MapCommand.put("b", "2"));

        assertEquals(Map.of("a", "1"), snapshot);
    }

    @Test
    void restoreReplacesEverything() {
        MapState state = new MapState();
        state.apply(MapCommand.put("old", "x"));

        state.restore(Map.of("a", "1", "b", "2"));

        assertFalse(state.containsKey("old"));
        assertTrue(state.containsKey("a"));
        assertEquals(2, state.size());
    }

    @Test
    void sameCommandsGiveSameState() {
        MapCommand[] commands = {
                MapCommand.put("a", "1"), MapCommand.put("b", "2"),
                MapCommand.remove("a"), MapCommand.put("b", "3")
        };
        MapState first = new MapState();
        MapState second = new MapState();

        for (MapCommand c : commands) {
            first.apply(c);
            second.apply(c);
        }

        assertEquals(first.snapshot(), second.snapshot());
        assertEquals(Map.of("b", "3"), first.snapshot());
    }
}
