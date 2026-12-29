import java.util.*;

/**
 * Solves a 5x5 Towers (Skyscrapers) puzzle using a Constraint Satisfaction Graph.
 * 
 * How the puzzle works:
 * - Fill a 5x5 grid with towers of heights 1 to 5.
 * - Every row and column must have unique heights (no duplicates, like Sudoku).
 * - Numbers around the outside edge tell you how many towers are visible 
 *   when looking down that row or column (taller towers block shorter ones behind them).
 */
public class TowersGraphSolver {
    static final int N = 5;

    // A lookup dictionary storing all valid 5-tower arrangements.
    // Example: validLines[2][3] holds every valid ordering of {1,2,3,4,5} where
    // 2 towers are visible from the left/top and 3 are visible from the right/bottom.
    static List<int[]>[][] validLines = new ArrayList[N + 1][N + 1];

    public static void main(String[] args) {
        // Step 1: Build our cheat-sheet of all 120 possible row/column combinations.
        precomputeLinePermutations();

        // Step 2: Define the outside edge clues for a 5x5 puzzle (0 means "blank / no clue").
        int[] top    = {0, 3, 2, 1, 2};
        int[] bottom = {2, 2, 1, 4, 3};
        int[] left   = {0, 2, 3, 2, 1};
        int[] right  = {3, 4, 2, 2, 2};

        // Step 3: Set up the 25 graph nodes (one per grid cell).
        // Instead of storing a list of possible heights like [1, 2, 3, 4, 5], we use a 5-bit binary number.
        // Binary 11111 (which equals 31) means all 5 tower heights are still possible for that cell.
        int[][] domains = new int[N][N];
        for (int[] row : domains) {
            Arrays.fill(row, (1 << N) - 1);
        }

        // Step 4: Solve the puzzle and print the resulting 5x5 grid.
        int[][] solution = solve(domains, top, bottom, left, right);
        if (solution != null) {
            System.out.println("Solved 5x5 Tower Grid:");
            for (int[] row : solution) {
                System.out.println(Arrays.toString(row));
            }
        } else {
            System.out.println("No solution exists for these clues.");
        }
    }

    /**
     * Main recursive solver combining smart deduction (propagation) with trial-and-error (backtracking).
     */
    static int[][] solve(int[][] domains, int[] top, int[] bottom, int[] left, int[] right) {
        // First, eliminate impossible tower heights using pure logic.
        // If any cell runs out of valid options, this path is a dead end.
        if (!propagate(domains, top, bottom, left, right)) {
            return null;
        }

        // Next, look for an unsolved cell that has the FEWEST remaining options.
        // Guessing on the most restricted cell first keeps the search tree tiny.
        int bestR = -1, bestC = -1, minOptions = N + 1;
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                // bitCount tells us how many '1's are in the binary number (i.e., how many options remain).
                int optionCount = Integer.bitCount(domains[r][c]);
                if (optionCount > 1 && optionCount < minOptions) {
                    minOptions = optionCount;
                    bestR = r;
                    bestC = c;
                }
            }
        }

        // If every single cell has been narrowed down to just 1 option, the puzzle is solved!
        if (bestR == -1) {
            int[][] grid = new int[N][N];
            for (int r = 0; r < N; r++) {
                for (int c = 0; c < N; c++) {
                    // Convert the single remaining binary bit back into a normal height (1 to 5).
                    // Example: binary 00100 has 2 trailing zeros -> 2 + 1 = height 3.
                    grid[r][c] = Integer.numberOfTrailingZeros(domains[r][c]) + 1;
                }
            }
            return grid;
        }

        // If logical deduction stalled, make an educated guess on our chosen cell.
        int possibleHeightsMask = domains[bestR][bestC];
        for (int heightIdx = 0; heightIdx < N; heightIdx++) {
            // Check if this specific tower height is allowed in the cell's binary mask.
            if ((possibleHeightsMask & (1 << heightIdx)) != 0) {
                // Create a backup copy of the board so we can undo our guess if it fails.
                int[][] nextDomains = copyDomains(domains);
                
                // Lock in our guess for this cell.
                nextDomains[bestR][bestC] = (1 << heightIdx);

                // Recursively try to solve the rest of the board with this guess.
                int[][] result = solve(nextDomains, top, bottom, left, right);
                if (result != null) {
                    return result; // Guess worked! Pass the finished board back up.
                }
            }
        }

        // None of the guesses worked, meaning an earlier guess was wrong. Backtrack!
        return null;
    }

    /**
     * Constraint Propagation (Graph Hyperedge Filtering):
     * Repeatedly checks every row and column against the outer clues, crossing off
     * impossible tower heights from cells until no more deductions can be made.
     */
    static boolean propagate(int[][] domains, int[] top, int[] bottom, int[] left, int[] right) {
        boolean changed;
        do {
            changed = false;

            // --- PART A: Check all 5 Rows against Left and Right clues ---
            for (int r = 0; r < N; r++) {
                int[] validHeightsForRow = new int[N];

                // Look at every precomputed arrangement that satisfies this row's left & right clues.
                for (int[] perm : validLines[left[r]][right[r]]) {
                    // Keep only arrangements that don't contradict what we already know about this row.
                    if (matchesCurrentBoard(domains[r], perm)) {
                        // Record which tower heights appear in each column across all surviving arrangements.
                        for (int c = 0; c < N; c++) {
                            validHeightsForRow[c] |= (1 << (perm[c] - 1));
                        }
                    }
                }

                // Update the row's cells with the surviving possibilities.
                for (int c = 0; c < N; c++) {
                    if (validHeightsForRow[c] == 0) return false; // Contradiction: 0 valid towers left!
                    if (domains[r][c] != validHeightsForRow[c]) {
                        domains[r][c] = validHeightsForRow[c];
                        changed = true; // We learned something new, so we'll need another pass.
                    }
                }
            }

            // --- PART B: Check all 5 Columns against Top and Bottom clues ---
            for (int c = 0; c < N; c++) {
                // Extract the current column's cell masks into a temporary array.
                int[] colMask = new int[N];
                for (int r = 0; r < N; r++) colMask[r] = domains[r][c];

                int[] validHeightsForCol = new int[N];

                // Check every precomputed arrangement that satisfies this column's top & bottom clues.
                for (int[] perm : validLines[top[c]][bottom[c]]) {
                    if (matchesCurrentBoard(colMask, perm)) {
                        for (int r = 0; r < N; r++) {
                            validHeightsForCol[r] |= (1 << (perm[r] - 1));
                        }
                    }
                }

                // Update the column's cells with the surviving possibilities.
                for (int r = 0; r < N; r++) {
                    if (validHeightsForCol[r] == 0) return false; // Contradiction: 0 valid towers left!
                    if (domains[r][c] != validHeightsForCol[r]) {
                        domains[r][c] = validHeightsForCol[r];
                        changed = true;
                    }
                }
            }
        } while (changed); // Keep looping as long as rows and columns keep narrowing each other down.

        return true;
    }

    /**
     * Checks if a candidate 5-tower arrangement fits inside the currently allowed options for a line.
     */
    static boolean matchesCurrentBoard(int[] cellMasks, int[] candidateLine) {
        for (int i = 0; i < N; i++) {
            int heightBit = 1 << (candidateLine[i] - 1);
            // If the cell's binary mask has a '0' at this tower's position, it's already ruled out.
            if ((cellMasks[i] & heightBit) == 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Creates a deep copy of the 5x5 board state before making a guess.
     */
    static int[][] copyDomains(int[][] src) {
        int[][] copy = new int[N][N];
        for (int i = 0; i < N; i++) {
            copy[i] = src[i].clone();
        }
        return copy;
    }

    /**
     * Initializes the lookup table and generates all 120 (5!) ways to arrange 5 unique towers.
     */
    static void precomputeLinePermutations() {
        for (int i = 0; i <= N; i++) {
            for (int j = 0; j <= N; j++) {
                validLines[i][j] = new ArrayList<>();
            }
        }
        generatePermutations(new int[N], 0, 0);
    }

    /**
     * Recursively builds every ordering of {1, 2, 3, 4, 5} and files it under its visibility counts.
     */
    static void generatePermutations(int[] currentLine, int position, int usedHeightsMask) {
        if (position == N) {
            int leftVisible = countVisibleTowers(currentLine, true);
            int rightVisible = countVisibleTowers(currentLine, false);
            int[] finishedLine = currentLine.clone();

            // File this arrangement under its exact clues, AND under '0' (which acts as a wildcard for missing clues).
            validLines[leftVisible][rightVisible].add(finishedLine);
            validLines[leftVisible][0].add(finishedLine);
            validLines[0][rightVisible].add(finishedLine);
            validLines[0][0].add(finishedLine);
            return;
        }

        for (int height = 1; height <= N; height++) {
            // Only pick heights we haven't placed in this line yet.
            if ((usedHeightsMask & (1 << height)) == 0) {
                currentLine[position] = height;
                generatePermutations(currentLine, position + 1, usedHeightsMask | (1 << height));
            }
        }
    }

    /**
     * Simulates standing at one end of a row/column and counting how many towers stick up above the ones in front.
     */
    static int countVisibleTowers(int[] line, boolean leftToRight) {
        int tallestSoFar = 0;
        int visibleCount = 0;
        for (int i = 0; i < N; i++) {
            int height = leftToRight ? line[i] : line[N - 1 - i];
            if (height > tallestSoFar) {
                tallestSoFar = height;
                visibleCount++;
            }
        }
        return visibleCount;
    }
}
