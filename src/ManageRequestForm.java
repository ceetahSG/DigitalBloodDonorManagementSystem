/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */

/**
 *
 * @author CETAH
 */
import javax.swing.table.DefaultTableModel;
import java.io.*;
import javax.swing.*;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class ManageRequestForm extends javax.swing.JFrame {

    // ==== PATHS ====
    private static final String BLOOD_REQ_PATH =
        "src\\BloodRequest.txt";
    private static final String MANAGE_AUDIT_PATH =
        "src\\ManageRequest.txt";

    // ==== TRUE FILE SCHEMA (DO NOT CHANGE ORDER) ====
    // 0  request_id
    // 1  created_at
    // 2  name
    // 3  phone
    // 4  blood_group
    // 5  bags
    // 6  needed_by
    // 7  location
    // 8  note
    // 9  share_contact
    // 10 status
    // 11 owner_key
    private static final String[] FILE_COLS = new String[] {
        "request_id","created_at","name","phone","blood_group","bags",
        "needed_by","location","note","share_contact","status","owner_key"
    };
    private static final int FILE_COL_STATUS    = 10;

    // ==== UI: show only 5 columns (Name, Group, Location, Contact, Status) ====
    private static final String[] UI_HEADERS = new String[] {
        "Requester Name", "Blood Group", "Location", "Contact", "Status"
    };
    // Mapping from UI -> FILE indices
    // UI[0]=name(2), UI[1]=blood_group(4), UI[2]=location(7), UI[3]=phone(3), UI[4]=status(10)
    private static final int[] UI_TO_FILE = new int[] { 2, 4, 7, 3, 10 };
    private static final int UI_COL_STATUS = 4; // status column in UI

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // keep full rows (12 columns) to write back safely
    private java.util.List<String[]> fullRows;
    private DefaultTableModel uiModel;

    public ManageRequestForm() {
        initComponents();
        setLocationRelativeTo(null);

        // Button styles
        btnApprove.setBackground(new java.awt.Color(0, 153, 76));
        btnApprove.setForeground(java.awt.Color.WHITE);
        btnApprove.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 14));

        btnReject.setBackground(new java.awt.Color(204, 0, 0));
        btnReject.setForeground(java.awt.Color.WHITE);
        btnReject.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 14));

        btnBack.setBackground(new java.awt.Color(0, 51, 102));
        btnBack.setForeground(java.awt.Color.WHITE);
        btnBack.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 14));

        // Build UI model with only 5 columns and non-editable cells
        uiModel = new DefaultTableModel(UI_HEADERS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        requestTable.setModel(uiModel);

        ensureHeaders();
        loadRequestsFromFile();
    }

    // ==== UTIL ====
    private void ensureHeaders() {
        ensureHeader(BLOOD_REQ_PATH, String.join(",", FILE_COLS));
        ensureHeader(MANAGE_AUDIT_PATH, "timestamp,admin_user,request_id,old_status,new_status,notes");
    }
    private void ensureHeader(String path, String header) {
        try {
            File f = new File(path);
            if (!f.exists() || f.length() == 0) {
                if (f.getParentFile() != null) f.getParentFile().mkdirs();
                try (BufferedWriter bw = new BufferedWriter(new FileWriter(f, true))) {
                    bw.write(header);
                    bw.newLine();
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Header check failed: " + e.getMessage(),
                    "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    private static String safe(String s) {
        if (s == null) return "";
        return s.trim().replace("\r", " ").replace("\n", " ").replace(",", ";");
    }
    private LocalDate parseISO(String s) {
        try { return LocalDate.parse(s, ISO_DATE); } catch (Exception e) { return null; }
    }

    // ==== LOAD ====
    private void loadRequestsFromFile() {
        uiModel.setRowCount(0);
        fullRows = new java.util.ArrayList<>();
        try {
            Path p = Path.of(BLOOD_REQ_PATH);
            if (!Files.exists(p)) return;

            java.util.List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) { // skip header
                String line = lines.get(i);
                if (line == null || line.isEmpty()) continue;
                String[] a = line.split(",", -1);
                if (a.length < FILE_COLS.length) continue;

                // Optional: auto-expire Open requests (not shown in UI, but will persist on update)
                if ("Open".equalsIgnoreCase(a[FILE_COL_STATUS])) {
                    LocalDate neededBy = parseISO(a[6]); // needed_by
                    LocalDate today = LocalDate.now(ZoneId.systemDefault());
                    if (neededBy != null && neededBy.isBefore(today)) {
                        a[FILE_COL_STATUS] = "Expired";
                    }
                }

                fullRows.add(a);

                // Build UI row with only 5 fields (Name, Group, Location, Phone, Status)
                Object[] uiRow = new Object[UI_HEADERS.length];
                uiRow[0] = a[2];  // name
                uiRow[1] = a[4];  // blood_group
                uiRow[2] = a[7];  // location
                uiRow[3] = a[3];  // phone
                uiRow[4] = a[10]; // status
                uiModel.addRow(uiRow);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Failed to load requests: " + e.getMessage(),
                    "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==== SAVE BACK (persist any status changes) ====
    private void writeAllBack() throws IOException {
        java.util.List<String> out = new java.util.ArrayList<>();
        out.add(String.join(",", FILE_COLS));
        for (String[] row : fullRows) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < FILE_COLS.length; c++) {
                sb.append(safe(row[c]));
                if (c < FILE_COLS.length - 1) sb.append(",");
            }
            out.add(sb.toString());
        }
        Path path = Path.of(BLOOD_REQ_PATH);
        Path tmp  = path.resolveSibling("BloodRequest.tmp");
        Files.write(tmp, out, StandardCharsets.UTF_8);
        Files.move(tmp, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                         java.nio.file.StandardCopyOption.ATOMIC_MOVE);
    }

    // ==== AUDIT ====
    private void appendAudit(String admin, String reqId, String oldS, String newS, String notes) {
        ensureHeaders();
        String line = String.join(",",
            Instant.now().toString(),
            safe(admin == null ? "admin" : admin),
            safe(reqId),
            safe(oldS),
            safe(newS),
            safe(notes == null ? "" : notes)
        );
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(MANAGE_AUDIT_PATH, true))) {
            bw.write(line);
            bw.newLine();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Audit write failed: " + e.getMessage(),
                    "Audit Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ==== STATUS CHANGE (Approve / Reject buttons) ====
    private void updateStatus(String newStatus) {
        int viewRow = requestTable.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a request.");
            return;
        }
        int uiRow = requestTable.convertRowIndexToModel(viewRow);

        String oldStatus = String.valueOf(uiModel.getValueAt(uiRow, UI_COL_STATUS));
        if (oldStatus.equalsIgnoreCase(newStatus)) {
            JOptionPane.showMessageDialog(this, "Already " + newStatus + ".");
            return;
        }

        // Update UI
        uiModel.setValueAt(newStatus, uiRow, UI_COL_STATUS);

        try {
            // Update full row (we need request_id for audit)
            String[] full = fullRows.get(uiRow);
            String reqId = full[0]; // request_id
            full[FILE_COL_STATUS] = newStatus;

            writeAllBack();
            appendAudit("admin", reqId, oldStatus, newStatus, "");
            JOptionPane.showMessageDialog(this, "Status updated: " + oldStatus + " → " + newStatus);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Failed to save: " + e.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ====== NetBeans GUI (unchanged except GradientPanel) ======
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jTextField1 = new javax.swing.JTextField();
        jPanel1 = new GradientPanel();
        jScrollPane1 = new javax.swing.JScrollPane();
        requestTable = new javax.swing.JTable();
        btnApprove = new javax.swing.JButton();
        btnReject = new javax.swing.JButton();
        btnBack = new javax.swing.JButton();

        jTextField1.setText("jTextField1");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        requestTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {},
            new String [] { "Requester Name", "Blood Group", "Location", "Contact", "Status" }
        ));
        jScrollPane1.setViewportView(requestTable);

        btnApprove.setText("Approve");
        btnApprove.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApproveActionPerformed(evt);
            }
        });

        btnReject.setText("Reject");
        btnReject.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRejectActionPerformed(evt);
            }
        });

        btnBack.setText("Back");
        btnBack.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBackActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 820, Short.MAX_VALUE)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(btnApprove)
                        .addGap(18, 18, 18)
                        .addComponent(btnReject)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnBack)))
                .addGap(0, 0, 0))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jScrollPane1, javax.swing.GroupLayout.DEFAULT_SIZE, 380, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnApprove)
                    .addComponent(btnReject)
                    .addComponent(btnBack))
                .addGap(6, 6, 6))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnApproveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApproveActionPerformed
        updateStatus("Approved");
    }//GEN-LAST:event_btnApproveActionPerformed

    private void btnRejectActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRejectActionPerformed
        updateStatus("Rejected");
    }//GEN-LAST:event_btnRejectActionPerformed

    private void btnBackActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBackActionPerformed
        new AdminDashboard().setVisible(true);
        this.dispose();
    }//GEN-LAST:event_btnBackActionPerformed

    public static void main(String args[]) {
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {}
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new ManageRequestForm().setVisible(true);
            }
        });
    }

    // ==== Gradient background panel ====
    static class GradientPanel extends JPanel {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            Color c1 = new Color(216, 254, 254);
            Color c2 = new Color(171, 241, 241);
            GradientPaint gp = new GradientPaint(0, 0, c1, getWidth(), getHeight(), c2);
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnApprove;
    private javax.swing.JButton btnBack;
    private javax.swing.JButton btnReject;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTable requestTable;
    // End of variables declaration//GEN-END:variables
}
