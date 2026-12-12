package distributedmap;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Starts real JGroups nodes in one JVM and checks that they share data. */
@Timeout(60)
class DistributedMapClusterTest {

    @BeforeAll
    static void useIpv4() {
        System.setProperty("java.net.preferIPv4Stack", "true");
    }

    @Test
    void writeOnOneNodeIsVisibleOnTheOther() throws Exception {
        String cluster = "test-" + UUID.randomUUID();
        try (DistributedMap first = new DistributedMap(cluster);
             DistributedMap second = new DistributedMap(cluster)) {

            waitUntil(() -> first.clusterSize() == 2 && second.clusterSize() == 2);

            first.put("city", "Warsaw");
            waitUntil(() -> "Warsaw".equals(second.get("city")));

            second.remove("city");
            waitUntil(() -> !first.containsKey("city"));
        }
    }

    @Test
    void newNodeReceivesExistingData() throws Exception {
        String cluster = "test-" + UUID.randomUUID();
        try (DistributedMap first = new DistributedMap(cluster)) {
            first.put("a", "1");
            first.put("b", "2");

            try (DistributedMap joiner = new DistributedMap(cluster)) {
                assertEquals("1", joiner.get("a"));
                assertEquals("2", joiner.get("b"));
            }
        }
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(50);
        }
        assertTrue(condition.getAsBoolean(), "condition not met in time");
    }
}
