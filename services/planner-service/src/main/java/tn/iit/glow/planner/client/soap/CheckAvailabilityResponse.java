package tn.iit.glow.planner.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

/** Reponse SOAP - conforme a contracts/soap/partner-store.xsd (Ahlem). */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "CheckAvailabilityResponse", namespace = PartnerStoreNamespace.NS)
@XmlType(name = "", propOrder = {"productId", "available", "availableQuantity", "storeName", "message"})
public class CheckAvailabilityResponse {

    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private String productId;
    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private boolean available;
    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private int availableQuantity;
    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private String storeName;
    @XmlElement(namespace = PartnerStoreNamespace.NS)
    private String message;

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public int getAvailableQuantity() { return availableQuantity; }
    public void setAvailableQuantity(int availableQuantity) { this.availableQuantity = availableQuantity; }
    public String getStoreName() { return storeName; }
    public void setStoreName(String storeName) { this.storeName = storeName; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
