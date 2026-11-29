package sk.uniba.fmph.dcs.power_grid;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Map of the towns and the cost of the connections between them. Computes how much a player pays for the
 * connections when adding new towns to their network.
 */
public final class Connections {

    // One undirected connection between two towns.
    public record Connection(String from, String to, int cost) {
    }

    private record Edge(String to, int cost) {
    }

    private record QueueItem(String town, int distance) {
    }

    private final Map<String, List<Edge>> graph = new HashMap<>();

    public Connections(final List<Connection> distances) {
        for (Connection c : distances) {
            assert c.cost() >= 0;
            graph.computeIfAbsent(c.from(), k -> new ArrayList<>()).add(new Edge(c.to(), c.cost()));
            graph.computeIfAbsent(c.to(), k -> new ArrayList<>()).add(new Edge(c.from(), c.cost()));
        }
    }

    // Cost of connecting all towns in "to" to the network "from" (towns where the player already has a house).
    // Greedy: repeatedly connect the cheapest remaining town and add it to the network. With an empty network the
    // first town is free; every possible first town is tried and the cheapest total wins.
    // Throws IllegalArgumentException if some town cannot be reached.
    public int calculateConnectingCost(final List<String> from, final List<String> to) {
        Set<String> targets = new HashSet<>(to);
        targets.removeAll(from);
        if (targets.isEmpty()) {
            return 0;
        }
        if (!from.isEmpty()) {
            return greedyCost(new HashSet<>(from), targets);
        }
        int best = Integer.MAX_VALUE;
        for (String start : targets) {
            Set<String> rest = new HashSet<>(targets);
            rest.remove(start);
            best = Math.min(best, greedyCost(new HashSet<>(Set.of(start)), rest));
        }
        return best;
    }

    private int greedyCost(final Set<String> network, final Set<String> targets) {
        Set<String> remaining = new HashSet<>(targets);
        int total = 0;
        while (!remaining.isEmpty()) {
            Map<String, Integer> distances = distancesFrom(network);
            String cheapest = null;
            int cheapestCost = Integer.MAX_VALUE;
            for (String town : remaining) {
                Integer d = distances.get(town);
                if (d != null && d < cheapestCost) {
                    cheapest = town;
                    cheapestCost = d;
                }
            }
            if (cheapest == null) {
                throw new IllegalArgumentException("Towns cannot be reached: " + remaining);
            }
            total += cheapestCost;
            network.add(cheapest);
            remaining.remove(cheapest);
        }
        return total;
    }

    // Dijkstra started from all towns of the network at once.
    private Map<String, Integer> distancesFrom(final Set<String> sources) {
        Map<String, Integer> distances = new HashMap<>();
        PriorityQueue<QueueItem> queue = new PriorityQueue<>((a, b) -> Integer.compare(a.distance(), b.distance()));
        for (String s : sources) {
            distances.put(s, 0);
            queue.add(new QueueItem(s, 0));
        }
        while (!queue.isEmpty()) {
            QueueItem item = queue.poll();
            if (item.distance() > distances.get(item.town())) {
                continue;
            }
            for (Edge e : graph.getOrDefault(item.town(), List.of())) {
                int candidate = item.distance() + e.cost();
                Integer known = distances.get(e.to());
                if (known == null || candidate < known) {
                    distances.put(e.to(), candidate);
                    queue.add(new QueueItem(e.to(), candidate));
                }
            }
        }
        return distances;
    }
}
