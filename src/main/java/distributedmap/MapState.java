package distributedmap;

import java.util.HashMap;
import java.util.Map;

/**
 * The local copy of the map. Every node keeps one and applies the same commands to it.
 * Thread-safe: JGroups delivers messages on its own threads while the user reads on the main thread.
 */
public class MapState {

    private final Map<String, String> map = new HashMap<>();

    /** Applies a command and returns the previous value for the key, or null. */
    public synchronized String apply(MapCommand command) {
        switch (command.getOperation()) {
            case PUT:
                return map.put(command.getKey(), command.getValue());
            case REMOVE:
                return map.remove(command.getKey());
            default:
                throw new IllegalArgumentException("Unknown operation: " + command.getOperation());
        }
    }

    public synchronized boolean containsKey(String key) {
        return map.containsKey(key);
    }

    public synchronized String get(String key) {
        return map.get(key);
    }

    public synchronized int size() {
        return map.size();
    }

    /** A copy of the whole map, sent to a node that joins the cluster. */
    public synchronized HashMap<String, String> snapshot() {
        return new HashMap<>(map);
    }

    /** Replaces the whole map with a snapshot received from another node. */
    public synchronized void restore(Map<String, String> snapshot) {
        map.clear();
        map.putAll(snapshot);
    }
}
