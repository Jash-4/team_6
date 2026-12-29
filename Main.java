package towers;
import java.util.*;

/**
 * Graph-Based Towers (Skyscraper) Puzzle Solver using Backtracking.
 *
 * Overall Complexity (for an N x N grid, V = N^2 vertices):
 * - Initialization Time: O(N^3) [Graph construction O(N^3) + Clue mapping O(N^2)]
 * - Worst-Case Search Time: O(N * N^(N^2)) [Tree depth N^2, branching factor N, O(N) safety check]
 * - Overall Space Complexity: O(N^3) [Dominated by the Rook's Graph adjacency list]
 */
public class Main {

    /**
     * Graph Representation: G = (V, E) modeled as a Rook's Graph.
     * Space Complexity: O(N^3) for storing N^2 vertices with 2(N - 1) edges each.
     */
    static class Graph {
        int numVertices;
        List<List<Integer>> adj; // Adjacency list representing edges E

        // Time Complexity: O(N^3) | Space Complexity: O(N^3)
        Graph(int n) {
            this.numVertices = n * n;
            this.adj = new ArrayList<>(numVertices);
            for (int i = 0; i < numVertices; i++) {
                adj.add(new ArrayList<>());
            }
            buildRooksEdges(n);
        }

        /**
         * Connects vertices sharing a row or column (cannot have the same height).
         * Time Complexity: O(N^3) -> Outer loops run N^2 times, inner loop runs N times.
         * Space Complexity: O(N^3) -> Stores 2(N - 1) neighbors for each of the N^2 vertices.
         */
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

    /**
     * Directed sequence of N vertices representing a border visibility clue.
     * Space Complexity: O(N) per path.
     */
    static class CluePath {
        List<Integer> vertices;
        int expectedVisible;

        // Time Complexity: O(1) | Space Complexity: O(N)
        CluePath(List<Integer> vertices, int expectedVisible) {
            this.vertices = vertices;
            this.expectedVisible = expectedVisible;
        }
    }

    private final int n;
    private final Graph graph;
    private final int[] heights;          // Vertex labels h(v) in {1..N}, 0 = unassigned
    private final List<List<CluePath>> vertexPaths;

    /**
     * Initializes the Rook's Graph, height state array, and border clue paths.
     * Time Complexity: O(N^3) [Dominated by new Graph(n)]
     * Space Complexity: O(N^3)
     */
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

    /**
     * Builds up to 4N directed clue paths (top, bottom, left, right) and maps them to vertices.
     * Time Complexity: O(N^2) -> Loops N times, creating and reversing lists of size N.
     * Space Complexity: O(N^2) -> Stores 4N paths of length N each.
     */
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

    /**
     * Associates a CluePath with every vertex along its sequence.
     * Time Complexity: O(N) -> Iterates over N vertices in the path.
     * Space Complexity: O(N) -> Adds one reference to each of the N vertices.
     */
    private void addPathToVertices(CluePath path) {
        if (path.vertices == null) return;
        for (int v : path.vertices) {
            vertexPaths.get(v).add(path);
        }
    }

    /**
     * Checks if assigning 'height' to vertex 'v' satisfies both graph coloring and clue path constraints.
     * Time Complexity: O(N) -> Checks 2(N - 1) graph neighbors [O(N)] + at most 4 clue paths of length N [O(4N)].
     * Space Complexity: O(1)
     */
    private boolean isSafe(int v, int height) {
        // 1. Edge Constraint (Graph Coloring): O(N)
        for (int neighbor : graph.adj.get(v)) {
            if (heights[neighbor] == height) {
                return false;
            }
        }

        // 2. Path Visibility Constraint: O(4N) = O(N)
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

    /**
     * Validates visible tower count along a completed CluePath.
     * Time Complexity: O(N) -> Single linear pass through N vertices in the path.
     * Space Complexity: O(1)
     */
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

    /**
     * Recursive Backtracking Solver over vertices v = 0 to N^2 - 1.
     * Time Complexity: O(N * N^(N^2)) worst-case
     *   - Recursion Depth: V = N^2
     *   - Branching Factor: N (heights 1..N) -> N^(N^2) states
     *   - Work per state: O(N) for isSafe()
     * Space Complexity: O(N^2) for the recursion call stack depth.
     */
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
                heights[v] = 0; // Backtrack
            }
        }
        return false;
    }

    /**
     * Prints the solved N x N grid.
     * Time Complexity: O(N^2)
     * Space Complexity: O(1)
     */
    public void printSolution() {
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                System.out.print(heights[r * n + c] + " ");
            }
            System.out.println();
        }
    }

    // Time Complexity: O(N * N^(N^2)) | Space Complexity: O(N^3)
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
