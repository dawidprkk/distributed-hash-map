package distributedmap;

import org.jgroups.Address;
import org.jgroups.JChannel;
import org.jgroups.MergeView;
import org.jgroups.Message;
import org.jgroups.ReceiverAdapter;
import org.jgroups.View;
import org.jgroups.protocols.BARRIER;
import org.jgroups.protocols.FD_ALL;
import org.jgroups.protocols.FD_SOCK;
import org.jgroups.protocols.FRAG2;
import org.jgroups.protocols.MERGE3;
import org.jgroups.protocols.MFC;
import org.jgroups.protocols.PING;
import org.jgroups.protocols.SEQUENCER;
import org.jgroups.protocols.UDP;
import org.jgroups.protocols.UFC;
import org.jgroups.protocols.UNICAST3;
import org.jgroups.protocols.pbcast.GMS;
import org.jgroups.protocols.pbcast.NAKACK2;
import org.jgroups.protocols.pbcast.STABLE;
import org.jgroups.protocols.pbcast.STATE;
import org.jgroups.util.Util;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A string map replicated on every node of a JGroups cluster.
 *
 * <ul>
 *   <li>Reads are local and fast.</li>
 *   <li>Writes are applied locally, then multicast to the other nodes.</li>
 *   <li>A node that joins gets a full copy of the map from the cluster (state transfer).</li>
 *   <li>After a network partition heals, nodes outside the primary partition fetch the state again.</li>
 * </ul>
 */
public class DistributedMap implements SimpleStringMap, AutoCloseable {

    private static final String DEFAULT_CLUSTER = "distributed-hash-map";
    private static final String MULTICAST_ADDRESS = "230.0.0.43";
    private static final long STATE_TIMEOUT_MS = 30_000;

    private final JChannel channel;
    private final MapState state = new MapState();

    public DistributedMap() throws Exception {
        this(DEFAULT_CLUSTER);
    }

    public DistributedMap(String clusterName) throws Exception {
        channel = new JChannel(
                new UDP().setValue("mcast_group_addr", InetAddress.getByName(MULTICAST_ADDRESS)),
                new PING(),
                new MERGE3(),
                new FD_SOCK(),
                new FD_ALL().setValue("timeout", 12_000).setValue("interval", 3_000),
                new BARRIER(),
                new NAKACK2(),
                new UNICAST3(),
                new STABLE(),
                new GMS(),
                new UFC(),
                new MFC(),
                new FRAG2(),
                new SEQUENCER(),   // total order: every node applies writes in the same order
                new STATE());      // state transfer for joining nodes

        channel.setReceiver(new Receiver());
        channel.connect(clusterName);
        channel.getState(null, STATE_TIMEOUT_MS);
    }

    @Override
    public boolean containsKey(String key) {
        return state.containsKey(key);
    }

    @Override
    public String get(String key) {
        return state.get(key);
    }

    @Override
    public String put(String key, String value) {
        return applyAndBroadcast(MapCommand.put(key, value));
    }

    @Override
    public String remove(String key) {
        return applyAndBroadcast(MapCommand.remove(key));
    }

    /** A copy of all entries on this node. */
    public Map<String, String> entries() {
        return state.snapshot();
    }

    /** Number of nodes in the cluster, this one included. */
    public int clusterSize() {
        return channel.getView().size();
    }

    @Override
    public void close() {
        channel.close();
    }

    private String applyAndBroadcast(MapCommand command) {
        String previous = state.apply(command);
        try {
            channel.send(null, command);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to send " + command + " to the cluster", e);
        }
        return previous;
    }

    private class Receiver extends ReceiverAdapter {

        @Override
        public void receive(Message msg) {
            if (msg.getSrc().equals(channel.getAddress())) {
                return; // already applied locally in applyAndBroadcast
            }
            state.apply((MapCommand) msg.getObject());
        }

        @Override
        public void getState(OutputStream output) throws Exception {
            Util.objectToStream(state.snapshot(), new DataOutputStream(output));
        }

        @Override
        @SuppressWarnings("unchecked")
        public void setState(InputStream input) throws Exception {
            HashMap<String, String> snapshot = (HashMap<String, String>) Util.objectFromStream(new DataInputStream(input));
            state.restore(snapshot);
        }

        @Override
        public void viewAccepted(View view) {
            if (view instanceof MergeView) {
                // Must not block the JGroups thread, so handle the merge on a new thread.
                new Thread(() -> handleMerge((MergeView) view)).start();
            }
        }
    }

    /**
     * After a partition heals, the first subgroup wins. Nodes from other subgroups drop their
     * changes made during the split and take the state of the winning subgroup.
     */
    private void handleMerge(MergeView view) {
        List<View> subgroups = view.getSubgroups();
        View primary = subgroups.get(0);
        Address self = channel.getAddress();
        if (!primary.getMembers().contains(self)) {
            System.out.println("Not in the primary partition " + primary + ", fetching state again");
            try {
                channel.getState(null, STATE_TIMEOUT_MS);
            } catch (Exception e) {
                System.err.println("Failed to fetch state after merge: " + e.getMessage());
            }
        }
    }
}
