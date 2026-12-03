import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.IntStream;

final class SimulationPanel extends JPanel {
    private static final Color INK = new Color(22, 42, 62);
    private static final Color BLUE = new Color(38, 88, 174);
    private static final Color BACKGROUND = new Color(244, 247, 252);

    private Environment environment;
    private Agent agent;
    private double scale = 1.0;
    private final Board board = new Board();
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

        JPanel header = new JPanel(new GridLayout(3, 1, 0, 6));
        header.setOpaque(false);
        JLabel title = new JLabel("Стратегия движения агента");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(INK);
        header.add(title);
        header.add(new JLabel("Стрелка — действие стратегии  ·  Число — полезность  ·  Синяя линия — пройденный путь"));
        Integer[] sizes = IntStream.rangeClosed(Environment.MIN_SIZE, Environment.MAX_SIZE)
                .boxed().toArray(Integer[]::new);
        JComboBox<Integer> rows = new JComboBox<>(sizes);
        JComboBox<Integer> columns = new JComboBox<>(sizes);
        rows.setSelectedItem(environment.rows());
        columns.setSelectedItem(environment.columns());
        JLabel rowsLabel = new JLabel("Строки");
        rowsLabel.setLabelFor(rows);
        JLabel columnsLabel = new JLabel("Столбцы");
        columnsLabel.setLabelFor(columns);
        JButton apply = new JButton("Применить размер");
        apply.addActionListener(event -> resizeBoard((int) rows.getSelectedItem(), (int) columns.getSelectedItem()));
        JPanel dimensions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dimensions.setOpaque(false);
        dimensions.add(rowsLabel);
        dimensions.add(rows);
        dimensions.add(columnsLabel);
        dimensions.add(columns);
        dimensions.add(apply);
        JLabel zoomLabel = new JLabel("Масштаб");
        JComboBox<String> zoom = new JComboBox<>(new String[]{"50%", "75%", "100%", "125%", "150%", "200%"});
        zoom.setSelectedItem("100%");
        zoomLabel.setLabelFor(zoom);
        zoom.addActionListener(event -> {
            String percent = (String) zoom.getSelectedItem();
            scale = Integer.parseInt(percent.substring(0, percent.length() - 1)) / 100.0;
            board.revalidate();
            board.repaint();
        });
        dimensions.add(zoomLabel);
        dimensions.add(zoom);
        header.add(dimensions);
        add(header, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(board);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(660, 400));
        add(scroll, BorderLayout.CENTER);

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
        reset.addActionListener(event -> resetEpisode());
        refresh();
    }

    private void resizeBoard(int rows, int columns) {
        if (rows == environment.rows() && columns == environment.columns()) {
            return;
        }
        environment = new Environment(rows, columns);
        agent = new Agent(environment, new Random());
        board.revalidate();
        resetEpisode();
    }

    private void resetEpisode() {
        timer.stop();
        agent.reset();
        refresh();
        // Дождаться обновления размеров области прокрутки после смены поля.
        SwingUtilities.invokeLater(board::showStart);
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
        String phase = environment.isGoal(current) ? "Цель достигнута"
                : agent.finished() ? "Терминал −1"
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
            setBackground(BACKGROUND);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = unscaledSize();
            return new Dimension((int) Math.ceil(size.width * scale), (int) Math.ceil(size.height * scale));
        }

        private Dimension unscaledSize() {
            return new Dimension(Math.max(660, 28 + 105 * environment.columns()),
                    Math.max(400, 28 + 105 * environment.rows()));
        }

        private void showStart() {
            Dimension size = getPreferredSize();
            int cellWidth = (int) Math.ceil(size.width / (double) environment.columns());
            int cellHeight = (int) Math.ceil(size.height / (double) environment.rows());
            scrollRectToVisible(new Rectangle(0, size.height - cellHeight, cellWidth, cellHeight));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(scale, scale);
            Dimension size = unscaledSize();
            int width = (size.width - 28) / environment.columns();
            int height = (size.height - 28) / environment.rows();

            for (int row = environment.rows(); row >= 1; row--) {
                for (int column = 1; column <= environment.columns(); column++) {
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
            int y = 4 + (environment.rows() - state.row()) * height;
            boolean wall = state.equals(Environment.WALL);
            Color fill = Color.WHITE;
            String label;
            if (wall) {
                fill = new Color(217, 225, 235);
                label = "Стена";
            } else if (environment.isTerminal(state)) {
                boolean goal = environment.isGoal(state);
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
            return 4 + (environment.rows() - state.row()) * height + height - 24;
        }
    }
}
