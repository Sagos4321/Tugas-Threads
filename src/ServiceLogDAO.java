import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ServiceLogDAO {
    private static final String URL =
        "jdbc:mysql://localhost:3306/latihan_jdbc?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = ""; // sesuaikan dengan MySQL kamu

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    // CREATE dengan transaksi eksplisit
    public boolean insertLogWithTransaction(ServiceLog log) throws SQLException {
        String sqlInsert = "INSERT INTO service_logs (device_name, status, estimated_cost) VALUES (?, ?, ?)";
        String sqlCheck  = "SELECT COUNT(*) AS total FROM service_logs WHERE device_name = ? AND status = 'OPEN'";

        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false); // mulai transaksi

            // Contoh aturan bisnis dalam transaksi: cegah duplikasi tiket OPEN untuk perangkat yang sama
            if ("OPEN".equalsIgnoreCase(log.getStatus())) {
                try (PreparedStatement psCheck = conn.prepareStatement(sqlCheck)) {
                    psCheck.setString(1, log.getDeviceName());
                    try (ResultSet rs = psCheck.executeQuery()) {
                        if (rs.next() && rs.getInt("total") > 0) {
                            conn.rollback();
                            return false;
                        }
                    }
                }
            }

            try (PreparedStatement psInsert = conn.prepareStatement(sqlInsert)) {
                psInsert.setString(1, log.getDeviceName());
                psInsert.setString(2, log.getStatus());
                psInsert.setInt(3, log.getEstimatedCost());
                psInsert.executeUpdate();
            }

            conn.commit(); // simpan perubahan jika semua sukses
            return true;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback(); // batalkan perubahan jika terjadi error
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException closeEx) {
                    closeEx.printStackTrace();
                }
            }
        }
    }

    // READ menggunakan PreparedStatement dan ResultSet
    public List<ServiceLog> findAll() throws SQLException {
        String sql = "SELECT id, device_name, status, estimated_cost FROM service_logs ORDER BY id DESC";
        List<ServiceLog> list = new ArrayList<>();

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(new ServiceLog(
                    rs.getInt("id"),
                    rs.getString("device_name"),
                    rs.getString("status"),
                    rs.getInt("estimated_cost")
                ));
            }
        }
        return list;
    }

    // UPDATE status dan biaya berdasarkan id
    public int updateLog(int id, String newStatus, int newCost) throws SQLException {
        String sql = "UPDATE service_logs SET status = ?, estimated_cost = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, newCost);
            ps.setInt(3, id);
            return ps.executeUpdate();
        }
    }

    // DELETE berdasarkan id
    public int deleteById(int id) throws SQLException {
        String sql = "DELETE FROM service_logs WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}