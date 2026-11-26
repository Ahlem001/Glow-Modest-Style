package tn.iit.glow.planner.client.soap;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.soap.client.SoapFaultClientException;
import tn.iit.glow.planner.model.StockCheck;

/**
 * Client SOAP vers le Partner Store (Ahlem) - operation checkAvailability.
 * - SOAP Fault (produit inconnu, requete invalide) -> statut UNKNOWN, le service fonctionne
 * - service injoignable / circuit ouvert           -> fallback : UNKNOWN + generation PARTIAL
 */
public class PartnerStoreClient {

    private static final Logger log = LoggerFactory.getLogger(PartnerStoreClient.class);

    private final WebServiceTemplate webServiceTemplate;
    private final String serviceUri;

    public PartnerStoreClient(WebServiceTemplate webServiceTemplate, String serviceUri) {
        this.webServiceTemplate = webServiceTemplate;
        this.serviceUri = serviceUri;
    }

    @CircuitBreaker(name = "partnerStoreService", fallbackMethod = "checkAvailabilityFallback")
    public StockCheck checkAvailability(String productId) {
        CheckAvailabilityRequest request = new CheckAvailabilityRequest();
        request.setProductId(productId);
        request.setRequestedQuantity(1);
        try {
            CheckAvailabilityResponse response =
                    (CheckAvailabilityResponse) webServiceTemplate.marshalSendAndReceive(serviceUri, request);
            if (response == null) {
                return StockCheck.unknownProduct();
            }
            return response.isAvailable()
                    ? StockCheck.available(response.getAvailableQuantity())
                    : StockCheck.outOfStock(response.getAvailableQuantity());
        } catch (SoapFaultClientException fault) {
            log.info("SOAP Fault pour le produit {} : {}", productId, fault.getFaultStringOrReason());
            return StockCheck.unknownProduct();
        }
    }

    private StockCheck checkAvailabilityFallback(String productId, Throwable error) {
        log.warn("Partner Store indisponible pour le produit {} : {}", productId, error.toString());
        return StockCheck.partnerDown();
    }
}
