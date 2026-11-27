import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

public class ServiceLogFrame extends JFrame {
    private final ServiceLogDAO dao = new ServiceLogDAO();

    private final JTextField txtDevice = new JTextField(15);
    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"OPEN", "DONE"});
    private final JTextField txtCost = new JTextField(8);
    private final JButton btnSave = new JButton("Simpan");
    private final JButton btnRefresh = new JButton("Refresh");
    private final JButton btnDelete = new JButton("Hapus Terpilih");
    private final JLabel lblStatus = new JLabel("Ready");

    private final DefaultTableModel tableModel = new DefaultTableModel(
        new Object[]{"ID", "Device", "Status", "Biaya"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public ServiceLogFrame() {
        super("Latihan Thread + JDBC");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(580, 360);
        setLocationRelativeTo(null);

        JPanel formPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        formPanel.add(new JLabel("Perangkat:"));
        formPanel.add(txtDevice);
        formPanel.add(new JLabel("Status:"));
        formPanel.add(cmbStatus);
        formPanel.add(new JLabel("Biaya:"));
        formPanel.add(txtCost);
        formPanel.add(btnSave);

        table.getTableHeader().setReorderingAllowed(false);
        JScrollPane scrollPane = new JScrollPane(table);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottomPanel.add(btnRefresh);
        bottomPanel.add(btnDelete);
        bottomPanel.add(lblStatus);

        add(formPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        btnSave.addActionListener(e -> handleSave());
        btnRefresh.addActionListener(e -> loadLogsAsync());
        btnDelete.addActionListener(e -> handleDelete());

        loadLogsAsync();
    }

    private void handleSave() {
        String device = txtDevice.getText().trim();
        String status = (String) cmbStatus.getSelectedItem();
        String costText = txtCost.getText().trim();

        if (device.isEmpty() || costText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Perangkat dan biaya wajib diisi.");
            return;
        }

        int cost;
        try {
            cost = Integer.parseInt(costText);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Biaya harus berupa angka.");
            return;
        }

        // 1. Update UI langsung di EDT sebelum mulai worker thread
        btnSave.setEnabled(false);
        btnRefresh.setEnabled(false);
        lblStatus.setText("Saving…");

        // 2. Operasi DB berjalan di thread terpisah
        new Thread(() -> {
            try {
                boolean inserted = dao.insertLogWithTransaction(new ServiceLog(device, status, cost));
                List<ServiceLog> latestData = inserted ? dao.findAll() : null;

                // 3. Kembali ke EDT untuk update UI
                SwingUtilities.invokeLater(() -> {
                    if (inserted) {
                        refreshTable(latestData);
                        txtDevice.setText("");
                        txtCost.setText("");
                        lblStatus.setText("Tersimpan.");
                    } else {
                        lblStatus.setText("Dibatalkan (rollback): perangkat masih OPEN.");
                    }
                    btnSave.setEnabled(true);
                    btnRefresh.setEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("Gagal menyimpan.");
                    btnSave.setEnabled(true);
                    btnRefresh.setEnabled(true);
                    JOptionPane.showMessageDialog(this, "Error DB: " + ex.getMessage());
                });
            }
        }, "db-save-thread").start();
    }

    private void loadLogsAsync() {
        btnRefresh.setEnabled(false);
        lblStatus.setText("Loading…");

        new Thread(() -> {
            try {
                List<ServiceLog> rows = dao.findAll();
                SwingUtilities.invokeLater(() -> {
                    refreshTable(rows);
                    lblStatus.setText("Ready (" + rows.size() + " data)");
                    btnRefresh.setEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("Gagal memuat data.");
                    btnRefresh.setEnabled(true);
                    JOptionPane.showMessageDialog(this, "Error DB: " + ex.getMessage());
                });
            }
        }, "db-load-thread").start();
    }

    private void handleDelete() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Pilih baris terlebih dahulu.");
            return;
        }

        int id = (int) tableModel.getValueAt(selectedRow, 0);
        btnDelete.setEnabled(false);
        lblStatus.setText("Deleting…");

        new Thread(() -> {
            try {
                dao.deleteById(id);
                List<ServiceLog> rows = dao.findAll();
                SwingUtilities.invokeLater(() -> {
                    refreshTable(rows);
                    lblStatus.setText("Data ID " + id + " dihapus.");
                    btnDelete.setEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("Gagal menghapus.");
                    btnDelete.setEnabled(true);
                    JOptionPane.showMessageDialog(this, "Error DB: " + ex.getMessage());
                });
            }
        }, "db-delete-thread").start();
    }

    private void refreshTable(List<ServiceLog> logs) {
        tableModel.setRowCount(0);
        for (ServiceLog log : logs) {
            tableModel.addRow(new Object[]{
                log.getId(),
                log.getDeviceName(),
                log.getStatus(),
                log.getEstimatedCost()
            });
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServiceLogFrame().setVisible(true));
    }
}