// Member 4
package flightres.business.control;

import flightres.business.entity.PromotionNews;
import flightres.business.entity.User;
import flightres.data.PromotionDAO;
import flightres.data.UserDAO;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * DESIGN PATTERN: Observer (role: Concrete Subject).
 *
 * Monthly Promotion News. Each subscribed customer is represented by a registered
 * CustomerInbox observer; subscribing registers one and unsubscribing removes it.
 * When a month's news is published (automatically on the first day of the month, or
 * by an administrator), notifyObserver() pushes it to every registered observer.
 */
public final class PromotionService implements PromotionSubject {
    private final UserDAO users;
    private final PromotionDAO promotions;
    private final List<PromotionObserver> observers = new ArrayList<>();
    private PromotionNews latestNews;

    public PromotionService(UserDAO users, PromotionDAO promotions) {
        this.users = users;
        this.promotions = promotions;
    }

    // ---- Subject ----

    @Override
    public void register(PromotionObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void remove(PromotionObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObserver() {
        if (latestNews == null) {
            return;
        }
        // Copy: an observer may remove itself while being notified.
        for (PromotionObserver observer : new ArrayList<>(observers)) {
            try {
                observer.update(latestNews);
            } catch (RuntimeException exception) {
                // One failing observer must not stop delivery to the others.
                System.err.println("Promotion delivery failed: " + exception.getMessage());
            }
        }
    }

    /** Registers an inbox for every customer already subscribed in the database. */
    public void loadSubscribers() {
        for (User customer : users.findCustomers()) {
            if (customer.isPromotionSubscribed()) {
                register(new CustomerInbox(customer.getUserId(), promotions));
            }
        }
    }

    // ---- Publishing ----

    /**
     * First-day-of-month rule: publishes the month's default news if none exists yet.
     * Called at start-up and hourly while the application is open, so a month that began
     * while the application was closed is caught up on the next start.
     * @return true if news was published
     */
    public boolean checkMonthlySchedule(LocalDate today) {
        YearMonth month = YearMonth.from(today);
        if (promotions.findByMonth(month) != null) {
            return false;
        }
        String monthName = month.getMonth().getDisplayName(TextStyle.FULL, Locale.CANADA) + " " + month.getYear();
        publish(month, "Flight offers - " + monthName,
            "Welcome to " + monthName + "! Explore this month's flights from Calgary, Toronto, Vancouver "
                + "and Montreal. (Simulated promotion message; no discount is applied.)");
        return true;
    }

    /** Saves the month's news and notifies all observers. One promotion per month. */
    public PromotionNews publish(YearMonth month, String title, String message) {
        if (month == null || title == null || title.isBlank() || message == null || message.isBlank()) {
            throw new IllegalArgumentException("Month, title and message are required.");
        }
        if (promotions.findByMonth(month) != null) {
            throw new IllegalArgumentException("A promotion was already published for " + month + ".");
        }
        latestNews = promotions.create(month, title.trim(), message.trim());
        notifyObserver();
        return latestNews;
    }

    public List<PromotionNews> listPromotions() {
        return promotions.findAll();
    }

    public int countRecipients(PromotionNews news) {
        return promotions.countDeliveries(news.promotionId());
    }

    // ---- Customer subscription (attach / detach) ----

    public boolean isSubscribed(User session) {
        return customer(session).isPromotionSubscribed();
    }

    /** Registers the customer's inbox; they also receive the current month's news. */
    public void subscribe(User session) {
        User customer = users.setPromotionSubscription(customer(session).getUserId(), true);
        CustomerInbox inbox = new CustomerInbox(customer.getUserId(), promotions);
        register(inbox);
        PromotionNews current = promotions.findByMonth(YearMonth.now());
        if (current != null) {
            inbox.update(current);
        }
    }

    public void unsubscribe(User session) {
        User customer = users.setPromotionSubscription(customer(session).getUserId(), false);
        remove(new CustomerInbox(customer.getUserId(), promotions));
    }

    /** Keeps observers in step when an agent or admin edits or deletes a customer. */
    void syncSubscription(int customerId, boolean subscribed) {
        CustomerInbox inbox = new CustomerInbox(customerId, promotions);
        if (subscribed) {
            register(inbox);
        } else {
            remove(inbox);
        }
    }

    // ---- Customer inbox ----

    public List<PromotionNews> getInbox(User session) {
        return promotions.findInbox(customer(session).getUserId());
    }

    public long countUnread(User session) {
        return getInbox(session).stream().filter(news -> !news.read()).count();
    }

    public void markRead(User session, int promotionId) {
        promotions.markRead(customer(session).getUserId(), promotionId);
    }

    private User customer(User session) {
        if (session == null || session.getUserId() == null) {
            throw new SecurityException("Sign in first");
        }
        User savedCustomer = users.findById(session.getUserId());
        if (savedCustomer == null || !savedCustomer.getRole().equals("CUSTOMER")) {
            throw new SecurityException("Customer account required");
        }
        return savedCustomer;
    }
}
