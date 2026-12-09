package tn.iit.glow.challenges.grpc;

import com.google.protobuf.ByteString;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tn.iit.glow.challenges.service.ChallengeService;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubmitPhotosStreamTest {
    private final ChallengeService service = mock(ChallengeService.class);
    private final GlowChallengesGrpcService grpc = new GlowChallengesGrpcService(service);
    @SuppressWarnings("unchecked")
    private final StreamObserver<ParticipationResponse> out = mock(StreamObserver.class);
    @AfterEach void close() { grpc.shutdown(); }

    private static ChallengePhoto photo(String name) {
        return ChallengePhoto.newBuilder().setFileName(name+".jpg").setContentType("image/jpeg")
                .setContent(ByteString.copyFromUtf8(name)).build();
    }
    private static SubmitProgressRequest message(String user, ChallengePhoto photo) {
        return SubmitProgressRequest.newBuilder().setUserId(user).setChallengeId("beige-week-test")
                .setProgressIncrement(1).setProofNote("note").addPhotos(photo).build();
    }
    @Test void threeMessagesOneResponseOnlyAfterHalfClose() {
        var batch=List.of(photo("a"),photo("b"),photo("c"));
        var result=ParticipationResponse.newBuilder().setSuccess(true).setCompleted(true).setCurrentProgress(3).build();
        when(service.submitBatch("profile-1","beige-week-test","note",batch)).thenReturn(result);
        var in=grpc.submitPhotos(out);
        batch.forEach(p -> in.onNext(message("profile-1",p)));
        verifyNoInteractions(service,out);
        in.onCompleted();
        verify(service).submitBatch("profile-1","beige-week-test","note",batch);
        verify(out).onNext(result); verify(out).onCompleted(); verifyNoMoreInteractions(out);
    }
    @Test void differentUserRejectsEntireStream() {
        var in=grpc.submitPhotos(out);
        in.onNext(message("profile-1",photo("a")));
        in.onNext(message("profile-2",photo("b")));
        in.onCompleted();
        var error=ArgumentCaptor.forClass(Throwable.class);
        verify(out).onError(error.capture());
        assertEquals(Status.Code.INVALID_ARGUMENT,Status.fromThrowable(error.getValue()).getCode());
        verifyNoInteractions(service);
    }
    @Test void tooManyPhotosAndCancellationNeverValidate() {
        var in=grpc.submitPhotos(out);
        for(int i=0;i<4;i++) in.onNext(message("profile-1",photo("p"+i)));
        in.onCompleted();
        verify(out).onError(any(Throwable.class)); verifyNoInteractions(service);
        var cancelled=grpc.submitPhotos(out);
        cancelled.onNext(message("profile-1",photo("x")));
        cancelled.onError(Status.CANCELLED.asRuntimeException());
        cancelled.onCompleted(); verifyNoInteractions(service);
    }
    @Test void emptyStreamRejected() {
        grpc.submitPhotos(out).onCompleted();
        verify(out).onError(any(Throwable.class)); verifyNoInteractions(service);
    }
}
