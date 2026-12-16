import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final String DB_URL = "jdbc:sqlite:gym_management.db";
    private static Connection connection;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                connectDatabase();
                initializeDatabase();
                App app = new App();
                app.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,
                        "Startup error: " + e.getMessage(),
                        "Database Error",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void connectDatabase() throws SQLException {
        connection = DriverManager.getConnection(DB_URL);
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
    }

    private static void initializeDatabase() throws SQLException {
        String createMembers = "CREATE TABLE IF NOT EXISTS members ("
                + "member_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "full_name TEXT NOT NULL, "
                + "phone TEXT, "
                + "membership_plan TEXT, "
                + "trainer TEXT, "
                + "status TEXT NOT NULL DEFAULT 'Active', "
                + "join_date TEXT DEFAULT CURRENT_DATE);";

        String createPayments = "CREATE TABLE IF NOT EXISTS payments ("
                + "payment_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "member_id INTEGER NOT NULL, "
                + "plan_name TEXT NOT NULL, "
                + "amount TEXT NOT NULL, "
                + "payment_method TEXT, "
                + "status TEXT NOT NULL DEFAULT 'Paid', "
                + "payment_date TEXT DEFAULT CURRENT_DATE, "
                + "FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE);";

        String createWorkoutLogs = "CREATE TABLE IF NOT EXISTS workout_logs ("
                + "log_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "member_id INTEGER NOT NULL, "
                + "workout_type TEXT NOT NULL, "
                + "notes TEXT, "
                + "log_date TEXT DEFAULT CURRENT_DATE, "
                + "FOREIGN KEY (member_id) REFERENCES members(member_id) ON DELETE CASCADE);";

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createMembers);
            stmt.execute(createPayments);
            stmt.execute(createWorkoutLogs);
        }
    }

    private static class MemberOption {
        private final int id;
        private final String fullName;

        public MemberOption(int id, String fullName) {
            this.id = id;
            this.fullName = fullName;
        }

        public int getId() {
            return id;
        }

        @Override
        public String toString() {
            return id + " - " + fullName;
        }
    }

    private static class App extends JFrame {
        private final Color bgDark = new Color(15, 23, 42);
        private final Color cardDark = new Color(22, 34, 53);
        private final Color accentGreen = new Color(16, 185, 129);
        private final Color textLight = new Color(241, 245, 249);
        private final Color textMuted = new Color(148, 163, 184);

        private JLabel membersCountLabel;
        private JLabel paymentsCountLabel;
        private JLabel logsCountLabel;

        private DefaultTableModel membersModel;
        private DefaultTableModel paymentsModel;
        private DefaultTableModel logsModel;

        private JTable membersTable;
        private JTable paymentsTable;
        private JTable logsTable;

        public App() {
            setTitle("IronCore | Gym Management System");
            setSize(1150, 700);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setLocationRelativeTo(null);
            getContentPane().setBackground(bgDark);
            setLayout(new BorderLayout());

            add(createHeaderPanel(), BorderLayout.NORTH);

            JTabbedPane tabbedPane = new JTabbedPane();
            tabbedPane.setBackground(bgDark);
            tabbedPane.setForeground(textLight);

            tabbedPane.addTab("Overview", createOverviewPanel());
            tabbedPane.addTab("Members", createCrudPanel("members",
                    new String[]{"member_id", "full_name", "phone", "membership_plan", "trainer", "status", "join_date"}));
            tabbedPane.addTab("Payments", createCrudPanel("payments",
                    new String[]{"payment_id", "member_id", "plan_name", "amount", "payment_method", "status", "payment_date"}));
            tabbedPane.addTab("Workout Logs", createCrudPanel("workout_logs",
                    new String[]{"log_id", "member_id", "workout_type", "notes", "log_date"}));

            tabbedPane.addChangeListener(e -> {
                refreshDashboard();
                loadTableData("members", membersModel, null);
                loadTableData("payments", paymentsModel, null);
                loadTableData("workout_logs", logsModel, null);
            });

            add(tabbedPane, BorderLayout.CENTER);
            refreshDashboard();
            loadTableData("members", membersModel, null);
            loadTableData("payments", paymentsModel, null);
            loadTableData("workout_logs", logsModel, null);
        }

        private JPanel createHeaderPanel() {
            JPanel header = new JPanel();
            header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
            header.setBackground(bgDark);
            header.setBorder(new EmptyBorder(16, 20, 12, 20));

            JLabel title = new JLabel("IRONCORE  /  GYM MANAGEMENT SYSTEM");
            title.setFont(new Font("SansSerif", Font.BOLD, 24));
            title.setForeground(accentGreen);

            JLabel subtitle = new JLabel("Member directory, fee payments and workout activity tracking");
            subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
            subtitle.setForeground(textMuted);

            header.add(title);
            header.add(Box.createVerticalStrut(4));
            header.add(subtitle);
            return header;
        }

        private JPanel createOverviewPanel() {
            JPanel panel = new JPanel(new GridLayout(1, 3, 20, 20));
            panel.setBackground(bgDark);
            panel.setBorder(new EmptyBorder(25, 25, 25, 25));

            membersCountLabel = new JLabel("0");
            paymentsCountLabel = new JLabel("0");
            logsCountLabel = new JLabel("0");

            panel.add(createStatCard("TOTAL MEMBERS", membersCountLabel));
            panel.add(createStatCard("PAYMENTS", paymentsCountLabel));
            panel.add(createStatCard("WORKOUT LOGS", logsCountLabel));
            return panel;
        }

        private JPanel createStatCard(String heading, JLabel countLabel) {
            JPanel card = new JPanel(new BorderLayout());
            card.setBackground(cardDark);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(51, 65, 85), 1),
                    new EmptyBorder(30, 25, 30, 25)));

            JLabel title = new JLabel(heading);
            title.setFont(new Font("SansSerif", Font.BOLD, 15));
            title.setForeground(textMuted);

            countLabel.setFont(new Font("SansSerif", Font.BOLD, 46));
            countLabel.setForeground(accentGreen);

            card.add(title, BorderLayout.NORTH);
            card.add(countLabel, BorderLayout.SOUTH);
            return card;
        }

        private JPanel createCrudPanel(String tableName, String[] columns) {
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBackground(bgDark);
            panel.setBorder(new EmptyBorder(12, 12, 12, 12));

            DefaultTableModel model = new DefaultTableModel(columns, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            JTable table = new JTable(model);
            table.setAutoCreateRowSorter(true);
            table.setRowHeight(28);
            table.setBackground(cardDark);
            table.setForeground(textLight);
            table.setSelectionBackground(new Color(17, 94, 89));
            table.setSelectionForeground(Color.WHITE);
            table.getTableHeader().setBackground(new Color(30, 41, 59));
            table.getTableHeader().setForeground(accentGreen);
            table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));

            table.addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int row = table.rowAtPoint(e.getPoint());
                    int col = table.columnAtPoint(e.getPoint());
                    if (row > -1 && col > -1) {
                        Object val = table.getValueAt(row, col);
                        table.setToolTipText(val == null ? null : val.toString());
                    }
                }
            });

            if (tableName.equals("members")) {
                membersModel = model;
                membersTable = table;
            } else if (tableName.equals("payments")) {
                paymentsModel = model;
                paymentsTable = table;
            } else {
                logsModel = model;
                logsTable = table;
            }

            JScrollPane scrollPane = new JScrollPane(table);
            scrollPane.getViewport().setBackground(cardDark);
            panel.add(scrollPane, BorderLayout.CENTER);

            JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
            buttonBar.setBackground(bgDark);

            JButton addBtn = createStyledButton("+ Add", true);
            JButton editBtn = createStyledButton("Edit selected", false);
            JButton deleteBtn = createStyledButton("Delete selected", false);
            JButton refreshBtn = createStyledButton("Refresh", false);
            JButton searchBtn = createStyledButton("Search", false);

            addBtn.addActionListener(e -> showRecordDialog(tableName, null));
            editBtn.addActionListener(e -> editSelectedRecord(tableName, table));
            deleteBtn.addActionListener(e -> deleteSelectedRecord(tableName, table));
            refreshBtn.addActionListener(e -> {
                loadTableData(tableName, model, null);
                refreshDashboard();
            });
            searchBtn.addActionListener(e -> {
                String keyword = JOptionPane.showInputDialog(this, "Enter search keyword:");
                if (keyword != null) {
                    loadTableData(tableName, model, keyword.trim());
                }
            });

            buttonBar.add(addBtn);
            buttonBar.add(editBtn);
            buttonBar.add(deleteBtn);
            buttonBar.add(refreshBtn);
            buttonBar.add(searchBtn);

            panel.add(buttonBar, BorderLayout.SOUTH);
            return panel;
        }

        private JButton createStyledButton(String text, boolean primary) {
            JButton btn = new JButton(text);
            btn.setFocusPainted(false);
            btn.setBackground(primary ? accentGreen : new Color(30, 41, 59));
            btn.setForeground(primary ? bgDark : textLight);
            btn.setFont(new Font("SansSerif", Font.BOLD, 13));
            return btn;
        }

        private void refreshDashboard() {
            membersCountLabel.setText(String.valueOf(getRowCount("members")));
            paymentsCountLabel.setText(String.valueOf(getRowCount("payments")));
            logsCountLabel.setText(String.valueOf(getRowCount("workout_logs")));
        }

        private int getRowCount(String tableName) {
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            } catch (SQLException e) {
                showError("Failed to count rows: " + e.getMessage());
            }
            return 0;
        }

        private void loadTableData(String tableName, DefaultTableModel model, String keyword) {
            if (model == null) return;
            model.setRowCount(0);
            int colCount = model.getColumnCount();

            try {
                ResultSet rs;
                PreparedStatement ps = null;
                Statement stmt = null;

                if (keyword == null || keyword.isEmpty()) {
                    stmt = connection.createStatement();
                    rs = stmt.executeQuery("SELECT * FROM " + tableName + " ORDER BY 1 DESC");
                } else {
                    StringBuilder sql = new StringBuilder("SELECT * FROM " + tableName + " WHERE ");
                    for (int i = 1; i < colCount; i++) {
                        if (i > 1) sql.append(" OR ");
                        sql.append(model.getColumnName(i)).append(" LIKE ?");
                    }
                    sql.append(" ORDER BY 1 DESC");
                    ps = connection.prepareStatement(sql.toString());
                    String pattern = "%" + keyword + "%";
                    for (int i = 1; i < colCount; i++) {
                        ps.setString(i, pattern);
                    }
                    rs = ps.executeQuery();
                }

                while (rs.next()) {
                    Object[] row = new Object[colCount];
                    for (int i = 0; i < colCount; i++) {
                        row[i] = rs.getObject(i + 1);
                    }
                    model.addRow(row);
                }

                rs.close();
                if (ps != null) ps.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                showError("Failed to load " + tableName + ": " + e.getMessage());
            }
        }

        private List<MemberOption> fetchMembers() {
            List<MemberOption> list = new ArrayList<>();
            try (Statement stmt = connection.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT member_id, full_name FROM members ORDER BY full_name")) {
                while (rs.next()) {
                    list.add(new MemberOption(rs.getInt("member_id"), rs.getString("full_name")));
                }
            } catch (SQLException e) {
                showError("Failed to load members: " + e.getMessage());
            }
            return list;
        }

        private void editSelectedRecord(String tableName, JTable table) {
            int viewRow = table.getSelectedRow();
            if (viewRow == -1) {
                JOptionPane.showMessageDialog(this, "Please select a row to edit.");
                return;
            }
            int modelRow = table.convertRowIndexToModel(viewRow);
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            Object[] existing = new Object[model.getColumnCount()];
            for (int i = 0; i < existing.length; i++) {
                existing[i] = model.getValueAt(modelRow, i);
            }
            showRecordDialog(tableName, existing);
        }

        private void deleteSelectedRecord(String tableName, JTable table) {
            int viewRow = table.getSelectedRow();
            if (viewRow == -1) {
                JOptionPane.showMessageDialog(this, "Please select a row to delete.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete the selected record?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            int modelRow = table.convertRowIndexToModel(viewRow);
            DefaultTableModel model = (DefaultTableModel) table.getModel();
            int id = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
            String pkCol = model.getColumnName(0);

            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM " + tableName + " WHERE " + pkCol + " = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
                refreshAll();
            } catch (SQLException e) {
                showError("Delete failed: " + e.getMessage());
            }
        }

        private void showRecordDialog(String tableName, Object[] existing) {
            boolean isEdit = (existing != null);
            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 5, 5, 5);
            gbc.fill = GridBagConstraints.HORIZONTAL;

            String today = LocalDate.now().toString();

            if (tableName.equals("members")) {
                JTextField nameField = new JTextField(isEdit ? str(existing[1]) : "", 18);
                JTextField phoneField = new JTextField(isEdit ? str(existing[2]) : "", 18);
                JComboBox<String> planBox = new JComboBox<>(new String[]{
                        "Monthly", "Quarterly", "Half-Yearly", "Annual", "Personal Training"});
                JTextField trainerField = new JTextField(isEdit ? str(existing[4]) : "", 18);
                JComboBox<String> statusBox = new JComboBox<>(new String[]{
                        "Active", "Inactive", "Expired", "Frozen"});
                JTextField dateField = new JTextField(isEdit ? str(existing[6]) : today, 18);

                if (isEdit) {
                    planBox.setSelectedItem(str(existing[3]));
                    statusBox.setSelectedItem(str(existing[5]));
                }

                addFormRow(form, gbc, 0, "Full Name:", nameField);
                addFormRow(form, gbc, 1, "Phone:", phoneField);
                addFormRow(form, gbc, 2, "Membership Plan:", planBox);
                addFormRow(form, gbc, 3, "Trainer:", trainerField);
                addFormRow(form, gbc, 4, "Status:", statusBox);
                addFormRow(form, gbc, 5, "Join Date (YYYY-MM-DD):", dateField);

                int result = JOptionPane.showConfirmDialog(this, form,
                        isEdit ? "Edit Member" : "Add Member",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

                if (result == JOptionPane.OK_OPTION) {
                    if (nameField.getText().trim().isEmpty()) {
                        showError("Full name is required.");
                        return;
                    }
                    saveMember(isEdit ? Integer.parseInt(str(existing[0])) : null,
                            nameField.getText().trim(), phoneField.getText().trim(),
                            planBox.getSelectedItem().toString(), trainerField.getText().trim(),
                            statusBox.getSelectedItem().toString(), dateField.getText().trim());
                }
            } else if (tableName.equals("payments")) {
                List<MemberOption> members = fetchMembers();
                if (members.isEmpty()) {
                    showError("Please add at least one member before recording a payment.");
                    return;
                }
                JComboBox<MemberOption> memberBox = new JComboBox<>(members.toArray(new MemberOption[0]));
                JComboBox<String> planBox = new JComboBox<>(new String[]{
                        "Monthly", "Quarterly", "Half-Yearly", "Annual", "Personal Training"});
                JTextField amountField = new JTextField(isEdit ? str(existing[3]) : "", 18);
                JComboBox<String> methodBox = new JComboBox<>(new String[]{
                        "UPI", "Cash", "Card", "Bank Transfer"});
                JComboBox<String> statusBox = new JComboBox<>(new String[]{
                        "Paid", "Pending", "Overdue"});
                JTextField dateField = new JTextField(isEdit ? str(existing[6]) : today, 18);

                if (isEdit) {
                    selectMemberById(memberBox, Integer.parseInt(str(existing[1])));
                    planBox.setSelectedItem(str(existing[2]));
                    methodBox.setSelectedItem(str(existing[4]));
                    statusBox.setSelectedItem(str(existing[5]));
                }

                addFormRow(form, gbc, 0, "Member:", memberBox);
                addFormRow(form, gbc, 1, "Plan Name:", planBox);
                addFormRow(form, gbc, 2, "Amount:", amountField);
                addFormRow(form, gbc, 3, "Payment Method:", methodBox);
                addFormRow(form, gbc, 4, "Status:", statusBox);
                addFormRow(form, gbc, 5, "Payment Date (YYYY-MM-DD):", dateField);

                int result = JOptionPane.showConfirmDialog(this, form,
                        isEdit ? "Edit Payment" : "Add Payment",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

                if (result == JOptionPane.OK_OPTION) {
                    if (amountField.getText().trim().isEmpty()) {
                        showError("Payment amount is required.");
                        return;
                    }
                    MemberOption selected = (MemberOption) memberBox.getSelectedItem();
                    savePayment(isEdit ? Integer.parseInt(str(existing[0])) : null,
                            selected.getId(), planBox.getSelectedItem().toString(),
                            amountField.getText().trim(), methodBox.getSelectedItem().toString(),
                            statusBox.getSelectedItem().toString(), dateField.getText().trim());
                }
            } else {
                List<MemberOption> members = fetchMembers();
                if (members.isEmpty()) {
                    showError("Please add at least one member before recording a workout log.");
                    return;
                }
                JComboBox<MemberOption> memberBox = new JComboBox<>(members.toArray(new MemberOption[0]));
                JComboBox<String> typeBox = new JComboBox<>(new String[]{
                        "Strength Training", "Cardio", "HIIT", "CrossFit", "Yoga & Mobility", "Body Assessment"});
                JTextField notesField = new JTextField(isEdit ? str(existing[3]) : "", 18);
                JTextField dateField = new JTextField(isEdit ? str(existing[4]) : today, 18);

                if (isEdit) {
                    selectMemberById(memberBox, Integer.parseInt(str(existing[1])));
                    typeBox.setSelectedItem(str(existing[2]));
                }

                addFormRow(form, gbc, 0, "Member:", memberBox);
                addFormRow(form, gbc, 1, "Workout Type:", typeBox);
                addFormRow(form, gbc, 2, "Notes:", notesField);
                addFormRow(form, gbc, 3, "Log Date (YYYY-MM-DD):", dateField);

                int result = JOptionPane.showConfirmDialog(this, form,
                        isEdit ? "Edit Workout Log" : "Add Workout Log",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

                if (result == JOptionPane.OK_OPTION) {
                    MemberOption selected = (MemberOption) memberBox.getSelectedItem();
                    saveWorkoutLog(isEdit ? Integer.parseInt(str(existing[0])) : null,
                            selected.getId(), typeBox.getSelectedItem().toString(),
                            notesField.getText().trim(), dateField.getText().trim());
                }
            }
        }

        private void saveMember(Integer id, String name, String phone, String plan,
                                String trainer, String status, String date) {
            String sql = (id == null)
                    ? "INSERT INTO members (full_name, phone, membership_plan, trainer, status, join_date) VALUES (?, ?, ?, ?, ?, ?)"
                    : "UPDATE members SET full_name = ?, phone = ?, membership_plan = ?, trainer = ?, status = ?, join_date = ? WHERE member_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, plan);
                ps.setString(4, trainer);
                ps.setString(5, status);
                ps.setString(6, date.isEmpty() ? LocalDate.now().toString() : date);
                if (id != null) ps.setInt(7, id);
                ps.executeUpdate();
                refreshAll();
            } catch (SQLException e) {
                showError("Failed to save member: " + e.getMessage());
            }
        }

        private void savePayment(Integer id, int memberId, String planName, String amount,
                                 String method, String status, String date) {
            String sql = (id == null)
                    ? "INSERT INTO payments (member_id, plan_name, amount, payment_method, status, payment_date) VALUES (?, ?, ?, ?, ?, ?)"
                    : "UPDATE payments SET member_id = ?, plan_name = ?, amount = ?, payment_method = ?, status = ?, payment_date = ? WHERE payment_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, memberId);
                ps.setString(2, planName);
                ps.setString(3, amount);
                ps.setString(4, method);
                ps.setString(5, status);
                ps.setString(6, date.isEmpty() ? LocalDate.now().toString() : date);
                if (id != null) ps.setInt(7, id);
                ps.executeUpdate();
                refreshAll();
            } catch (SQLException e) {
                showError("Failed to save payment: " + e.getMessage());
            }
        }

        private void saveWorkoutLog(Integer id, int memberId, String workoutType,
                                    String notes, String date) {
            String sql = (id == null)
                    ? "INSERT INTO workout_logs (member_id, workout_type, notes, log_date) VALUES (?, ?, ?, ?)"
                    : "UPDATE workout_logs SET member_id = ?, workout_type = ?, notes = ?, log_date = ? WHERE log_id = ?";
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setInt(1, memberId);
                ps.setString(2, workoutType);
                ps.setString(3, notes);
                ps.setString(4, date.isEmpty() ? LocalDate.now().toString() : date);
                if (id != null) ps.setInt(5, id);
                ps.executeUpdate();
                refreshAll();
            } catch (SQLException e) {
                showError("Failed to save workout log: " + e.getMessage());
            }
        }

        private void refreshAll() {
            loadTableData("members", membersModel, null);
            loadTableData("payments", paymentsModel, null);
            loadTableData("workout_logs", logsModel, null);
            refreshDashboard();
        }

        private void selectMemberById(JComboBox<MemberOption> box, int memberId) {
            for (int i = 0; i < box.getItemCount(); i++) {
                if (box.getItemAt(i).getId() == memberId) {
                    box.setSelectedIndex(i);
                    break;
                }
            }
        }

        private void addFormRow(JPanel panel, GridBagConstraints gbc, int row, String label, JComponent field) {
            gbc.gridx = 0;
            gbc.gridy = row;
            panel.add(new JLabel(label), gbc);
            gbc.gridx = 1;
            panel.add(field, gbc);
        }

        private String str(Object o) {
            return o == null ? "" : o.toString();
        }

        private void showError(String message) {
            JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
