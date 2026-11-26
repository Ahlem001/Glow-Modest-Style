package tn.iit.glow.planner.model;

/**
 * Resultat d'une verification de stock aupres du Partner Store (SOAP).
 * partnerUnavailable = true quand le service SOAP est injoignable (fallback du circuit breaker).
 */
public record StockCheck(AvailabilityStatus status, Integer quantity, boolean partnerUnavailable) {

    public static StockCheck available(int quantity) {
        return new StockCheck(AvailabilityStatus.AVAILABLE, quantity, false);
    }

    public static StockCheck outOfStock(int quantity) {
        return new StockCheck(AvailabilityStatus.OUT_OF_STOCK, quantity, false);
    }

    /** SOAP Fault (produit inconnu du partenaire) : statut inconnu, mais le service fonctionne. */
    public static StockCheck unknownProduct() {
        return new StockCheck(AvailabilityStatus.UNKNOWN, null, false);
    }

    /** Service SOAP indisponible : fallback. */
    public static StockCheck partnerDown() {
        return new StockCheck(AvailabilityStatus.UNKNOWN, null, true);
    }
}
