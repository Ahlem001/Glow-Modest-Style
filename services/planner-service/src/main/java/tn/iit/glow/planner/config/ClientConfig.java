package tn.iit.glow.planner.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.oxm.jaxb.Jaxb2Marshaller;
import org.springframework.web.client.RestClient;
import org.springframework.ws.client.core.WebServiceTemplate;
import org.springframework.ws.transport.http.HttpUrlConnectionMessageSender;
import tn.iit.glow.planner.client.grpc.RecommendationClient;
import tn.iit.glow.planner.client.rest.CatalogClient;
import tn.iit.glow.planner.client.rest.ProfileClient;
import tn.iit.glow.planner.client.soap.CheckAvailabilityRequest;
import tn.iit.glow.planner.client.soap.CheckAvailabilityResponse;
import tn.iit.glow.planner.client.soap.PartnerStoreClient;

/** Cree les clients vers les autres services a partir de la configuration externalisee. */
@Configuration
public class ClientConfig {

    // ---------- REST : Profile + Catalog ----------

    @Bean
    public ProfileClient profileClient(RestClient.Builder builder, PlannerProperties properties) {
        return new ProfileClient(restClient(builder, properties.clients().profile()));
    }

    @Bean
    public CatalogClient catalogClient(RestClient.Builder builder, PlannerProperties properties) {
        return new CatalogClient(restClient(builder, properties.clients().catalog()));
    }

    private static RestClient restClient(RestClient.Builder builder, PlannerProperties.Rest config) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(config.connectTimeout());
        factory.setReadTimeout(config.readTimeout());
        return builder.baseUrl(config.baseUrl()).requestFactory(factory).build();
    }

    // ---------- gRPC : Recommendation ----------

    @Bean(destroyMethod = "shutdownNow")
    public ManagedChannel recommendationChannel(PlannerProperties properties) {
        PlannerProperties.Grpc grpc = properties.clients().recommendation();
        return ManagedChannelBuilder.forAddress(grpc.host(), grpc.port())
                .usePlaintext()
                .build();
    }

    @Bean
    public RecommendationClient recommendationClient(ManagedChannel recommendationChannel, PlannerProperties properties) {
        PlannerProperties.Grpc grpc = properties.clients().recommendation();
        return new RecommendationClient(recommendationChannel, grpc.deadline(), grpc.useStreaming());
    }

    // ---------- SOAP : Partner Store ----------

    @Bean
    public Jaxb2Marshaller partnerStoreMarshaller() {
        Jaxb2Marshaller marshaller = new Jaxb2Marshaller();
        marshaller.setClassesToBeBound(CheckAvailabilityRequest.class, CheckAvailabilityResponse.class);
        return marshaller;
    }

    @Bean
    public PartnerStoreClient partnerStoreClient(Jaxb2Marshaller partnerStoreMarshaller, PlannerProperties properties) {
        PlannerProperties.Soap soap = properties.clients().partnerStore();

        HttpUrlConnectionMessageSender sender = new HttpUrlConnectionMessageSender();
        sender.setConnectionTimeout(soap.connectTimeout());
        sender.setReadTimeout(soap.readTimeout());

        WebServiceTemplate template = new WebServiceTemplate(partnerStoreMarshaller);
        template.setMessageSender(sender);

        return new PartnerStoreClient(template, soap.baseUrl() + soap.path());
    }
}
