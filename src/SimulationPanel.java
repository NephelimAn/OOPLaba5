import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.*;
import java.util.List;
import java.util.Locale;

final class SimulationPanel extends JPanel {
    private static final Color INK = new Color(22, 42, 62);
    private static final Color BLUE = new Color(38, 88, 174);
    private static final Color BACKGROUND = new Color(244, 247, 252);

    private final Environment environment;
    private final Agent agent;
    private final JPanel board = new Board();
    private final JLabel status = new JLabel();
    private final JButton play = new JButton("Пуск");
    private final JButton step = new JButton("Шаг");
    private final Timer timer = new Timer(500, event -> advance());

    SimulationPanel(Environment environment, Agent agent) {
        super(new BorderLayout(0, 12));
        this.environment = environment;
        this.agent = agent;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 6));
        header.setOpaque(false);
        JLabel title = new JLabel("Стратегия движения агента");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(INK);
        header.add(title);
        header.add(new JLabel("Стрелка — действие стратегии  ·  Число — полезность  ·  Синяя линия — пройденный путь"));
        add(header, BorderLayout.NORTH);
        add(board, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton reset = new JButton("Сброс");
        actions.add(play);
        actions.add(step);
        actions.add(reset);
        JPanel footer = new JPanel(new GridLayout(2, 1, 0, 8));
        footer.setOpaque(false);
        footer.add(status);
        footer.add(actions);
        add(footer, BorderLayout.SOUTH);

        play.addActionListener(event -> {
            if (timer.isRunning()) {
                timer.stop();
            } else {
                timer.start();
            }
            refresh();
        });
        step.addActionListener(event -> advance());
        reset.addActionListener(event -> {
            timer.stop();
            agent.reset();
            refresh();
        });
        refresh();
    }

    private void advance() {
        agent.move();
        if (agent.finished()) {
            timer.stop();
        }
        refresh();
    }

    private void refresh() {
        State current = agent.position();
        String phase = current.equals(Environment.GOAL) ? "Цель достигнута"
                : current.equals(Environment.LOSS) ? "Терминал −1"
                : "Следующее действие " + agent.decide(current).arrow;
        status.setText(String.format(Locale.ROOT, "Клетка (%d, %d)   |   Шаг %d   |   Награда %+.2f   |   %s",
                current.row(), current.column(), agent.path().size() - 1, agent.totalReward(), phase));
        play.setText(timer.isRunning() ? "Пауза" : "Пуск");
        play.setEnabled(!agent.finished());
        step.setEnabled(!agent.finished() && !timer.isRunning());
        board.repaint();
    }

    private final class Board extends JPanel {
        Board() {
            setPreferredSize(new Dimension(660, 400));
            setBackground(BACKGROUND);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = (getWidth() - 28) / Environment.COLUMNS;
            int height = (getHeight() - 28) / Environment.ROWS;

            for (int row = Environment.ROWS; row >= 1; row--) {
                for (int column = 1; column <= Environment.COLUMNS; column++) {
                    drawCell(g, new State(row, column), width, height);
                }
            }

            List<State> path = agent.path();
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int index = 1; index < path.size(); index++) {
                State from = path.get(index - 1);
                State to = path.get(index);
                g.drawLine(trackX(from, width), trackY(from, height), trackX(to, width), trackY(to, height));
            }
            State current = agent.position();
            int x = trackX(current, width);
            int y = trackY(current, height);
            g.setColor(Color.WHITE);
            g.fillOval(x - 12, y - 12, 24, 24);
            g.setColor(BLUE);
            g.fillOval(x - 9, y - 9, 18, 18);
            g.dispose();
        }

        private void drawCell(Graphics2D g, State state, int width, int height) {
            int x = 24 + (state.column() - 1) * width;
            int y = 4 + (Environment.ROWS - state.row()) * height;
            boolean wall = state.equals(Environment.WALL);
            Color fill = Color.WHITE;
            String label;
            if (wall) {
                fill = new Color(217, 225, 235);
                label = "Стена";
            } else if (environment.isTerminal(state)) {
                boolean goal = state.equals(Environment.GOAL);
                fill = goal ? new Color(206, 239, 220) : new Color(250, 220, 220);
                label = goal ? "+1" : "−1";
            } else {
                label = agent.decide(state).arrow;
            }
            g.setColor(fill);
            g.fillRoundRect(x, y, width - 5, height - 5, 12, 12);
            g.setColor(INK);
            g.setFont(getFont().deriveFont(Font.BOLD, 25f));
            g.drawString(label, x + 14, y + 35);
            if (!wall && !environment.isTerminal(state)) {
                g.setFont(getFont().deriveFont(16f));
                g.drawString(String.format(Locale.ROOT, "%.3f", agent.utility(state)), x + 14, y + 58);
                if (state.equals(Environment.START)) {
                    g.drawString("Старт", x + 14, y + 82);
                }
            }

            g.setFont(getFont().deriveFont(13f));
            if (state.column() == 1) {
                g.drawString(Integer.toString(state.row()), 5, y + height / 2);
            }
            if (state.row() == 1) {
                g.drawString(Integer.toString(state.column()), x + width / 2, y + height + 14);
            }
        }

        private int trackX(State state, int width) {
            return 24 + state.column() * width - 27;
        }

        private int trackY(State state, int height) {
            return 4 + (Environment.ROWS - state.row()) * height + height - 24;
        }
    }
}
