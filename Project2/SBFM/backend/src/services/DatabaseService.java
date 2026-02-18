package services;

import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;

@Service
public class DatabaseService {

    private final String jdbcUrl = "jdbc:mysql://localhost:3306/sbfm_db";
    private final String dbUser = "root";
    private final String dbPassword = "";

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
    }

    public int executeInsert(String sql, List<Object> params) {
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            stmt.executeUpdate();
            ResultSet keys = stmt.getGeneratedKeys();
            if (keys.next()) {
                return keys.getInt(1);
            }
            return 0;
        } catch (Exception ex) {
            throw new RuntimeException("Insert failed: " + ex.getMessage(), ex);
        }
    }

    public void executeUpdate(String sql, List<Object> params) {
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            stmt.executeUpdate();
        } catch (Exception ex) {
            throw new RuntimeException("Update failed: " + ex.getMessage(), ex);
        }
    }

    public List<Map<String, Object>> query(String sql, List<Object> params) {
        try (Connection conn = connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            ResultSet rs = stmt.executeQuery();
            List<Map<String, Object>> rows = new ArrayList<>();
            ResultSetMetaData meta = rs.getMetaData();
            int colCount = meta.getColumnCount();

            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                for (int i = 1; i <= colCount; i++) {
                    row.put(meta.getColumnLabel(i), rs.getObject(i));
                }
                rows.add(row);
            }
            return rows;
        } catch (Exception ex) {
            throw new RuntimeException("Query failed: " + ex.getMessage(), ex);
        }
    }
}
