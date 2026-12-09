package com.example.Projet.controller;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import tn.iit.glow.challenges.grpc.*;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlowChallengesPhotoStreamTest {
    private FilePart part(String name) {
        FilePart part=mock(FilePart.class);
        HttpHeaders headers=new HttpHeaders(); headers.setContentType(MediaType.IMAGE_JPEG);
        when(part.headers()).thenReturn(headers); when(part.filename()).thenReturn(name);
        when(part.content()).thenReturn(Flux.just(DefaultDataBufferFactory.sharedInstance.wrap(new byte[]{1,2,3})));
        return part;
    }
    @Test void multipartSendsThreeSeparateMessagesOnRealGrpcChannel() throws Exception {
        List<SubmitProgressRequest> received=new ArrayList<>();
        Server server=ServerBuilder.forPort(0).addService(new GlowChallengesServiceGrpc.GlowChallengesServiceImplBase() {
            @Override public StreamObserver<SubmitProgressRequest> submitPhotos(StreamObserver<ParticipationResponse> out) {
                return new StreamObserver<>() {
                    public void onNext(SubmitProgressRequest req) { received.add(req); }
                    public void onError(Throwable error) { }
                    public void onCompleted() {
                        out.onNext(ParticipationResponse.newBuilder().setSuccess(true).setCurrentProgress(received.size()).build());
                        out.onCompleted();
                    }
                };
            }
        }).build().start();
        ManagedChannel channel=ManagedChannelBuilder.forAddress("127.0.0.1",server.getPort()).usePlaintext().build();
        try {
            var controller=new GlowChallengesController(GlowChallengesServiceGrpc.newBlockingStub(channel),GlowChallengesServiceGrpc.newStub(channel));
            var jwt=Jwt.withTokenValue("test").header("alg","HS256").claim("role","CLIENT").claim("uid",1).build();
            var response=controller.submitProgressWithPhotos("beige-week-test","profile-1","3","note",Flux.just(part("a.jpg"),part("b.jpg"),part("c.jpg")),jwt).block(Duration.ofSeconds(10));
            assertNotNull(response); assertTrue(response.success()); assertEquals(3,response.currentProgress());
            assertEquals(3,received.size());
            assertEquals(List.of("a.jpg","b.jpg","c.jpg"),received.stream().map(r->r.getPhotos(0).getFileName()).toList());
            assertTrue(received.stream().allMatch(r->r.getPhotosCount()==1 && r.getProgressIncrement()==1 && r.getUserId().equals("profile-1")));
            assertThrows(ResponseStatusException.class,()->controller.submitProgressWithPhotos("beige-week-test","profile-1","2","note",Flux.just(part("a.jpg")),jwt).block(Duration.ofSeconds(2)));
            assertEquals(3,received.size());
        } finally { channel.shutdownNow(); server.shutdownNow(); channel.awaitTermination(5,TimeUnit.SECONDS); server.awaitTermination(5,TimeUnit.SECONDS); }
    }
}
