package distributedmap;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MapCommandTest {

    @Test
    void survivesSerialization() throws Exception {
        MapCommand command = MapCommand.put("key", "value");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(command);
        }
        Object copy;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = in.readObject();
        }

        assertEquals(command, copy);
    }

    @Test
    void rejectsNullKeyOrValue() {
        assertThrows(NullPointerException.class, () -> MapCommand.put(null, "v"));
        assertThrows(NullPointerException.class, () -> MapCommand.put("k", null));
        assertThrows(NullPointerException.class, () -> MapCommand.remove(null));
    }
}
