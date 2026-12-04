package net.astralya.solareum.recipe.press;

import java.util.Arrays;

final class PressIngredientAllocation {
  private PressIngredientAllocation() {}

  static int[] allocate(int[] available, int[] required, boolean[][] accepts) {
    return allocate(available, required, accepts, available, false);
  }

  static boolean canComplete(int[] present, int[] required, boolean[][] accepts, int[] capacity) {
    return allocate(present, required, accepts, capacity, true) != null;
  }

  private static int[] allocate(
      int[] available, int[] required, boolean[][] accepts, int[] maximum, boolean complete) {
    int firstRequirement = 1 + available.length;
    int sink = firstRequirement + required.length;
    int[][] capacity = new int[sink + 1][sink + 1];
    for (int stack = 0; stack < available.length; stack++) {
      capacity[0][stack + 1] = available[stack];
      for (int ingredient = 0; ingredient < required.length; ingredient++) {
        if (accepts[stack][ingredient]) {
          capacity[stack + 1][firstRequirement + ingredient] = required[ingredient];
        }
      }
    }
    for (int ingredient = 0; ingredient < required.length; ingredient++) {
      capacity[firstRequirement + ingredient][sink] = required[ingredient];
    }

    // Reverse edges can move a flexible stack to another requirement to make room.
    int[] parent = new int[sink + 1];
    int[] queue = new int[sink + 1];
    augment(capacity, parent, queue, sink);
    if (complete) {
      for (int stack = 0; stack < available.length; stack++) {
        if (capacity[0][stack + 1] != 0) return null;
        capacity[0][stack + 1] = maximum[stack] - available[stack];
      }
      // The second pass can add items but must keep every item already in the tray.
      augment(capacity, parent, queue, sink);
      for (int ingredient = 0; ingredient < required.length; ingredient++) {
        if (capacity[firstRequirement + ingredient][sink] != 0) return null;
      }
    }

    return assigned(capacity, available.length);
  }

  private static int[] assigned(int[][] capacity, int stacks) {
    int[] assigned = new int[stacks];
    for (int stack = 0; stack < stacks; stack++) {
      assigned[stack] = capacity[stack + 1][0];
    }
    return assigned;
  }

  private static void augment(int[][] capacity, int[] parent, int[] queue, int sink) {
    while (findPath(capacity, parent, queue, sink)) {
      int amount = Integer.MAX_VALUE;
      for (int node = sink; node != 0; node = parent[node]) {
        amount = Math.min(amount, capacity[parent[node]][node]);
      }
      for (int node = sink; node != 0; node = parent[node]) {
        capacity[parent[node]][node] -= amount;
        capacity[node][parent[node]] += amount;
      }
    }
  }

  private static boolean findPath(int[][] capacity, int[] parent, int[] queue, int sink) {
    Arrays.fill(parent, -1);
    parent[0] = 0;
    queue[0] = 0;
    int end = 1;
    for (int head = 0; head < end; head++) {
      int from = queue[head];
      for (int to = 1; to <= sink; to++) {
        if (parent[to] != -1 || capacity[from][to] == 0) continue;
        parent[to] = from;
        if (to == sink) return true;
        queue[end++] = to;
      }
    }
    return false;
  }
}
