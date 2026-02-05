package com.emailagent.persistence;

import com.emailagent.email.model.Email;
import com.emailagent.email.model.EmailCategory;
import com.emailagent.email.model.EmailPriority;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmailRepository {
    private final Connection connection;

    public EmailRepository() {
        this.connection = DatabaseManager.getInstance().getConnection();
    }

    public void save(Email email) {
        String sql = """
            INSERT OR REPLACE INTO emails (id, subject, sender_email, sender_name, body_text,
                                           received_at, is_read, category, priority)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, email.getId());
            stmt.setString(2, email.getSubject());
            stmt.setString(3, email.getSenderEmail());
            stmt.setString(4, email.getSenderName());
            stmt.setString(5, email.getBodyText());
            stmt.setString(6, email.getReceivedAt().toString());
            stmt.setBoolean(7, email.isRead());
            stmt.setString(8, email.getCategory() != null ? email.getCategory().name() : null);
            stmt.setString(9, email.getPriority().name());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save email", e);
        }
    }

    public void saveAll(List<Email> emails) {
        for (Email email : emails) {
            save(email);
        }
    }

    public Optional<Email> findById(String id) {
        String sql = "SELECT * FROM emails WHERE id = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return Optional.of(mapRowToEmail(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find email by id", e);
        }
    }

    public List<Email> findAll() {
        return findWithFilters(null, null, null);
    }

    public List<Email> findWithFilters(EmailCategory category, EmailPriority priority, Boolean unreadOnly) {
        StringBuilder sql = new StringBuilder("SELECT * FROM emails WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (category != null) {
            sql.append(" AND category = ?");
            params.add(category.name());
        }
        if (priority != null) {
            sql.append(" AND priority = ?");
            params.add(priority.name());
        }
        if (unreadOnly != null && unreadOnly) {
            sql.append(" AND is_read = FALSE");
        }

        sql.append(" ORDER BY received_at DESC");

        try (PreparedStatement stmt = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }

            ResultSet rs = stmt.executeQuery();
            List<Email> emails = new ArrayList<>();
            while (rs.next()) {
                emails.add(mapRowToEmail(rs));
            }
            return emails;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find emails", e);
        }
    }

    public List<Email> search(String query) {
        String sql = """
            SELECT * FROM emails
            WHERE subject LIKE ? OR body_text LIKE ? OR sender_email LIKE ? OR sender_name LIKE ?
            ORDER BY received_at DESC
            """;

        String searchPattern = "%" + query + "%";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);
            stmt.setString(4, searchPattern);

            ResultSet rs = stmt.executeQuery();
            List<Email> emails = new ArrayList<>();
            while (rs.next()) {
                emails.add(mapRowToEmail(rs));
            }
            return emails;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to search emails", e);
        }
    }

    public void updateCategory(String id, EmailCategory category) {
        String sql = "UPDATE emails SET category = ? WHERE id = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, category.name());
            stmt.setString(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update email category", e);
        }
    }

    public void updatePriority(String id, EmailPriority priority) {
        String sql = "UPDATE emails SET priority = ? WHERE id = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, priority.name());
            stmt.setString(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update email priority", e);
        }
    }

    public void markAsRead(String id) {
        String sql = "UPDATE emails SET is_read = TRUE WHERE id = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to mark email as read", e);
        }
    }

    public int countByCategory(EmailCategory category) {
        String sql = "SELECT COUNT(*) FROM emails WHERE category = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, category.name());
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count emails by category", e);
        }
    }

    public int countUnread() {
        String sql = "SELECT COUNT(*) FROM emails WHERE is_read = FALSE";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to count unread emails", e);
        }
    }

    public List<Email> findRecent(int limit) {
        String sql = "SELECT * FROM emails ORDER BY received_at DESC LIMIT ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            List<Email> emails = new ArrayList<>();
            while (rs.next()) {
                emails.add(mapRowToEmail(rs));
            }
            return emails;
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find recent emails", e);
        }
    }

    private Email mapRowToEmail(ResultSet rs) throws SQLException {
        Email email = new Email();
        email.setId(rs.getString("id"));
        email.setSubject(rs.getString("subject"));
        email.setSenderEmail(rs.getString("sender_email"));
        email.setSenderName(rs.getString("sender_name"));
        email.setBodyText(rs.getString("body_text"));
        email.setReceivedAt(LocalDateTime.parse(rs.getString("received_at")));
        email.setRead(rs.getBoolean("is_read"));

        String category = rs.getString("category");
        if (category != null) {
            email.setCategory(EmailCategory.valueOf(category));
        }

        String priority = rs.getString("priority");
        if (priority != null) {
            email.setPriority(EmailPriority.valueOf(priority));
        }

        return email;
    }
}
