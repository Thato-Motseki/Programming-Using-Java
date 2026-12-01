/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */
package ubuntusure.ui;

/**
 *
 * @author thato
 */
import ubuntusure.dao.PolicyDAO;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.RowFilter;
import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.SwingWorker;

public class ViewPoliciesFrame extends javax.swing.JFrame {

    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(ViewPoliciesFrame.class.getName());

    private int currentUserID;

    /**
     * Creates new form ViewPoliciesFrame
     */
    public ViewPoliciesFrame(int currentUserID) {
        initComponents();

        this.currentUserID = currentUserID;

        setTitle("UbuntuSure - Insurance Policies");
        setSize(1150, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        policiesTable.setPreferredSize(null);
        loadPolicies();

        System.out.println("View Policies received User ID: " + this.currentUserID);
    }

    private void loadPolicies() {

        DefaultTableModel model
                = (DefaultTableModel) policiesTable.getModel();

        model.setRowCount(0);

        new SwingWorker<List<Object[]>, Void>() {

            @Override
            protected List<Object[]> doInBackground() throws Exception {

                PolicyDAO policyDAO = new PolicyDAO();

                return policyDAO.getAllPolicies();
            }

            @Override
            protected void done() {

                try {

                    List<Object[]> policies = get();

                    model.setRowCount(0);

                    int active = 0;
                    int expired = 0;

                    for (Object[] policy : policies) {
                        model.addRow(policy);

                        if ("ACTIVE".equals(policy[STATUS_COLUMN])) {
                            active++;
                        } else if ("EXPIRED".equals(policy[STATUS_COLUMN])) {
                            expired++;
                        }
                    }

                    totalPoliciesCount.setText(String.valueOf(policies.size()));
                    activePolicyCount.setText(String.valueOf(active));
                    expiredPoliciesCount.setText(String.valueOf(expired));

                    applyPolicyFilters();

                } catch (InterruptedException ex) {

                    Thread.currentThread().interrupt();

                    JOptionPane.showMessageDialog(
                            ViewPoliciesFrame.this,
                            "Policy loading was interrupted.",
                            "Loading Error",
                            JOptionPane.ERROR_MESSAGE
                    );

                } catch (java.util.concurrent.ExecutionException ex) {

                    Throwable cause = ex.getCause();

                    JOptionPane.showMessageDialog(
                            ViewPoliciesFrame.this,
                            "Failed to load insurance policies.\n"
                            + cause.getMessage(),
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );

                    cause.printStackTrace();
                }
            }

        }.execute();

    }
    private static final int POLICY_ID_COLUMN = 0;
    private static final int POLICY_NUMBER_COLUMN = 1;
    private static final int CUSTOMER_COLUMN = 2;
    private static final int TYPE_COLUMN = 3;
    private static final int STATUS_COLUMN = 8;

    /**
     * Shows only rows matching the Policy Type and Status combo boxes.
     */
    private void applyPolicyFilters() {

        if (!(policiesTable.getRowSorter() instanceof TableRowSorter)) {
            policiesTable.setRowSorter(new TableRowSorter<>(policiesTable.getModel()));
        }

        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter
                = (TableRowSorter<javax.swing.table.TableModel>) policiesTable.getRowSorter();

        List<RowFilter<Object, Object>> filters = new ArrayList<>();

        String type = String.valueOf(policyTypeComboBox.getSelectedItem());
        String status = String.valueOf(statusComboBox.getSelectedItem());

        if (!type.startsWith("All")) {
            filters.add(RowFilter.regexFilter("(?i)^" + Pattern.quote(type) + "$", TYPE_COLUMN));
        }

        if (!status.startsWith("All")) {
            filters.add(RowFilter.regexFilter("(?i)^" + Pattern.quote(status) + "$", STATUS_COLUMN));
        }

        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    /**
     * Lets the officer cancel or permanently delete the selected policy.
     */
    private void removeSelectedPolicy() {

        int selectedRow = policiesTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Please select a policy first.",
                    "No Policy Selected", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = policiesTable.convertRowIndexToModel(selectedRow);
        javax.swing.table.TableModel model = policiesTable.getModel();

        int policyID = Integer.parseInt(model.getValueAt(modelRow, POLICY_ID_COLUMN).toString());
        String policyNumber = String.valueOf(model.getValueAt(modelRow, POLICY_NUMBER_COLUMN));
        String customer = String.valueOf(model.getValueAt(modelRow, CUSTOMER_COLUMN));
        String status = String.valueOf(model.getValueAt(modelRow, STATUS_COLUMN));

        boolean alreadyCancelled = "CANCELLED".equals(status);

        Object[] options = alreadyCancelled
                ? new Object[]{"Delete Permanently", "Cancel"}
                : new Object[]{"Cancel Policy", "Delete Permanently", "Close"};

        int choice = JOptionPane.showOptionDialog(this,
                "Policy " + policyNumber + " (" + customer + ")\n\n"
                + (alreadyCancelled ? ""
                        : "Cancel Policy: the policy is marked CANCELLED and all records are kept.\n\n")
                + "Delete Permanently: the policy and its claims and payments\n"
                + "are removed from the database. This cannot be undone.",
                "Remove Policy",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[options.length - 1]);

        boolean cancelChosen = !alreadyCancelled && choice == 0;
        boolean deleteChosen = alreadyCancelled ? choice == 0 : choice == 1;

        PolicyDAO policyDAO = new PolicyDAO();

        try {
            if (cancelChosen) {
                String reason = JOptionPane.showInputDialog(this,
                        "Reason for cancelling policy " + policyNumber + ":",
                        "Cancel Policy", JOptionPane.QUESTION_MESSAGE);

                if (reason == null) {
                    return;
                }

                policyDAO.cancelPolicy(policyID, currentUserID,
                        reason.trim().isEmpty() ? "Cancelled by officer" : reason.trim());

                JOptionPane.showMessageDialog(this, "Policy " + policyNumber + " has been cancelled.");
                loadPolicies();

            } else if (deleteChosen) {
                int claims = policyDAO.countClaimsForPolicy(policyID);

                int confirm = JOptionPane.showConfirmDialog(this,
                        "Permanently delete policy " + policyNumber + "?\n\n"
                        + "This will also delete " + claims
                        + " claim(s) with their assessments and payments.\n"
                        + "This cannot be undone.",
                        "Confirm Permanent Delete",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                policyDAO.deletePolicy(policyID);

                JOptionPane.showMessageDialog(this, "Policy " + policyNumber + " has been deleted.");
                loadPolicies();
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                    "Could not update the policy.\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        headerPanel = new java.awt.Panel();
        titleLabel = new javax.swing.JLabel();
        subtitleLabel = new javax.swing.JLabel();
        accentPanel = new java.awt.Panel();
        subheaderPanel = new java.awt.Panel();
        policyTypeLabel = new javax.swing.JLabel();
        policyTypeComboBox = new javax.swing.JComboBox<>();
        statusLabel = new javax.swing.JLabel();
        statusComboBox = new javax.swing.JComboBox<>();
        totalPoliciesPanel = new java.awt.Panel();
        totalPoliciesIcon = new javax.swing.JLabel();
        totalPoliciesLabel = new javax.swing.JLabel();
        totalPoliciesCount = new javax.swing.JLabel();
        activePanel = new java.awt.Panel();
        activeIcon = new javax.swing.JLabel();
        activePoliciesLabel = new javax.swing.JLabel();
        activePolicyCount = new javax.swing.JLabel();
        expiredPanel = new java.awt.Panel();
        expiredIcon = new javax.swing.JLabel();
        expiredpoliciesLabel = new javax.swing.JLabel();
        expiredPoliciesCount = new javax.swing.JLabel();
        policiesScrollPane = new javax.swing.JScrollPane();
        policiesTable = new javax.swing.JTable();
        closeButton = new javax.swing.JButton();
        createPolicyButton = new java.awt.Button();
        removePolicyButton = new javax.swing.JButton();
        refreshButton1 = new java.awt.Button();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("UbuntuSure - View Insurance Policies");
        setBackground(new java.awt.Color(255, 255, 255));

        headerPanel.setBackground(new java.awt.Color(22, 45, 74));
        headerPanel.setPreferredSize(new java.awt.Dimension(1100, 80));

        titleLabel.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        titleLabel.setForeground(new java.awt.Color(255, 255, 255));
        titleLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        titleLabel.setText("Insurance Policies");

        subtitleLabel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        subtitleLabel.setForeground(new java.awt.Color(204, 204, 204));
        subtitleLabel.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        subtitleLabel.setText("Review and monitor policies registered in the system");

        javax.swing.GroupLayout headerPanelLayout = new javax.swing.GroupLayout(headerPanel);
        headerPanel.setLayout(headerPanelLayout);
        headerPanelLayout.setHorizontalGroup(
            headerPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headerPanelLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(headerPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(subtitleLabel)
                    .addComponent(titleLabel))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        headerPanelLayout.setVerticalGroup(
            headerPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(headerPanelLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(titleLabel)
                .addGap(2, 2, 2)
                .addComponent(subtitleLabel)
                .addContainerGap(12, Short.MAX_VALUE))
        );

        accentPanel.setBackground(new java.awt.Color(38, 160, 145));
        accentPanel.setName("accentPanel"); // NOI18N
        accentPanel.setPreferredSize(new java.awt.Dimension(1100, 4));

        javax.swing.GroupLayout accentPanelLayout = new javax.swing.GroupLayout(accentPanel);
        accentPanel.setLayout(accentPanelLayout);
        accentPanelLayout.setHorizontalGroup(
            accentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 1100, Short.MAX_VALUE)
        );
        accentPanelLayout.setVerticalGroup(
            accentPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 4, Short.MAX_VALUE)
        );

        subheaderPanel.setBackground(new java.awt.Color(241, 244, 248));
        subheaderPanel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        subheaderPanel.setForeground(new java.awt.Color(18, 38, 63));
        subheaderPanel.setPreferredSize(new java.awt.Dimension(1000, 50));

        policyTypeLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        policyTypeLabel.setForeground(new java.awt.Color(18, 38, 63));
        policyTypeLabel.setText("Policy Type:");

        policyTypeComboBox.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        policyTypeComboBox.setForeground(new java.awt.Color(45, 55, 72));
        policyTypeComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All Types", "MOTOR", "PROPERTY", "LIFE", "HEALTH" }));
        policyTypeComboBox.setPreferredSize(new java.awt.Dimension(160, 32));
        policyTypeComboBox.addActionListener(this::policyTypeComboBoxActionPerformed);

        statusLabel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        statusLabel.setForeground(new java.awt.Color(18, 38, 63));
        statusLabel.setText("Status:");

        statusComboBox.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        statusComboBox.setForeground(new java.awt.Color(45, 55, 72));
        statusComboBox.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "All Statuses", "ACTIVE", "EXPIRED", "CANCELLED" }));
        statusComboBox.setPreferredSize(new java.awt.Dimension(160, 32));
        statusComboBox.addActionListener(this::statusComboBoxActionPerformed);

        javax.swing.GroupLayout subheaderPanelLayout = new javax.swing.GroupLayout(subheaderPanel);
        subheaderPanel.setLayout(subheaderPanelLayout);
        subheaderPanelLayout.setHorizontalGroup(
            subheaderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(subheaderPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(policyTypeLabel)
                .addGap(18, 18, 18)
                .addComponent(policyTypeComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(statusLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(statusComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(198, Short.MAX_VALUE))
        );
        subheaderPanelLayout.setVerticalGroup(
            subheaderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(subheaderPanelLayout.createSequentialGroup()
                .addGroup(subheaderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(subheaderPanelLayout.createSequentialGroup()
                        .addGap(19, 19, 19)
                        .addGroup(subheaderPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(policyTypeLabel)
                            .addComponent(statusLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 26, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(subheaderPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(policyTypeComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(subheaderPanelLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(statusComboBox, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        totalPoliciesPanel.setBackground(new java.awt.Color(232, 244, 248));
        totalPoliciesPanel.setPreferredSize(new java.awt.Dimension(330, 70));

        totalPoliciesIcon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/totalPolicies.png"))); // NOI18N

        totalPoliciesLabel.setFont(new java.awt.Font("Corbel", 1, 24)); // NOI18N
        totalPoliciesLabel.setForeground(new java.awt.Color(45, 55, 72));
        totalPoliciesLabel.setText("Total Policies:");

        totalPoliciesCount.setFont(new java.awt.Font("Corbel", 1, 36)); // NOI18N
        totalPoliciesCount.setForeground(new java.awt.Color(18, 38, 63));
        totalPoliciesCount.setText("0");

        javax.swing.GroupLayout totalPoliciesPanelLayout = new javax.swing.GroupLayout(totalPoliciesPanel);
        totalPoliciesPanel.setLayout(totalPoliciesPanelLayout);
        totalPoliciesPanelLayout.setHorizontalGroup(
            totalPoliciesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(totalPoliciesPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(totalPoliciesIcon, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(totalPoliciesLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 169, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(totalPoliciesCount)
                .addContainerGap(91, Short.MAX_VALUE))
        );
        totalPoliciesPanelLayout.setVerticalGroup(
            totalPoliciesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(totalPoliciesPanelLayout.createSequentialGroup()
                .addContainerGap(14, Short.MAX_VALUE)
                .addGroup(totalPoliciesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, totalPoliciesPanelLayout.createSequentialGroup()
                        .addComponent(totalPoliciesIcon)
                        .addGap(18, 18, 18))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, totalPoliciesPanelLayout.createSequentialGroup()
                        .addGroup(totalPoliciesPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(totalPoliciesLabel, javax.swing.GroupLayout.PREFERRED_SIZE, 50, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(totalPoliciesCount))
                        .addContainerGap())))
        );

        activePanel.setBackground(new java.awt.Color(232, 244, 248));
        activePanel.setPreferredSize(new java.awt.Dimension(330, 70));

        activeIcon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/activeIcon.png"))); // NOI18N

        activePoliciesLabel.setFont(new java.awt.Font("Corbel", 1, 24)); // NOI18N
        activePoliciesLabel.setText("Active Policies: ");

        activePolicyCount.setFont(new java.awt.Font("Corbel", 1, 36)); // NOI18N
        activePolicyCount.setForeground(new java.awt.Color(18, 38, 63));
        activePolicyCount.setText("0");

        javax.swing.GroupLayout activePanelLayout = new javax.swing.GroupLayout(activePanel);
        activePanel.setLayout(activePanelLayout);
        activePanelLayout.setHorizontalGroup(
            activePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(activePanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(activeIcon)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(activePoliciesLabel)
                .addGap(18, 18, 18)
                .addComponent(activePolicyCount)
                .addContainerGap(84, Short.MAX_VALUE))
        );
        activePanelLayout.setVerticalGroup(
            activePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, activePanelLayout.createSequentialGroup()
                .addContainerGap(18, Short.MAX_VALUE)
                .addGroup(activePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(activePanelLayout.createSequentialGroup()
                        .addGroup(activePanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(activePoliciesLabel, javax.swing.GroupLayout.DEFAULT_SIZE, 44, Short.MAX_VALUE)
                            .addComponent(activePolicyCount))
                        .addContainerGap())
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, activePanelLayout.createSequentialGroup()
                        .addComponent(activeIcon)
                        .addGap(19, 19, 19))))
        );

        expiredPanel.setBackground(new java.awt.Color(232, 244, 248));
        expiredPanel.setPreferredSize(new java.awt.Dimension(330, 70));

        expiredIcon.setIcon(new javax.swing.ImageIcon(getClass().getResource("/img/expiredPolicies.png"))); // NOI18N

        expiredpoliciesLabel.setFont(new java.awt.Font("Corbel", 1, 24)); // NOI18N
        expiredpoliciesLabel.setForeground(new java.awt.Color(45, 55, 72));
        expiredpoliciesLabel.setText("Expired Policies:");

        expiredPoliciesCount.setFont(new java.awt.Font("Corbel", 1, 36)); // NOI18N
        expiredPoliciesCount.setForeground(new java.awt.Color(18, 38, 63));
        expiredPoliciesCount.setText("0");

        javax.swing.GroupLayout expiredPanelLayout = new javax.swing.GroupLayout(expiredPanel);
        expiredPanel.setLayout(expiredPanelLayout);
        expiredPanelLayout.setHorizontalGroup(
            expiredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(expiredPanelLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(expiredIcon)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(expiredpoliciesLabel)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(expiredPoliciesCount)
                .addContainerGap(88, Short.MAX_VALUE))
        );
        expiredPanelLayout.setVerticalGroup(
            expiredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(expiredPanelLayout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(expiredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(expiredPanelLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(expiredpoliciesLabel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(expiredPoliciesCount))
                    .addGroup(expiredPanelLayout.createSequentialGroup()
                        .addComponent(expiredIcon)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );

        policiesTable.setAutoCreateRowSorter(true);
        policiesTable.setForeground(new java.awt.Color(45, 55, 72));
        policiesTable.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null},
                {null, null, null, null, null, null, null, null, null}
            },
            new String [] {
                "Policy ID", "Policy Number", "Customer", "Policy Type", "Coverage Amount (M)", "Annual Premium (M)", "Start Date", "End Date", "Status"
            }
        ) {
            Class[] types = new Class [] {
                java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.String.class, java.lang.Float.class, java.lang.Float.class, java.lang.Object.class, java.lang.Object.class, java.lang.String.class
            };

            public Class getColumnClass(int columnIndex) {
                return types [columnIndex];
            }
        });
        policiesTable.setGridColor(new java.awt.Color(230, 234, 240));
        policiesTable.setPreferredSize(new java.awt.Dimension(1080, 224));
        policiesTable.setRowHeight(28);
        policiesTable.setSelectionBackground(new java.awt.Color(218, 238, 235));
        policiesTable.setSelectionForeground(new java.awt.Color(22, 45, 74));
        policiesTable.setShowHorizontalLines(true);
        policiesTable.setShowVerticalLines(true);
        policiesScrollPane.setViewportView(policiesTable);

        closeButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        closeButton.setForeground(new java.awt.Color(22, 45, 74));
        closeButton.setText("CLOSE");
        closeButton.addActionListener(this::closeButtonActionPerformed);

        createPolicyButton.setBackground(new java.awt.Color(204, 204, 255));
        createPolicyButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        createPolicyButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        createPolicyButton.setForeground(new java.awt.Color(22, 45, 72));
        createPolicyButton.setLabel("Create Policy");
        createPolicyButton.setPreferredSize(new java.awt.Dimension(100, 34));
        createPolicyButton.addActionListener(this::createPolicyButtonActionPerformed);

        removePolicyButton.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        removePolicyButton.setForeground(new java.awt.Color(22, 45, 72));
        removePolicyButton.setText("Remove Policy");
        removePolicyButton.setPreferredSize(new java.awt.Dimension(108, 34));
        removePolicyButton.addActionListener(this::removePolicyButtonActionPerformed);

        refreshButton1.setBackground(new java.awt.Color(0, 150, 136));
        refreshButton1.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        refreshButton1.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        refreshButton1.setForeground(new java.awt.Color(255, 255, 255));
        refreshButton1.setLabel("Refresh");
        refreshButton1.setPreferredSize(new java.awt.Dimension(100, 34));
        refreshButton1.addActionListener(this::refreshButton1ActionPerformed);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(accentPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 14, Short.MAX_VALUE))
            .addComponent(headerPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(subheaderPanel, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(refreshButton1, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(removePolicyButton, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(createPolicyButton, javax.swing.GroupLayout.PREFERRED_SIZE, 98, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(closeButton)
                        .addGap(33, 33, 33))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(policiesScrollPane, javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(totalPoliciesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(51, 51, 51)
                                .addComponent(activePanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(expiredPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addContainerGap())))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(headerPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, 0)
                .addComponent(accentPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(subheaderPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(removePolicyButton, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(createPolicyButton, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(refreshButton1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addComponent(totalPoliciesPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(activePanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(expiredPanel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(27, 27, 27)
                .addComponent(policiesScrollPane, javax.swing.GroupLayout.PREFERRED_SIZE, 255, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(closeButton)
                .addContainerGap(22, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void statusComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_statusComboBoxActionPerformed
        // TODO add your handling code here:
        applyPolicyFilters();
    }//GEN-LAST:event_statusComboBoxActionPerformed

    private void closeButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_closeButtonActionPerformed
        // TODO add your handling code here:
        dispose();
    }//GEN-LAST:event_closeButtonActionPerformed

    private void policyTypeComboBoxActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_policyTypeComboBoxActionPerformed
        // TODO add your handling code here:
        applyPolicyFilters();
    }//GEN-LAST:event_policyTypeComboBoxActionPerformed

    private void createPolicyButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_createPolicyButtonActionPerformed
        // TODO add your handling code here:
        if (currentUserID <= 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "No valid logged-in user was found.",
                    "Session Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        CreatePolicyFrame policyFrame = new CreatePolicyFrame(currentUserID);
        policyFrame.setLocationRelativeTo(this);
        policyFrame.setVisible(true);


    }//GEN-LAST:event_createPolicyButtonActionPerformed

    private void refreshButton1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_refreshButton1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_refreshButton1ActionPerformed

    private void removePolicyButtonActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_removePolicyButtonActionPerformed
        // TODO add your handling code here:
                removeSelectedPolicy();

    }//GEN-LAST:event_removePolicyButtonActionPerformed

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
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new ViewPoliciesFrame(1).setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private java.awt.Panel accentPanel;
    private javax.swing.JLabel activeIcon;
    private java.awt.Panel activePanel;
    private javax.swing.JLabel activePoliciesLabel;
    private javax.swing.JLabel activePolicyCount;
    private javax.swing.JButton closeButton;
    private java.awt.Button createPolicyButton;
    private javax.swing.JLabel expiredIcon;
    private java.awt.Panel expiredPanel;
    private javax.swing.JLabel expiredPoliciesCount;
    private javax.swing.JLabel expiredpoliciesLabel;
    private java.awt.Panel headerPanel;
    private javax.swing.JScrollPane policiesScrollPane;
    private javax.swing.JTable policiesTable;
    private javax.swing.JComboBox<String> policyTypeComboBox;
    private javax.swing.JLabel policyTypeLabel;
    private java.awt.Button refreshButton1;
    private javax.swing.JButton removePolicyButton;
    private javax.swing.JComboBox<String> statusComboBox;
    private javax.swing.JLabel statusLabel;
    private java.awt.Panel subheaderPanel;
    private javax.swing.JLabel subtitleLabel;
    private javax.swing.JLabel titleLabel;
    private javax.swing.JLabel totalPoliciesCount;
    private javax.swing.JLabel totalPoliciesIcon;
    private javax.swing.JLabel totalPoliciesLabel;
    private java.awt.Panel totalPoliciesPanel;
    // End of variables declaration//GEN-END:variables
}
