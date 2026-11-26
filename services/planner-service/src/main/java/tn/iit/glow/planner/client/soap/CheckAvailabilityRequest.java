package tn.iit.glow.planner.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Requete SOAP - conforme a contracts/soap/partner-store.xsd (Ahlem). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "CheckAvailabilityRequest", namespace = PartnerStoreNamespace.NS)
@XmlType(name = "", propOrder = {"productId", "requestedQuantity"})
public class CheckAvailabilityRequest {

    @XmlElement(namespace = PartnerStoreNamespace.NS, required = true)
    private String productId;

    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private int requestedQuantity;

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public int getRequestedQuantity() { return requestedQuantity; }
    public void setRequestedQuantity(int requestedQuantity) { this.requestedQuantity = requestedQuantity; }
}
