import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

final class Agent {
    private static final double GAMMA = 1.0;
    private static final double EPSILON = 1e-12;

    private final Environment environment;
    private final RandomGenerator random;
    private final Map<State, Direction> policy = new HashMap<>();
    private final List<State> path = new ArrayList<>();
    private Map<State, Double> utilities;
    private double totalReward;

    Agent(Environment environment, RandomGenerator random) {
        this.environment = environment;
        this.random = random;
        calculatePolicy();
        reset();
    }

    private void calculatePolicy() {
        // Из каждой клетки начальная стратегия допускает выход в терминал.
        for (State state : environment.states()) {
            if (!environment.isTerminal(state)) {
                policy.put(state, state.row() == environment.rows() ? Direction.RIGHT : Direction.UP);
            }
        }

        boolean improved;
        do {
            utilities = evaluatePolicy();
            improved = false;
            for (State state : environment.states()) {
                if (environment.isTerminal(state)) {
                    continue;
                }
                Direction best = policy.get(state);
                double bestValue = expectedUtility(state, best, utilities);
                for (Direction direction : Direction.values()) {
                    double candidate = expectedUtility(state, direction, utilities);
                    if (candidate > bestValue + EPSILON) {
                        best = direction;
                        bestValue = candidate;
                    }
                }
                if (best != policy.get(state)) {
                    policy.put(state, best);
                    improved = true;
                }
            }
        } while (improved);
    }

    private Map<State, Double> evaluatePolicy() {
        Map<State, Double> values = new HashMap<>();
        for (State state : environment.states()) {
            values.put(state, environment.isTerminal(state) ? environment.reward(state) : 0.0);
        }

        double change;
        do {
            Map<State, Double> next = new HashMap<>(values);
            change = 0.0;
            for (State state : policy.keySet()) {
                double value = environment.reward(state)
                        + GAMMA * expectedUtility(state, policy.get(state), values);
                next.put(state, value);
                change = Math.max(change, Math.abs(value - values.get(state)));
            }
            values = next;
        } while (change > EPSILON);
        return values;
    }

    private double expectedUtility(State state, Direction direction, Map<State, Double> values) {
        double expected = 0.0;
        for (Environment.Transition outcome : environment.transitions(state, direction)) {
            expected += outcome.probability() * values.get(outcome.destination());
        }
        return expected;
    }

    Direction decide(State state) {
        return policy.get(state);
    }

    double utility(State state) {
        return utilities.get(state);
    }

    State position() {
        return path.getLast();
    }

    List<State> path() {
        return List.copyOf(path);
    }

    double totalReward() {
        return totalReward;
    }

    boolean finished() {
        return environment.isTerminal(position());
    }

    void move() {
        if (!finished()) {
            State next = environment.move(position(), decide(position()), random);
            path.add(next);
            totalReward += environment.reward(next);
        }
    }

    void reset() {
        path.clear();
        path.add(Environment.START);
        totalReward = environment.reward(Environment.START);
    }
}
