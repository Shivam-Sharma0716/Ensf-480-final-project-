// Member 4
package flightres.data;

import flightres.business.entity.PromotionNews;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Promotion persistence, kept separate from the UI and from the monthly publishing policy. */
public final class PromotionDAO {
    private final Connection connection;

    public PromotionDAO(Connection connection) {
        this.connection = connection;
    }

    /** Saves a new monthly promotion. Only one promotion may exist per month. */
    public PromotionNews create(YearMonth month, String title, String message) {
        JdbcSupport.insert(connection, "INSERT INTO promotions(month,title,message) VALUES(?,?,?)",
            month.toString(), title, message);
        return findByMonth(month);
    }

    public PromotionNews findByMonth(YearMonth month) {
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT *, 0 AS is_read FROM promotions WHERE month=?")) {
            statement.setString(1, month.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot load monthly promotion", exception);
        }
    }

    public List<PromotionNews> findAll() {
        try (Statement statement = connection.createStatement();
            ResultSet resultSet = statement.executeQuery("SELECT *, 0 AS is_read FROM promotions ORDER BY month DESC")) {
            List<PromotionNews> results = new ArrayList<>();
            while (resultSet.next()) {
                results.add(map(resultSet));
            }
            return results;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot list promotions", exception);
        }
    }

    public int countDeliveries(int promotionId) {
        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT COUNT(*) FROM promotion_deliveries WHERE promotion_id=?")) {
            statement.setInt(1, promotionId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot count deliveries", exception);
        }
    }

    /** Returns true only when the customer had not already received this promotion. */
    public boolean deliver(int userId, int promotionId, LocalDate date) {
        try (PreparedStatement statement = connection.prepareStatement(
            "INSERT INTO promotion_deliveries(user_id,promotion_id,delivered_at) " +
            "VALUES(?,?,?) " +
            "ON CONFLICT(user_id,promotion_id) DO NOTHING")) {
            JdbcSupport.bind(statement, userId, promotionId, date.toString());
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot deliver promotion", exception);
        }
    }

    public List<PromotionNews> findInbox(int userId) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT p.*, d.is_read " +
            "FROM promotions p " +
            "JOIN promotion_deliveries d ON p.promotion_id=d.promotion_id " +
            "WHERE d.user_id=? " +
            "ORDER BY p.month DESC")) {
            statement.setInt(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<PromotionNews> results = new ArrayList<>();
                while (resultSet.next()) {
                    results.add(map(resultSet));
                }
                return results;
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot load inbox", exception);
        }
    }

    public void markRead(int userId, int promotionId) {
        JdbcSupport.update(connection, "UPDATE promotion_deliveries " +
            "SET is_read=1 " +
            "WHERE user_id=? " +
            "AND promotion_id=?", userId, promotionId);
    }

    private PromotionNews map(ResultSet resultSet) throws SQLException {
        return new PromotionNews(resultSet.getInt("promotion_id"), YearMonth.parse(resultSet.getString("month")),
            resultSet.getString("title"), resultSet.getString("message"), resultSet.getInt("is_read") == 1);
    }
}
