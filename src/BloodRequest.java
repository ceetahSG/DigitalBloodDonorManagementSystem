/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */

/**
 *
 * @author ABN Technology
 */
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.JOptionPane;


public class BloodRequest extends javax.swing.JFrame {

    // ====== CONFIG ======
    private static final String FILE_PATH = "src\\BloodRequest.txt";
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter ALT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Creates new form BloodRequest
     */
    public BloodRequest() {
        initComponents();
        setLocationRelativeTo(null);

        // Location field must be editable (your GUI builder set it false)
        jTextField3.setEditable(true);

        // Optional: placeholder hints (simple)
        jTextField4.setToolTipText("Needed By (yyyy-MM-dd or dd/MM/yyyy)");
        jTextField2.setToolTipText("Phone (digits and +, e.g., +14045550123)");
        jTextField5.setToolTipText("Number of bags (1-10)");

        // Ensure file exists with header
        ensureFileWithHeader();
    }

    // ====== Helpers ======

    private void ensureFileWithHeader() {
        try {
            File f = new File(FILE_PATH);
            if (!f.exists()) {
                f.getParentFile().mkdirs();
                try (BufferedWriter bw = new BufferedWriter(new FileWriter(f, true))) {
                    bw.write("request_id,created_at,name,phone,blood_group,bags,needed_by,location,note,share_contact,status,owner_key");
                    bw.newLine();
                }
            } else {
                // If exists but empty, write header
                if (f.length() == 0) {
                    try (BufferedWriter bw = new BufferedWriter(new FileWriter(f, true))) {
                        bw.write("request_id,created_at,name,phone,blood_group,bags,needed_by,location,note,share_contact,status,owner_key");
                        bw.newLine();
                    }
                }
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Error ensuring file header: " + e.getMessage(),
                    "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String sanitize(String s) {
        if (s == null) return "";
        // Trim and replace internal newlines/commas to keep CSV stable
        String cleaned = s.trim().replace("\r", " ").replace("\n", " ");
        // Replace commas with semicolons to avoid breaking CSV columns
        cleaned = cleaned.replace(",", ";");
        return cleaned;
    }

    private boolean isValidPhone(String s) {
        if (s == null) return false;
        String p = s.trim();
        // Allow leading + and 10-15 digits total (very simple validation)
        return p.matches("^\\+?\\d{10,15}$");
    }

    private LocalDate parseDateFlexible(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        String t = s.trim();
        // Try ISO first
        try {
            return LocalDate.parse(t, ISO_DATE);
        } catch (DateTimeParseException ignored) {}
        // Try dd/MM/yyyy
        try {
            return LocalDate.parse(t, ALT_DATE);
        } catch (DateTimeParseException ignored) {}
        return null;
    }

    private String todayYYYYMMDD() {
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        return today.format(DateTimeFormatter.BASIC_ISO_DATE); // yyyyMMdd
    }

    private String generateRequestId() {
        // Format: YYYYMMDD-XXX (incremental per day)
        String day = todayYYYYMMDD();
        int counter = 0;

        try {
            Path p = Path.of(FILE_PATH);
            if (Files.exists(p)) {
                List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                // skip header
                for (int i = 1; i < lines.size(); i++) {
                    String line = lines.get(i);
                    if (line.isEmpty()) continue;
                    String[] parts = line.split(",", -1);
                    if (parts.length > 0) {
                        String rid = parts[0].trim();
                        if (rid.startsWith(day + "-")) {
                            // Extract the numeric suffix
                            String suffix = rid.substring((day + "-").length());
                            try {
                                int n = Integer.parseInt(suffix);
                                if (n > counter) counter = n;
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }
            }
        } catch (IOException ignored) {}

        int next = counter + 1;
        String suffix = String.format("%03d", next);
        return day + "-" + suffix;
    }

    private void saveRequest(
            String requestId,
            String name,
            String phone,
            String bloodGroup,
            int bags,
            LocalDate neededBy,
            String location,
            String note,
            boolean shareContact
    ) throws IOException {

        String createdAt = Instant.now().toString();
        String neededByStr = neededBy.format(ISO_DATE);
        String share = shareContact ? "1" : "0";
        String status = "Open";
        String ownerKey = phone; // until you add login, phone identifies owner

        String csvLine = String.join(",",
                sanitize(requestId),
                sanitize(createdAt),
                sanitize(name),
                sanitize(phone),
                sanitize(bloodGroup),
                String.valueOf(bags),
                sanitize(neededByStr),
                sanitize(location),
                sanitize(note),
                share,
                status,
                sanitize(ownerKey)
        );

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(FILE_PATH, true))) {
            bw.write(csvLine);
            bw.newLine();
        }
    }

    private void handleSubmit() {
        // Grab values
        String name = jTextField1.getText();
        String phone = jTextField2.getText();
        String bloodGroup = (String) jComboBox1.getSelectedItem();
        String bagsStr = jTextField5.getText();
        String neededByStr = jTextField4.getText();
        String location = jTextField3.getText();
        boolean shareContact = jCheckBox1.isSelected();
        String note = jTextField6.getText();

        // Validate
        if (name == null || name.trim().length() < 2) {
            JOptionPane.showMessageDialog(this, "Please enter a valid full name (min 2 characters).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField1.requestFocus();
            return;
        }

        if (!isValidPhone(phone)) {
            JOptionPane.showMessageDialog(this, "Please enter a valid phone (digits and optional +, 10–15 chars).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField2.requestFocus();
            return;
        }

        if (bloodGroup == null || bloodGroup.equalsIgnoreCase("SELECT")) {
            JOptionPane.showMessageDialog(this, "Please select a blood group.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jComboBox1.requestFocus();
            return;
        }

        int bags;
        try {
            bags = Integer.parseInt(bagsStr.trim());
            if (bags < 1 || bags > 10) {
                JOptionPane.showMessageDialog(this, "Bags needed must be between 1 and 10.",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                jTextField5.requestFocus();
                return;
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Bags needed must be a number (1–10).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField5.requestFocus();
            return;
        }

        LocalDate neededBy = parseDateFlexible(neededByStr);
        if (neededBy == null) {
            JOptionPane.showMessageDialog(this, "Please enter a valid Needed By date (yyyy-MM-dd or dd/MM/yyyy).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField4.requestFocus();
            return;
        }
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        if (neededBy.isBefore(today)) {
            JOptionPane.showMessageDialog(this, "Needed By date cannot be in the past.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField4.requestFocus();
            return;
        }

        if (location == null || location.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Location (City/Area) is required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField3.requestFocus();
            return;
        }

        if (note != null && note.trim().length() > 250) {
            JOptionPane.showMessageDialog(this, "Note is too long (max 250 characters).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            jTextField6.requestFocus();
            return;
        }

        // Anti-spam: (optional) prevent exact duplicate within file for same phone+location+date
        // We’ll skip for now; can add later if needed.

        // Generate ID and save
        String reqId = generateRequestId();
        try {
            saveRequest(reqId, name.trim(), phone.trim(), bloodGroup.trim(), bags, neededBy,
                    location.trim(), note == null ? "" : note.trim(), shareContact);

            JOptionPane.showMessageDialog(this,
                    "Request submitted successfully!\nRequest ID: " + reqId,
                    "Success", JOptionPane.INFORMATION_MESSAGE);

            // Clear form (except maybe name/phone if you want to keep them)
            jTextField1.setText("");
            jTextField2.setText("");
            jComboBox1.setSelectedIndex(0);
            jTextField5.setText("");
            jTextField4.setText("");
            jTextField3.setText("");
            jTextField6.setText("");
            jCheckBox1.setSelected(false);

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Error saving request: " + ex.getMessage(),
                    "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jTextField1 = new javax.swing.JTextField();
        jLabel13 = new javax.swing.JLabel();
        jTextField2 = new javax.swing.JTextField();
        jLabel14 = new javax.swing.JLabel();
        jComboBox1 = new javax.swing.JComboBox<>();
        jLabel15 = new javax.swing.JLabel();
        jTextField3 = new javax.swing.JTextField();
        jLabel16 = new javax.swing.JLabel();
        jTextField4 = new javax.swing.JTextField();
        jLabel17 = new javax.swing.JLabel();
        jTextField5 = new javax.swing.JTextField();
        jLabel18 = new javax.swing.JLabel();
        jCheckBox1 = new javax.swing.JCheckBox();
        jLabel19 = new javax.swing.JLabel();
        jTextField6 = new javax.swing.JTextField();
        jLabel1 = new javax.swing.JLabel();
        Request = new javax.swing.JButton();
        jButton1 = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(255, 255, 0));

        jPanel1.setBackground(new java.awt.Color(216, 254, 254));

        jLabel11.setBackground(new java.awt.Color(0, 204, 204));
        jLabel11.setFont(new java.awt.Font("Arial", 1, 36)); // NOI18N
        jLabel11.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        jLabel11.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/icons8-request-64.png"))); // NOI18N
        jLabel11.setText("Blood Request");
        jLabel11.setOpaque(true);

        jLabel12.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel12.setText("Full Name:");

        jTextField1.setBackground(new java.awt.Color(221, 254, 254));

        jLabel13.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel13.setText("Contact NO:");

        jTextField2.setBackground(new java.awt.Color(221, 254, 254));

        jLabel14.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel14.setText("Blood Group:");

        jComboBox1.setBackground(new java.awt.Color(255, 255, 204));
        jComboBox1.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jComboBox1.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "SELECT", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-" }));

        jLabel15.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel15.setText("Bag Needed:");

        jTextField3.setEditable(false);
        jTextField3.setBackground(new java.awt.Color(221, 254, 254));

        jLabel16.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel16.setText("Needed By:");

        jTextField4.setBackground(new java.awt.Color(221, 254, 254));

        jLabel17.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel17.setText("Location: ");

        jTextField5.setBackground(new java.awt.Color(221, 254, 254));
        // jTextField5.addActionListener(new java.awt.event.ActionListener() {
        //     public void actionPerformed(java.awt.event.ActionEvent evt) {
        //         jTextField5ActionPerformed(evt);
        //     }
        // });

        jLabel18.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel18.setText("Share Contact:");

        jLabel19.setFont(new java.awt.Font("Arial", 1, 14)); // NOI18N
        jLabel19.setText("Note:");

        jTextField6.setBackground(new java.awt.Color(221, 254, 254));

        jLabel1.setFont(new java.awt.Font("Arial", 0, 14)); // NOI18N
        jLabel1.setText("Additional Information if want give than write on this .");

        Request.setBackground(new java.awt.Color(171, 241, 241));
        Request.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        Request.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/icons8-home-button-50.png"))); // NOI18N
        Request.setText("Request");
        Request.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                RequestActionPerformed(evt);
            }
        });

        jButton1.setBackground(new java.awt.Color(171, 241, 241));
        jButton1.setFont(new java.awt.Font("Arial", 1, 12)); // NOI18N
        jButton1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/back.png"))); // NOI18N
        jButton1.setText("Back");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jLabel11, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(25, 25, 25)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(jLabel16)
                            .addComponent(jLabel14)
                            .addComponent(jLabel12))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                    .addComponent(jTextField1)
                                    .addComponent(jComboBox1, 0, 163, Short.MAX_VALUE)
                                    .addComponent(jTextField4))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addComponent(jLabel15)
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                        .addComponent(jTextField5, javax.swing.GroupLayout.PREFERRED_SIZE, 163, javax.swing.GroupLayout.PREFERRED_SIZE))
                                    .addGroup(jPanel1Layout.createSequentialGroup()
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(jLabel13)
                                            .addComponent(jLabel17))
                                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                            .addComponent(jTextField3, javax.swing.GroupLayout.PREFERRED_SIZE, 163, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, 163, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                            .addGroup(jPanel1Layout.createSequentialGroup()
                                .addGap(71, 71, 71)
                                .addComponent(jLabel18)
                                .addGap(18, 18, 18)
                                .addComponent(jCheckBox1))))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(16, 16, 16)
                        .addComponent(jLabel19)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel1)
                            .addComponent(jTextField6, javax.swing.GroupLayout.PREFERRED_SIZE, 492, javax.swing.GroupLayout.PREFERRED_SIZE))))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Request)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jButton1)
                .addGap(22, 22, 22))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 78, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(42, 42, 42)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel12)
                    .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel13)
                    .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel14)
                    .addComponent(jComboBox1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel15)
                    .addComponent(jTextField5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel16)
                        .addComponent(jTextField4, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(jLabel17)
                        .addComponent(jTextField3, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel18)
                    .addComponent(jCheckBox1))
                .addGap(40, 40, 40)
                .addComponent(jLabel1)
                .addGap(18, 18, 18)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jTextField6, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jLabel19))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 62, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Request)
                    .addComponent(jButton1))
                .addGap(21, 21, 21))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jTextField3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jTextField3ActionPerformed
        // (Location) optional: trigger submit on Enter
    }//GEN-LAST:event_jTextField3ActionPerformed

    private void RequestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_RequestActionPerformed
        handleSubmit();
    }//GEN-LAST:event_RequestActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton1ActionPerformed
        this.dispose();
        new UserDashboard().setVisible(true);
    }//GEN-LAST:event_jButton1ActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(BloodRequest.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(BloodRequest.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(BloodRequest.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(BloodRequest.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                new BloodRequest().setVisible(true);
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton Request;
    private javax.swing.JButton jButton1;
    private javax.swing.JCheckBox jCheckBox1;
    private javax.swing.JComboBox<String> jComboBox1;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel19;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField2;
    private javax.swing.JTextField jTextField3;
    private javax.swing.JTextField jTextField4;
    private javax.swing.JTextField jTextField5;
    private javax.swing.JTextField jTextField6;
    // End of variables declaration//GEN-END:variables
}
