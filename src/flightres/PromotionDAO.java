// Member 4
package flightres;

import java.sql.*;
import java.time.*;
import java.util.*;

/** Promotion persistence kept separate from UI and monthly delivery policy. */
public final class PromotionDAO {
    private final Connection connection;

    public PromotionDAO(Connection connection) {
        this.connection = connection;
    }

    public PromotionNews getOrCreateMonthlyNews(YearMonth month) {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO promotions(month,title,message) " +
            "VALUES(?,?,?) " +
            "ON CONFLICT(month) DO NOTHING")) {
            JdbcSupport.bind(statement, month.toString(), "Flight offers - " + month, "Monthly promotion news for " + month + ". Explore available flights! (Simulated message; no discount is applied.)");
            statement.executeUpdate();
            } catch (SQLException exception) {
            throw new PersistenceException("Cannot prepare monthly promotion", exception);
            }
        try (PreparedStatement statement = connection.prepareStatement("SELECT *,0 AS is_read FROM promotions WHERE month=?")) {
            statement.setString(1, month.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return map(resultSet);
            }
        } catch (SQLException exception) {
            throw new PersistenceException("Cannot load monthly promotion", exception);
        }
    }

    public boolean deliver(int userId, int promotionId, LocalDate date) {
        try (PreparedStatement statement = connection.prepareStatement("INSERT INTO promotion_deliveries(user_id,promotion_id,delivered_at) " +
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
