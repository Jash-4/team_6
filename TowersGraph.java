import java.util.*;

/**
 * Task 1: Graph Modeling for Simon Tatham's "Towers" Puzzle.
 * Models the N x N grid as a Rook's Graph (Adjacency List) augmented with
 * Directed Visibility Paths (CluePath) for outer border clues.
 */
public class TowersGraph {
    public int numVertices;
    public List<List<Integer>> adj;               // Rook's Graph Adjacency List
    public List<List<CluePath>> vertexPaths;      // Visibility Hyperedges mapped per vertex

    // Directed sequence of vertices for a border visibility clue
    public static class CluePath {
        public List<Integer> vertices;
        public int expectedVisible;

        public CluePath(List<Integer> vertices, int expectedVisible) {
            this.vertices = vertices;
            this.expectedVisible = expectedVisible;
        }
    }

    public TowersGraph(int n, int[] top, int[] bottom, int[] left, int[] right) {
        this.numVertices = n * n;
        this.adj = new ArrayList<>(numVertices);
        this.vertexPaths = new ArrayList<>(numVertices);

        for (int i = 0; i < numVertices; i++) {
            adj.add(new ArrayList<>());
            vertexPaths.add(new ArrayList<>());
        }

        buildRooksEdges(n);
        registerCluePaths(n, top, bottom, left, right);
    }

    // 1. Builds Rook's Graph: connects cells sharing a row or column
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

    // 2. Builds Directed Visibility Paths for outer border clues
    private void registerCluePaths(int n, int[] top, int[] bottom, int[] left, int[] right) {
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
}
