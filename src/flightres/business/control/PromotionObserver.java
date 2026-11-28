// Member 4
package flightres.business.control;

import flightres.business.entity.PromotionNews;

/**
 * DESIGN PATTERN: Observer (role: Observer interface).
 * Implemented by CustomerInbox (saves the news for one subscribed customer) and by
 * MainDashboardView (shows it live to a logged-in customer).
 */
public interface PromotionObserver {
    void update(PromotionNews news);
}
