import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AuditLogForm extends JFrame {

    // THEME COLORS
    private static final Color TEAL = new Color(0, 188, 212);   // teal like notification box
    private static final Color TEAL_BORDER = TEAL.darker();
    private static final Color BG = new Color(235, 239, 243);   // page bg
    private static final Color HEADER_BLUE = new Color(35, 112, 180);

    // Filter controls
    private JComboBox<String> comboUserFilter;
    private JTextField txtDateFilter;
    private JButton btnFilter, btnReset, btnClose;

    // Card list
    private JPanel listPanel;
    private JScrollPane scroll;

    public AuditLogForm() {
        setTitle("Audit Log Form");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 640);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        root.setBackground(BG);
        setContentPane(root);

        // Title
        JLabel title = new JLabel("Audit Log Form");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(new Color(204, 0, 0));
        JPanel titleWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        titleWrap.setOpaque(false);
        titleWrap.add(title);
        root.add(titleWrap, BorderLayout.NORTH);

        // Filter row
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        controls.setOpaque(false);

        controls.add(new JLabel("Filter by user:"));
        comboUserFilter = new JComboBox<>(new String[]{"All", "Admin", "User", "Staff"});
        comboUserFilter.setPreferredSize(new Dimension(120, 26));
        controls.add(comboUserFilter);

        txtDateFilter = new JTextField();
        txtDateFilter.setToolTipText("YYYY-MM-DD");
        txtDateFilter.setPreferredSize(new Dimension(150, 26));
        controls.add(new JLabel("Date (YYYY-MM-DD):"));
        controls.add(txtDateFilter);

        btnFilter = new JButton("Filter");
        btnReset = new JButton("Reset");
        controls.add(btnFilter);
        controls.add(btnReset);

        root.add(controls, BorderLayout.BEFORE_FIRST_LINE);

        // Audit Log section
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);

        JLabel section = new JLabel("Audit Log");
        section.setFont(new Font("Arial", Font.BOLD, 12));
        section.setForeground(HEADER_BLUE);
        center.add(section, BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(BG);
        listPanel.setBorder(new EmptyBorder(2, 2, 2, 2));

        scroll = new JScrollPane(listPanel);
        scroll.setBorder(new LineBorder(new Color(200, 210, 220)));
        center.add(scroll, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT));
        footer.setOpaque(false);
        btnClose = new JButton("Close");
        footer.add(btnClose);
        root.add(footer, BorderLayout.SOUTH);

        // Actions
        btnFilter.addActionListener(e -> applyFilter());
        btnReset.addActionListener(e -> {
            comboUserFilter.setSelectedIndex(0);
            txtDateFilter.setText("");
            loadAll();
        });
        btnClose.addActionListener(e -> {
            dispose();
            new AdminDashboard().setVisible(true);
        });

        // Keep text wrapping on resize
        scroll.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                applyFilter();
            }
        });

        loadAll();
    }

    // Row object
    private static class Row {
        final String date, user, message;
        Row(String d, String u, String m) { date = d; user = u; message = m; }
    }

    // Read file
    private List<Row> readAllRows() {
        List<Row> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader("src/audit_log.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) continue;
                out.add(new Row(p[0].trim(), p[1].trim(), p[2].trim()));
            }
        } catch (IOException e) {
            out.add(new Row("—", "System", "Failed to load audit log."));
        }
        return out;
    }

    private void loadAll() {
        renderCards(readAllRows());
    }

    private void applyFilter() {
        String wantUser = (String) comboUserFilter.getSelectedItem();
        String wantDate = txtDateFilter.getText().trim();

        List<Row> filtered = new ArrayList<>();
        for (Row r : readAllRows()) {
            boolean okUser = "All".equalsIgnoreCase(wantUser) || r.user.equalsIgnoreCase(wantUser);
            boolean okDate = wantDate.isEmpty() || r.date.contains(wantDate);
            if (okUser && okDate) filtered.add(r);
        }
        renderCards(filtered);
    }

    // Render
    private void renderCards(List<Row> rows) {
        listPanel.removeAll();

        int viewportW = (scroll.getViewport() != null)
                ? scroll.getViewport().getExtentSize().width
                : 0;
        int textWidth = Math.max(320, viewportW - 48);

        for (Row r : rows) {
            JPanel card = createCard(r.date + " · " + r.user, r.message, textWidth);
            listPanel.add(card);
            listPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        listPanel.revalidate();
        listPanel.repaint();
    }

    private JPanel createCard(String metaText, String message, int textWidthPx) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(TEAL);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(TEAL_BORDER, 1, true),
                new EmptyBorder(10, 12, 12, 12)
        ));

        JLabel meta = new JLabel(metaText);
        meta.setFont(new Font("Arial", Font.BOLD, 12));
        meta.setForeground(Color.BLACK);

        JLabel msg = new JLabel("<html><body style='width:" + textWidthPx + "px;'>" +
                escapeHtml(message) + "</body></html>");
        msg.setFont(new Font("Arial", Font.PLAIN, 13));
        msg.setForeground(Color.BLACK);

        card.add(meta);
        card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(msg);
        return card;
    }

    private static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AuditLogForm().setVisible(true));
    }
}
