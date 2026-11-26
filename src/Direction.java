enum Direction {
    UP(1, 0, "↑"), RIGHT(0, 1, "→"), DOWN(-1, 0, "↓"), LEFT(0, -1, "←");

    final int dr;
    final int dc;
    final String arrow;

    Direction(int dr, int dc, String arrow) {
        this.dr = dr;
        this.dc = dc;
        this.arrow = arrow;
    }

    Direction left() {
        return values()[(ordinal() + 3) % 4];
    }

    Direction right() {
        return values()[(ordinal() + 1) % 4];
    }
}
