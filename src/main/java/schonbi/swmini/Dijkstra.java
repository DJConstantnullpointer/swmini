package schonbi.swmini;

import java.util.*;

public class Dijkstra {

    private record Node(int id, int distance) implements Comparable<Node> {
        @Override
        public int compareTo(Node other) {
            return Integer.compare(distance, other.distance);
        }
    }

    private record Edge(int from, int to, int weight) {}

    private static final class Graph {

        private final Map<Integer, List<Edge>> adjacencyList = new HashMap<>();

        void addEdge(int from, int to, int weight) {
            adjacencyList.computeIfAbsent(from, _ -> new ArrayList<>()).add(new Edge(from, to, weight));
        }

        List<Edge> getEdges(int from) {
            return adjacencyList.getOrDefault(from, List.of());
        }
    }

    private static int[] dijkstra(Graph graph, int nodes, int source) {
        var distances = new int[nodes];
        Arrays.fill(distances, Integer.MAX_VALUE);
        distances[source] = 0;
        var queue = new PriorityQueue<Node>();
        queue.add(new Node(source, 0));
        while (!queue.isEmpty()) {
            var current = queue.poll();
            for (var edge : graph.getEdges(current.id())) {
                int newDistance = distances[current.id()] + edge.weight();
                if (newDistance < distances[edge.to()]) {
                    distances[edge.to()] = newDistance;
                    queue.add(new Node(edge.to(), newDistance));
                }
            }
        }
        return distances;
    }

    static void main() {
        var scanner = new Scanner(System.in);
        int nodes = scanner.nextInt();
        int edges = scanner.nextInt();
        var graph = new Graph();
        for (int i = 0; i < edges; i++) {
            int from = scanner.nextInt();
            int to = scanner.nextInt();
            int weight = scanner.nextInt();
            graph.addEdge(from, to, weight);
        }
        int source = scanner.nextInt();
        int[] distances = dijkstra(graph, nodes, source);
        for (int i = 0; i < distances.length; i++) {
            IO.println(i + " " + distances[i]);
        }
    }
}
