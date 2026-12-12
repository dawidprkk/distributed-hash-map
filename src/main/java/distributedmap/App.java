package distributedmap;

import java.util.Scanner;

/** Interactive shell for one node. Start several in different terminals to form a cluster. */
public class App {

    private static final String HELP = String.join("\n",
            "Commands:",
            "  put <key> <value>   add or replace a value",
            "  get <key>           read a value",
            "  contains <key>      check if a key exists",
            "  remove <key>        delete a key",
            "  list                show all entries",
            "  nodes               show the number of nodes in the cluster",
            "  help                show this help",
            "  exit                leave the cluster");

    public static void main(String[] args) throws Exception {
        System.setProperty("java.net.preferIPv4Stack", "true");

        try (DistributedMap map = new DistributedMap(); Scanner scanner = new Scanner(System.in)) {
            System.out.println("Joined cluster with " + map.clusterSize() + " node(s).");
            System.out.println(HELP);

            while (true) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) {
                    return;
                }
                String[] parts = scanner.nextLine().trim().split("\\s+", 3);
                String command = parts[0];

                switch (command) {
                    case "put":
                        if (requireArgs(parts, 3)) System.out.println("previous: " + map.put(parts[1], parts[2]));
                        break;
                    case "get":
                        if (requireArgs(parts, 2)) System.out.println(map.get(parts[1]));
                        break;
                    case "contains":
                        if (requireArgs(parts, 2)) System.out.println(map.containsKey(parts[1]));
                        break;
                    case "remove":
                        if (requireArgs(parts, 2)) System.out.println("removed: " + map.remove(parts[1]));
                        break;
                    case "list":
                        map.entries().forEach((k, v) -> System.out.println(k + " = " + v));
                        break;
                    case "nodes":
                        System.out.println(map.clusterSize());
                        break;
                    case "exit":
                        return;
                    case "":
                        break;
                    default:
                        System.out.println(HELP);
                }
            }
        }
    }

    private static boolean requireArgs(String[] parts, int count) {
        if (parts.length < count) {
            System.out.println("Missing arguments. Type 'help'.");
            return false;
        }
        return true;
    }
}
