package distributedmap;

import java.io.Serializable;
import java.util.Objects;

/** A change to the map, sent to every node in the cluster. */
public final class MapCommand implements Serializable {

    public enum Operation { PUT, REMOVE }

    private static final long serialVersionUID = 1L;

    private final Operation operation;
    private final String key;
    private final String value;

    private MapCommand(Operation operation, String key, String value) {
        this.operation = Objects.requireNonNull(operation);
        this.key = Objects.requireNonNull(key);
        this.value = value;
    }

    public static MapCommand put(String key, String value) {
        return new MapCommand(Operation.PUT, key, Objects.requireNonNull(value));
    }

    public static MapCommand remove(String key) {
        return new MapCommand(Operation.REMOVE, key, null);
    }

    public Operation getOperation() {
        return operation;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MapCommand)) return false;
        MapCommand other = (MapCommand) o;
        return operation == other.operation && key.equals(other.key) && Objects.equals(value, other.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(operation, key, value);
    }

    @Override
    public String toString() {
        return operation + "(" + key + (value == null ? "" : ", " + value) + ")";
    }
}
