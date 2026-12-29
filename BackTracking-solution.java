import java.util.*;

public class Main {

    // Graph Representation: G = (V, E)
    static class Graph {
        int numVertices;
        List<List<Integer>> adj; // Adjacency list representing edges E

        Graph(int n) {
            this.numVertices = n * n;
            this.adj = new ArrayList<>(numVertices);
            for (int i = 0; i < numVertices; i++) {
                adj.add(new ArrayList<>());
            }
            buildRooksEdges(n);
        }

        // Connect vertices sharing a row or column (cannot have the same height)
        private void buildRooksEdges(int n) {
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int u = r * n + c;
                    for (int k = 0; k < n; k++) {
                        if (k != c) adj.get(u).add(r * n + k); // Row edge
                        if (k != r) adj.get(u).add(k * n + c); // Column edge
                    }
                }
            }
        }
    }

    // Directed sequence of vertices for a border visibility clue
    static class CluePath {
        List<Integer> vertices;
        int expectedVisible;

        CluePath(List<Integer> vertices, int expectedVisible) {
            this.vertices = vertices;
            this.expectedVisible = expectedVisible;
        }
    }

    private final int n;
    private final Graph graph;
    private final int[] heights;          // Vertex labels h(v) in {1..N}, 0 = unassigned
    private final List<List<CluePath>> vertexPaths;

    public Main(int n, int[] top, int[] bottom, int[] left, int[] right) {
        this.n = n;
        this.graph = new Graph(n);
        this.heights = new int[n * n];
        this.vertexPaths = new ArrayList<>(n * n);
        for (int i = 0; i < n * n; i++) {
            vertexPaths.add(new ArrayList<>());
        }
        registerCluePaths(top, bottom, left, right);
    }

    private void registerCluePaths(int[] top, int[] bottom, int[] left, int[] right) {
        for (int i = 0; i < n; i++) {
            List<Integer> rowForward = new ArrayList<>();
            List<Integer> colForward = new ArrayList<>();
            for (int j = 0; j < n; j++) {
                rowForward.add(i * n + j);
                colForward.add(j * n + i);
            }

            List<Integer> rowReverse = new ArrayList<>(rowForward);
            Collections.reverse(rowReverse);

            List<Integer> colReverse = new ArrayList<>(colForward);
            Collections.reverse(colReverse);

            addPathToVertices(new CluePath(left[i] > 0 ? rowForward : null, left[i]));
            addPathToVertices(new CluePath(right[i] > 0 ? rowReverse : null, right[i]));
            addPathToVertices(new CluePath(top[i] > 0 ? colForward : null, top[i]));
            addPathToVertices(new CluePath(bottom[i] > 0 ? colReverse : null, bottom[i]));
        }
    }

    private void addPathToVertices(CluePath path) {
        if (path.vertices == null) return;
        for (int v : path.vertices) {
            vertexPaths.get(v).add(path);
        }
    }

    private boolean isSafe(int v, int height) {
        // 1. Edge Constraint: No adjacent vertex can have the same height
        for (int neighbor : graph.adj.get(v)) {
            if (heights[neighbor] == height) {
                return false;
            }
        }

        // 2. Path Visibility Constraint: Check all completed paths containing v
        heights[v] = height;
        for (CluePath path : vertexPaths.get(v)) {
            if (!isPathValid(path)) {
                heights[v] = 0;
                return false;
            }
        }
        heights[v] = 0;
        return true;
    }

    private boolean isPathValid(CluePath path) {
        int visible = 0;
        int maxSoFar = 0;
        for (int v : path.vertices) {
            if (heights[v] == 0) return true; // Defer check until path is full
            if (heights[v] > maxSoFar) {
                visible++;
                maxSoFar = heights[v];
            }
        }
        return visible == path.expectedVisible;
    }

    public boolean backtrack(int v) {
        if (v == graph.numVertices) {
            return true;
        }

        for (int h = 1; h <= n; h++) {
            if (isSafe(v, h)) {
                heights[v] = h;
                if (backtrack(v + 1)) {
                    return true;
                }
                heights[v] = 0;
            }
        }
        return false;
    }

    public void printSolution() {
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                System.out.print(heights[r * n + c] + " ");
            }
            System.out.println();
        }
    }

    public static void main(String[] args) {
        int N = 5;

        // Exact clues from the provided puzzle image
        int[] top    = {4, 1, 2, 3, 2};
        int[] bottom = {2, 5, 2, 1, 2};
        int[] left   = {2, 3, 2, 1, 2};
        int[] right  = {4, 1, 3, 3, 2};

        Main solver = new Main(N, top, bottom, left, right);

        if (solver.backtrack(0)) {
            System.out.println("Solved 5x5 Towers Puzzle:");
            solver.printSolution();
        } else {
            System.out.println("No valid solution exists.");
        }
    }
}
