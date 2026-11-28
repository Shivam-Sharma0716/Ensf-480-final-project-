// Member 4
package flightres.business.entity;

import java.time.YearMonth;

/** read is recipient-specific when loaded from an inbox; new monthly news defaults to unread. */
public record PromotionNews(int promotionId, YearMonth month, String title, String message, boolean read) {
}
