record State(int row, int column) {
    State offset(Direction direction) {
        return new State(row + direction.dr, column + direction.dc);
    }
}
