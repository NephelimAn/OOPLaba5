import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

final class Environment {
    static final int MIN_SIZE = 3;
    static final int MAX_SIZE = 10;
    static final State START = new State(1, 1);
    static final State WALL = new State(2, 2);
    static final double FORWARD = 0.8;
    static final double SIDE = 0.1;

    private final int rows;
    private final int columns;
    private final State goal;
    private final State loss;
    private final List<State> states;

    Environment() {
        this(3, 4);
    }

    Environment(int rows, int columns) {
        if (rows < MIN_SIZE || rows > MAX_SIZE || columns < MIN_SIZE || columns > MAX_SIZE) {
            throw new IllegalArgumentException("Число строк и столбцов должно быть от 3 до 10");
        }
        this.rows = rows;
        this.columns = columns;
        goal = new State(rows, columns);
        loss = new State(rows - 1, columns);

        List<State> cells = new ArrayList<>();
        for (int row = 1; row <= rows; row++) {
            for (int column = 1; column <= columns; column++) {
                State cell = new State(row, column);
                if (!cell.equals(WALL)) {
                    cells.add(cell);
                }
            }
        }
        states = List.copyOf(cells);
    }

    int rows() {
        return rows;
    }

    int columns() {
        return columns;
    }

    boolean isGoal(State state) {
        return state.equals(goal);
    }

    List<State> states() {
        return states;
    }

    boolean isTerminal(State state) {
        return isGoal(state) || state.equals(loss);
    }

    double reward(State state) {
        if (isGoal(state)) {
            return 1.0;
        }
        if (state.equals(loss)) {
            return -1.0;
        }
        return -0.04;
    }

    List<Transition> transitions(State state, Direction action) {
        if (isTerminal(state)) {
            return List.of(new Transition(state, 1.0));
        }
        return List.of(
                new Transition(destination(state, action), FORWARD),
                new Transition(destination(state, action.left()), SIDE),
                new Transition(destination(state, action.right()), SIDE));
    }

    State move(State state, Direction action, RandomGenerator random) {
        List<Transition> outcomes = transitions(state, action);
        double draw = random.nextDouble();
        for (Transition outcome : outcomes) {
            draw -= outcome.probability();
            if (draw < 0) {
                return outcome.destination();
            }
        }
        return outcomes.getLast().destination();
    }

    private State destination(State state, Direction direction) {
        State candidate = state.offset(direction);
        if (candidate.row() < 1 || candidate.row() > rows
                || candidate.column() < 1 || candidate.column() > columns
                || candidate.equals(WALL)) {
            return state;
        }
        return candidate;
    }

    record Transition(State destination, double probability) {}
}
