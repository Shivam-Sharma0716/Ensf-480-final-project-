package flightres;
import java.time.*;
import java.util.*;
/** First-of-month news, caught up on the next login while the app is open. */
public final class PromotionService {
    private final UserDAO users;
    private final PromotionDAO promotions;
    public PromotionService(UserDAO users,PromotionDAO promotions) {this.users=users;this.promotions=promotions;}
    private User customer(User session) {
        if(session==null || session.getUserId()==null) throw new SecurityException("Sign in first");
        User saved=users.findById(session.getUserId());
        if(saved==null || !saved.getRole().equals("CUSTOMER")) throw new SecurityException("Customer account required");
        return saved;
    }
    /** Returns true only for a newly delivered item. Subscription is reloaded from the database. */
    public boolean deliverMonthlyNews(User session,LocalDate today) {
        User saved=customer(session);
        if(!saved.isPromotionSubscribed()) return false;
        PromotionNews news=promotions.getOrCreateMonthlyNews(YearMonth.from(today));
        return promotions.deliver(saved.getUserId(),news.promotionId(),today);
    }
    public List<PromotionNews> getInbox(User session) {return promotions.findInbox(customer(session).getUserId());}
    public void markRead(User session,int promotionId) {promotions.markRead(customer(session).getUserId(),promotionId);}
    public User setSubscription(User session,boolean subscribed) {
        return users.setPromotionSubscription(customer(session).getUserId(),subscribed);
    }
}
