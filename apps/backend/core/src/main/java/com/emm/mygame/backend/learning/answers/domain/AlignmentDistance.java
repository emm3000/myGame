package com.emm.mygame.backend.learning.answers.domain;

final class AlignmentDistance {

  private final int[] left;
  private final int[] right;
  private final int[][] distances;

  private AlignmentDistance(String left, String right) {
    this.left = left.codePoints().toArray();
    this.right = right.codePoints().toArray();
    this.distances = new int[this.left.length + 1][this.right.length + 1];
  }

  static int between(String left, String right) {
    return new AlignmentDistance(left, right).measured();
  }

  private int measured() {
    for (int row = 0; row <= left.length; row++) {
      for (int column = 0; column <= right.length; column++) {
        distances[row][column] = distanceAt(row, column);
      }
    }
    return distances[left.length][right.length];
  }

  private int distanceAt(int row, int column) {
    if (row == 0 || column == 0) {
      return row + column;
    }
    int substitution = left[row - 1] == right[column - 1] ? 0 : 1;
    int withoutSwap =
        Math.min(
            distances[row - 1][column - 1] + substitution,
            Math.min(distances[row - 1][column], distances[row][column - 1]) + 1);
    return isAdjacentSwap(row, column)
        ? Math.min(withoutSwap, distances[row - 2][column - 2] + 1)
        : withoutSwap;
  }

  private boolean isAdjacentSwap(int row, int column) {
    return row > 1
        && column > 1
        && left[row - 1] == right[column - 2]
        && left[row - 2] == right[column - 1];
  }
}
