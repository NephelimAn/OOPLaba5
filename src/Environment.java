import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

final class Environment {
    static final int ROWS = 3;
    static final int COLUMNS = 4;
    static final State START = new State(1, 1);
    static final State WALL = new State(2, 2);
    static final State GOAL = new State(3, 4);
    static final State LOSS = new State(2, 4);
    static final double FORWARD = 0.8;
    static final double SIDE = 0.1;

    private final List<State> states;

    Environment() {
        List<State> cells = new ArrayList<>();
        for (int row = 1; row <= ROWS; row++) {
            for (int column = 1; column <= COLUMNS; column++) {
                State cell = new State(row, column);
                if (!cell.equals(WALL)) {
                    cells.add(cell);
                }
            }
        }
        states = List.copyOf(cells);
    }

    List<State> states() {
        return states;
    }

    boolean isTerminal(State state) {
        return state.equals(GOAL) || state.equals(LOSS);
    }

    double reward(State state) {
        if (state.equals(GOAL)) {
            return 1.0;
        }
        if (state.equals(LOSS)) {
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
        return states.contains(candidate) ? candidate : state;
    }

    record Transition(State destination, double probability) {}
}
