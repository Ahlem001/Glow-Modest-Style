package com.glowmodest.partnerstore.exception;

import javax.xml.namespace.QName;
import org.springframework.core.Ordered;
import org.springframework.ws.server.endpoint.MethodEndpoint;
import org.springframework.ws.soap.SoapFault;
import org.springframework.ws.soap.server.endpoint.SoapFaultAnnotationExceptionResolver;

/** Keeps SOAP Client faults and their contract-first detail elements consistent. */
public class StockSoapFaultResolver extends SoapFaultAnnotationExceptionResolver {
    private static final String NS = "http://glowmodest.com/partner-store";

    public StockSoapFaultResolver() {
        setOrder(Ordered.HIGHEST_PRECEDENCE);
    }

    @Override
    protected void customizeFault(Object endpoint, Exception ex, SoapFault fault) {
        String code;
        if (ex instanceof ProductNotFoundException) {
            code = "PRODUCT_NOT_FOUND";
        } else if (ex instanceof InvalidStockRequestException) {
            code = "INVALID_STOCK_REQUEST";
        } else {
            return;
        }
        if (!(endpoint instanceof MethodEndpoint methodEndpoint)) return;
        String detailName = switch (methodEndpoint.getMethod().getName()) {
            case "checkAvailability" -> "CheckAvailabilityFault";
            case "getProductStock" -> "GetProductStockFault";
            default -> null;
        };
        if (detailName != null) {
            fault.addFaultDetail().addFaultDetailElement(new QName(NS, detailName, "tns")).addText(code);
        }
    }
}
