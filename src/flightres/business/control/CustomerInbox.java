// Member 4
package flightres.business.control;

import flightres.business.entity.PromotionNews;
import flightres.data.PromotionDAO;
import java.time.LocalDate;
import java.util.Objects;

/**
 * DESIGN PATTERN: Observer (role: Concrete Observer).
 * One inbox per subscribed customer. When notified, it saves the news to that
 * customer's inbox so they see it at their next login.
 */
public final class CustomerInbox implements PromotionObserver {
    private final int customerId;
    private final PromotionDAO promotions;

    public CustomerInbox(int customerId, PromotionDAO promotions) {
        this.customerId = customerId;
        this.promotions = promotions;
    }

    @Override
    public void update(PromotionNews news) {
        promotions.deliver(customerId, news.promotionId(), LocalDate.now());
    }

    public int getCustomerId() {
        return customerId;
    }

    // Equal by customer, so PromotionService.remove() can detach an inbox it did not keep.
    @Override
    public boolean equals(Object other) {
        return other instanceof CustomerInbox inbox && inbox.customerId == customerId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(customerId);
    }
}
