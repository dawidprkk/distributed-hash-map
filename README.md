# Distributed hash map

[![tests](https://github.com/dawidprkk/distributed-hash-map/actions/workflows/tests.yml/badge.svg)](https://github.com/dawidprkk/distributed-hash-map/actions/workflows/tests.yml)

A key-value map that is copied to every node in a cluster. Start the app in several terminals (or on several machines in one network), and a value you `put` on one node shows up on all the others. Built in Java on [JGroups](http://www.jgroups.org/), a library for reliable group communication.

```
node 1> put city Warsaw          node 2> get city
previous: null                   Warsaw
```

## How it works

- **Full replication.** Every node keeps the whole map in memory (`MapState`). Reads never touch the network.
- **Writes are multicast.** A `put` or `remove` is applied locally, then sent as a `MapCommand` to all nodes over UDP multicast.
- **Total order.** The `SEQUENCER` protocol makes every node apply writes in the same order.
- **State transfer.** A node that joins asks the cluster for a full copy of the map (`STATE` protocol), so it starts with the current data.
- **Failure detection.** `FD_SOCK` and `FD_ALL` notice nodes that crash or stop responding and remove them from the cluster.
- **Partition healing.** If the network splits and then heals (`MERGE3`), the first subgroup wins. Nodes from the other subgroups throw away their changes and fetch that subgroup's state again.

Limitations: a write returns before other nodes have applied it (asynchronous replication), and data lives only in memory. It is a learning project, not a production store.

## Run it

Requires Java 11+.

```bash
./gradlew installDist
build/install/distributed-hash-map/bin/distributed-hash-map
```

Run the last command in two or more terminals. Commands: `put <key> <value>`, `get <key>`, `contains <key>`, `remove <key>`, `list`, `nodes`, `help`, `exit`.

## Tests

```bash
./gradlew test
```

- `MapStateTest`, `MapCommandTest`: unit tests for the map logic and messages.
- `DistributedMapClusterTest`: starts real nodes in one JVM and checks that writes replicate and that a new node receives existing data.

## Code

```
src/main/java/distributedmap/
├── App.java              interactive shell for one node
├── DistributedMap.java   JGroups channel, protocol stack, replication and merge handling
├── MapState.java         thread-safe local copy of the map
├── MapCommand.java       a put or remove sent between nodes
└── SimpleStringMap.java  the map interface
```
