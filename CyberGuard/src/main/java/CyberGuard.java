import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class CyberGuard extends JFrame {
    // Данни за курсовия проект.
    private static final String AUTHOR = "Кристиян Терзиев";
    private static final String FACULTY_NUMBER = "24180245";
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Инцидент", "Категория", "Приоритет", "Статус"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel status = new JLabel("Няма връзка с базата данни.");
    private String url, username, password;

    public CyberGuard() {
        super("CyberGuard – Система за управление на киберинциденти");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 520);
        setMinimumSize(new Dimension(690, 400));
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        setContentPane(root);
        JPanel header = new JPanel(new BorderLayout(0, 5));
        JLabel title = new JLabel("CyberGuard – Система за управление на киберинциденти");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        header.add(title, BorderLayout.NORTH);
        header.add(new JLabel("Автор: " + AUTHOR + " | ФН: " + FACULTY_NUMBER), BorderLayout.SOUTH);
        root.add(header, BorderLayout.NORTH);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(26);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(1).setPreferredWidth(230);
        root.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(5, 5));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        button(buttons, "Свързване", this::connect);
        button(buttons, "Покажи / Обнови", this::refresh);
        button(buttons, "Добави", () -> change(false));
        button(buttons, "Редактирай", () -> change(true));
        button(buttons, "Изтрий", this::delete);
        button(buttons, "За проекта", () -> JOptionPane.showMessageDialog(this,
                "CyberGuard – Система за управление на киберинциденти\nАвтор: " + AUTHOR +
                "\nФакултетен номер: " + FACULTY_NUMBER, "За проекта", JOptionPane.INFORMATION_MESSAGE));
        footer.add(buttons, BorderLayout.NORTH);
        footer.add(status, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);
    }

    private void button(JPanel panel, String label, Runnable action) {
        JButton b = new JButton(label);
        b.addActionListener(e -> action.run());
        panel.add(b);
    }
    private void connect() {
        JTextField server = new JTextField("localhost:1433");
        JTextField user = new JTextField("cyberguard_app");
        JPasswordField pass = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("SQL Server (host:port):")); form.add(server);
        form.add(new JLabel("Потребител:")); form.add(user);
        form.add(new JLabel("Парола:")); form.add(pass);
        if (JOptionPane.showConfirmDialog(this, form, "Връзка с SQL Server",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String candidate = "jdbc:sqlserver://" + server.getText().trim()
                + ";databaseName=CyberGuardDB;encrypt=true;trustServerCertificate=true;loginTimeout=5;";
        String newUser = user.getText().trim();
        String newPassword = new String(pass.getPassword());
        try (Connection c = DriverManager.getConnection(candidate, newUser, newPassword)) {
            url = candidate; username = newUser; password = newPassword;
            refresh();
        } catch (SQLException ex) { error(ex); }
    }
    private Connection db() throws SQLException {
        if (url == null) throw new SQLException("Първо натиснете Свързване.");
        return DriverManager.getConnection(url, username, password);
    }
    private void refresh() {
        try (Connection c = db(); PreparedStatement ps = c.prepareStatement(
                "SELECT IncidentID, Title, Category, Severity, Status FROM dbo.Incidents ORDER BY IncidentID");
             ResultSet rs = ps.executeQuery()) {
            model.setRowCount(0);
            while (rs.next()) model.addRow(new Object[]{rs.getInt(1), rs.getString(2),
                    rs.getString(3), rs.getString(4), rs.getString(5)});
            status.setText("Свързано | Брой инциденти: " + model.getRowCount());
        } catch (SQLException ex) { error(ex); }
    }
    private int selectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Изберете запис от таблицата."); return -1; }
        return table.convertRowIndexToModel(row);
    }
    private void change(boolean edit) {
        if (url == null) { JOptionPane.showMessageDialog(this, "Първо се свържете с базата."); return; }
        int row = edit ? selectedRow() : -1;
        if (edit && row < 0) return;
        JTextField title = new JTextField(edit ? model.getValueAt(row, 1).toString() : "", 25);
        JComboBox<String> category = new JComboBox<>(new String[]{"Phishing", "Malware", "DDoS", "Unauthorized access", "Other"});
        JComboBox<String> severity = new JComboBox<>(new String[]{"Low", "Medium", "High", "Critical"});
        JComboBox<String> state = new JComboBox<>(new String[]{"Open", "Investigating", "Resolved"});
        if (edit) { category.setSelectedItem(model.getValueAt(row, 2));
            severity.setSelectedItem(model.getValueAt(row, 3)); state.setSelectedItem(model.getValueAt(row, 4)); }
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Инцидент:")); form.add(title);
        form.add(new JLabel("Категория:")); form.add(category);
        form.add(new JLabel("Приоритет:")); form.add(severity);
        form.add(new JLabel("Статус:")); form.add(state);
        if (JOptionPane.showConfirmDialog(this, form, edit ? "Редактиране" : "Нов инцидент",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        String name = title.getText().trim();
        if (name.isEmpty() || name.length() > 120) {
            JOptionPane.showMessageDialog(this, "Въведете име между 1 и 120 символа."); return;
        }
        String sql = edit ? "UPDATE dbo.Incidents SET Title=?, Category=?, Severity=?, Status=? WHERE IncidentID=?"
                : "INSERT INTO dbo.Incidents (Title, Category, Severity, Status) VALUES (?, ?, ?, ?)";
        try (Connection c = db(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setNString(1, name); ps.setNString(2, (String) category.getSelectedItem());
            ps.setNString(3, (String) severity.getSelectedItem()); ps.setNString(4, (String) state.getSelectedItem());
            if (edit) ps.setInt(5, (Integer) model.getValueAt(row, 0));
            ps.executeUpdate(); refresh();
        } catch (SQLException ex) { error(ex); }
    }
    private void delete() {
        int row = selectedRow(); if (row < 0) return;
        int id = (Integer) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "Да се изтрие ли инцидент #" + id + "?", "Изтриване",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try (Connection c = db(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM dbo.Incidents WHERE IncidentID=?")) {
            ps.setInt(1, id); ps.executeUpdate(); refresh();
        } catch (SQLException ex) { error(ex); }
    }
    private void error(SQLException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Грешка при работа с база данни", JOptionPane.ERROR_MESSAGE);
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { }
            new CyberGuard().setVisible(true);
        });
    }
}
