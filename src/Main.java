import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.util.Random;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Environment environment = new Environment();
            Agent agent = new Agent(environment, new Random());
            JFrame frame = new JFrame("Движение агента в стохастической среде");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new SimulationPanel(environment, agent));
            frame.pack();
            frame.setMinimumSize(frame.getSize());
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
ч