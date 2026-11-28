package flightres;
import java.sql.*;
import java.time.*;
import java.util.*;
/** Promotion persistence kept separate from UI and monthly delivery policy. */
public final class PromotionDAO {
    private final Connection connection;
    public PromotionDAO(Connection connection) {this.connection=connection;}
    public PromotionNews getOrCreateMonthlyNews(YearMonth month) {
        try(PreparedStatement s=connection.prepareStatement("INSERT INTO promotions(month,title,message) VALUES(?,?,?) ON CONFLICT(month) DO NOTHING")) {
            JdbcSupport.bind(s,month.toString(),"Flight offers - "+month,"Monthly promotion news for "+month+". Explore available flights! (Simulated message; no discount is applied.)");s.executeUpdate();
        }catch(SQLException e){throw new PersistenceException("Cannot prepare monthly promotion",e);}
        try(PreparedStatement s=connection.prepareStatement("SELECT *,0 AS is_read FROM promotions WHERE month=?")) {
            s.setString(1,month.toString());try(ResultSet r=s.executeQuery()){r.next();return map(r);}
        }catch(SQLException e){throw new PersistenceException("Cannot load monthly promotion",e);}
    }
    public boolean deliver(int userId,int promotionId,LocalDate date) {
        try(PreparedStatement s=connection.prepareStatement("INSERT INTO promotion_deliveries(user_id,promotion_id,delivered_at) VALUES(?,?,?) ON CONFLICT(user_id,promotion_id) DO NOTHING")) {
            JdbcSupport.bind(s,userId,promotionId,date.toString());return s.executeUpdate()==1;
        }catch(SQLException e){throw new PersistenceException("Cannot deliver promotion",e);}
    }
    public List<PromotionNews> findInbox(int userId) {
        try(PreparedStatement s=connection.prepareStatement("SELECT p.*, d.is_read FROM promotions p JOIN promotion_deliveries d ON p.promotion_id=d.promotion_id WHERE d.user_id=? ORDER BY p.month DESC")) {
            s.setInt(1,userId);try(ResultSet r=s.executeQuery()){
                List<PromotionNews> out=new ArrayList<>();while(r.next())out.add(map(r));return out;
            }
        }catch(SQLException e){throw new PersistenceException("Cannot load inbox",e);}
    }
    public void markRead(int userId,int promotionId) {
        JdbcSupport.update(connection,"UPDATE promotion_deliveries SET is_read=1 WHERE user_id=? AND promotion_id=?",userId,promotionId);
    }
    private PromotionNews map(ResultSet r)throws SQLException {
        return new PromotionNews(r.getInt("promotion_id"),YearMonth.parse(r.getString("month")),r.getString("title"),r.getString("message"),r.getInt("is_read")==1);
    }
}
