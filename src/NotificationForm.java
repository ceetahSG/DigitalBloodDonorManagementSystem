import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.io.*;

public class NotificationForm extends JFrame {

    private JPanel listPanel;
    private JScrollPane scroll;
    private JButton btnClose;
    private JLabel title;

    private static final Color THEME_TEAL = new Color(0, 188, 212);
    private static final Color CARD_TEXT = Color.BLACK;  // black text now

    public NotificationForm() {
        initComponents();
        setLocationRelativeTo(null);

        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(new Color(245, 248, 250));

        loadNotifications();
    }

    private void initComponents() {
        setTitle("Notification");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        title = new JLabel("Notification");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        title.setForeground(new Color(35, 112, 180));

        listPanel = new JPanel();
        listPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        scroll = new JScrollPane(listPanel);
        scroll.setBorder(new LineBorder(new Color(200, 210, 220)));

        btnClose = new JButton("Close");
        btnClose.addActionListener(e -> {
            this.dispose();
             new UserDashboard().setVisible(true); // enable if needed
        });

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT));
        footer.setOpaque(false);
        footer.add(btnClose);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.add(header, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        setSize(520, 520);
    }

    private JPanel createNotificationCard(String date, String type, String message) {
        JPanel outer = new JPanel();
        outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));
        outer.setBackground(THEME_TEAL);
        outer.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(THEME_TEAL.darker(), 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));

        // Header: date · type
        JLabel meta = new JLabel(date + " \u00B7 " + type);
        meta.setFont(new Font("Arial", Font.BOLD, 12));
        meta.setForeground(CARD_TEXT);

        // Message: shrink to content
        JLabel msg = new JLabel("<html>" + escapeHtml(message) + "</html>");
        msg.setFont(new Font("Arial", Font.PLAIN, 13));
        msg.setForeground(CARD_TEXT);
        msg.setBorder(new EmptyBorder(4, 2, 4, 2));

        outer.add(meta);
        outer.add(Box.createRigidArea(new Dimension(0, 4)));
        outer.add(msg);

        // Shrink wrap: size to preferred content
        outer.setMaximumSize(new Dimension(Integer.MAX_VALUE, outer.getPreferredSize().height));
        return outer;
    }

    private static String escapeHtml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String getNotificationFilePath() {
        return System.getProperty("user.dir")
                + File.separator + "src"
                + File.separator + "notifications.txt";
    }

    private void loadNotifications() {
        listPanel.removeAll();
        String path = getNotificationFilePath();

        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            boolean any = false;

            while ((line = br.readLine()) != null) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) continue;

                String date = p[0].trim();
                String type = p[1].trim();
                String message = p[2].trim();

                JPanel card = createNotificationCard(date, type, message);
                listPanel.add(card);
                listPanel.add(Box.createRigidArea(new Dimension(0, 10)));
                any = true;
            }

            if (!any) {
                listPanel.add(createNotificationCard("—", "Info", "No notifications found."));
            }
        } catch (IOException e) {
            listPanel.add(createNotificationCard("—", "Info", "No notifications found."));
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new NotificationForm().setVisible(true));
    }
}
