/*
 * DonationHistory.java — NetBeans design intact; adds Start/End date filtering on Apply.
 * File format (CSV; header optional):
 * user_id,donation_date,blood_group,units_ml,location,hospital,status,notes
 * Example line:
 * user_123,2025-07-02,O+,450,City Blood Center,Riverdale,COMPLETED,
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.event.ActionEvent;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

public class DonationHistory extends javax.swing.JFrame {

    // ===== CONFIG — change these =====
    private static final String CURRENT_USER_ID = "user_123";               // "" to disable user filter
    private static final String DATA_FILE = "src\\donationhistory.txt"; // use ABSOLUTE path

    // Date formats accepted in file and inputs
    private static final DateTimeFormatter OUT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter[] INPUT_FMTS = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("MM-dd-yyyy")
    };

    public DonationHistory() {
        initComponents();
        setLocationRelativeTo(null);

        // Keep your design: just wire Apply and start with empty table
        Apply.addActionListener(this::onApply);

        // Ensure the table starts EMPTY (NetBeans often adds 4 null rows by default)
        DefaultTableModel model = (DefaultTableModel) jTable1.getModel();
        model.setRowCount(0);
    }

    // ========== Apply button handler ==========
    private void onApply(ActionEvent e) {
        // 1) Parse & validate dates
        LocalDate start, end;
        try {
            String s = jTextField1.getText().trim();
            String t = jTextField2.getText().trim();
            if (s.isEmpty() || t.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Enter both Start Date and End Date (YYYY-MM-DD).",
                        "Missing date", JOptionPane.WARNING_MESSAGE);
                return;
            }
            start = parseAnyDate(s);
            end   = parseAnyDate(t);
            if (start.isAfter(end)) {
                JOptionPane.showMessageDialog(this, "Start date must be before or same as End date.",
                        "Invalid range", JOptionPane.WARNING_MESSAGE);
                return;
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid date. Use YYYY-MM-DD (also accepts dd/MM/yyyy or MM-dd-yyyy).",
                    "Date error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 2) Read file and filter inclusively (start <= date <= end)
        List<Row> rows;
        try {
            rows = readFilteredRows(DATA_FILE, CURRENT_USER_ID, start, end);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not read file:\n" + new File(DATA_FILE).getAbsolutePath() + "\n" + ex.getMessage(),
                    "File error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 3) Render table (don’t touch your layout)
        DefaultTableModel model = (DefaultTableModel) jTable1.getModel();
        model.setRowCount(0);
        int totalMl = 0, nCompleted = 0, nDeferred = 0, nRejected = 0;

        for (Row r : rows) {
            model.addRow(new Object[] {
                    r.date.format(OUT_FMT),
                    r.bloodGroup,
                    r.unitsMl,
                    r.location,
                    r.status
            });
            totalMl += r.unitsMl;
            String st = r.status == null ? "" : r.status.trim().toUpperCase(Locale.ENGLISH);
            if (st.equals("COMPLETED")) nCompleted++;
            else if (st.equals("DEFERRED")) nDeferred++;
            else if (st.equals("REJECTED")) nRejected++;
        }

        // 4) Keep your subtitle label; update it with a summary
        jLabel3.setText(String.format("%d records • %d ml • %d completed, %d deferred, %d rejected",
                rows.size(), totalMl, nCompleted, nDeferred, nRejected));

        if (rows.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No donations found in this range.", "No results",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ===== File reading (inclusive filter; robust header/BOM handling) =====
    private static class Row {
        String userId;
        LocalDate date;
        String bloodGroup;
        int unitsMl;
        String location;
        String hospital;
        String status;
    }

    private List<Row> readFilteredRows(String path, String userId, LocalDate start, LocalDate end) throws IOException {
        List<Row> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            String line;
            boolean headerChecked = false;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;
                line = stripBOM(line).trim();
                if (line.isEmpty()) continue;

                if (!headerChecked) {
                    headerChecked = true;
                    String low = line.toLowerCase(Locale.ENGLISH);
                    if (low.startsWith("user_id") && low.contains("donation_date")) {
                        // header row, skip
                        continue;
                    }
                }

                List<String> c = parseCsvLine(line);
                // Expected order: 0:user_id 1:donation_date 2:bg 3:units 4:location 5:hospital 6:status 7:notes
                String uid   = get(c, 0);
                String dstr  = get(c, 1);
                String bg    = get(c, 2);
                String units = get(c, 3);
                String loc   = get(c, 4);
                String hosp  = get(c, 5);
                String stat  = get(c, 6);

                if (uid == null || uid.trim().isEmpty()) continue;
                if (!userId.isEmpty() && !uid.trim().equals(userId)) continue; // enforce user-only if set

                LocalDate d = tryParseDate(dstr);
                if (d == null) continue;

                // INCLUSIVE range
                if (d.isBefore(start) || d.isAfter(end)) continue;

                Row r = new Row();
                r.userId = uid.trim();
                r.date = d;
                r.bloodGroup = safe(bg);
                r.unitsMl = safeParseInt(units, 0);
                r.location = safe(loc);
                r.hospital = safe(hosp);
                r.status = safe(stat).isEmpty() ? "COMPLETED" : stat.trim();

                out.add(r);
            }
        }
        // newest first
        out.sort((a, b) -> b.date.compareTo(a.date));
        return out;
    }

    // ===== Helpers =====
    private static String stripBOM(String s) {
        return (s.length() > 0 && s.charAt(0) == '\uFEFF') ? s.substring(1) : s;
    }
    private static String safe(String s) { return s == null ? "" : s.trim(); }
    private static String get(List<String> list, int idx) { return (idx >= 0 && idx < list.size()) ? list.get(idx) : null; }
    private static int safeParseInt(String s, int def) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return def; }
    }
    private static LocalDate tryParseDate(String s) {
        if (s == null) return null;
        String v = s.trim();
        for (DateTimeFormatter f : INPUT_FMTS) {
            try { return LocalDate.parse(v, f); } catch (DateTimeParseException ignored) {}
        }
        return null;
    }
    private static LocalDate parseAnyDate(String s) {
        LocalDate d = tryParseDate(s);
        if (d == null) throw new IllegalArgumentException("Invalid date: " + s);
        return d;
    }
    /** CSV parser supporting quoted fields and commas inside quotes. */
    private static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQ = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQ) {
                if (c == '\"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '\"') { cur.append('\"'); i++; }
                    else inQ = false;
                } else cur.append(c);
            } else {
                if (c == '\"') inQ = true;
                else if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
                else cur.append(c);
            }
        }
        out.add(cur.toString());
        for (int i = 0; i < out.size(); i++) out.set(i, out.get(i).trim());
        return out;
    }

    // ====== NetBeans‑generated UI (UNCHANGED) ======
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel5 = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jTextField1 = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jTextField2 = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        Apply = new javax.swing.JButton();
        Back = new javax.swing.JButton();
        jLabel3 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jPanel1.setBackground(new java.awt.Color(216, 254, 254));

        jLabel5.setBackground(new java.awt.Color(0, 204, 204));
        jLabel5.setFont(new java.awt.Font("Arial", 1, 36)); // NOI18N
        jLabel5.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel5.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/icons8-history-64.png"))); // NOI18N
        jLabel5.setText("Donation History");
        jLabel5.setOpaque(true);

        jLabel1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel1.setText("Start Date:");

        jTextField1.setBackground(new java.awt.Color(221, 254, 254));
        jTextField1.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        jLabel2.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jLabel2.setText("End Date:");

        jTextField2.setBackground(new java.awt.Color(221, 254, 254));
        jTextField2.setFont(new java.awt.Font("Arial", 0, 12)); // NOI18N

        jTable1.setBackground(new java.awt.Color(204, 204, 204));
        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] { }, // <<< start empty
            new String [] { "Date", "Blood Group", "Units", "Location", "Status" }
        ));
        jScrollPane1.setViewportView(jTable1);

        Apply.setBackground(new java.awt.Color(171, 241, 241));
        Apply.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Apply.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/icons8-search-30 (1).png"))); // NOI18N
        Apply.setText("Apply");

        Back.setBackground(new java.awt.Color(171, 241, 241));
        Back.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Back.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/back.png"))); // NOI18N
        Back.setText("Back");
        Back.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                BackActionPerformed(evt);
            }
        });

        jLabel3.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel3.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel3.setText("View your past donations by date range");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel5, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addComponent(jScrollPane1)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 69, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(21, 21, 21)
                .addComponent(jLabel2, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 58, Short.MAX_VALUE)
                .addComponent(Apply)
                .addGap(21, 21, 21))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(Back)
                        .addGap(20, 20, 20))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                        .addComponent(jLabel3)
                        .addGap(154, 154, 154))))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jLabel5, javax.swing.GroupLayout.PREFERRED_SIZE, 84, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(jLabel3)
                .addGap(27, 27, 27)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel1)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel2)
                    .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(Apply))
                .addGap(25, 25, 25)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 275, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 23, Short.MAX_VALUE)
                .addComponent(Back)
                .addGap(18, 18, 18))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        pack();
    }// </editor-fold>

    private void BackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_BackActionPerformed
        this.dispose();
        new UserDashboard().setVisible(true);
    }//GEN-LAST:event_BackActionPerformed

    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}

        java.awt.EventQueue.invokeLater(() -> new DonationHistory().setVisible(true));
    }

    // NetBeans vars
    private javax.swing.JButton Apply;
    private javax.swing.JButton Back;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField2;
}
