package com.glowmodest.partnerstore.soap;

import com.glowmodest.partnerstore.config.WebServiceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.xml.xsd.SimpleXsdSchema;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMResult;
import javax.xml.xpath.XPathFactory;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PartnerWsdlContractTest {
    @Test void generatedWsdlDeclaresBothFaults() throws Exception {
        var config = new WebServiceConfig();
        var schema = (SimpleXsdSchema) config.partnerStoreSchema();
        schema.afterPropertiesSet();
        var wsdl = config.partnerStoreWsdl(schema);
        wsdl.afterPropertiesSet();
        var result = new DOMResult();
        TransformerFactory.newInstance().newTransformer().transform(wsdl.getSource(), result);
        var xpath = XPathFactory.newInstance().newXPath();
        for (String operation : new String[]{"CheckAvailability", "GetProductStock"}) {
            String fault = operation + "Fault";
            assertEquals("1", xpath.evaluate("count(//*[local-name()='portType']/*[local-name()='operation' and @name='" + operation + "']/*[local-name()='fault' and @name='" + fault + "'])", result.getNode()));
            assertEquals("1", xpath.evaluate("count(//*[local-name()='binding']/*[local-name()='operation' and @name='" + operation + "']/*[local-name()='fault' and @name='" + fault + "']/*[local-name()='fault' and @use='literal'])", result.getNode()));
        }
    }
}
