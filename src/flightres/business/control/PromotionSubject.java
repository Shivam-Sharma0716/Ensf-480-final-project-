// Member 4
package flightres.business.control;

/**
 * DESIGN PATTERN: Observer (role: Subject interface).
 * Implemented by PromotionService. Method names follow the course's Observer template.
 */
public interface PromotionSubject {
    void register(PromotionObserver observer);

    void remove(PromotionObserver observer);

    /** Pushes the latest published news to every registered observer. */
    void notifyObserver();
}
