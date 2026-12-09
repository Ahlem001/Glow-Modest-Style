package com.example.Projet.controller;

import com.example.Projet.dto.ApiDtos;
import com.example.Projet.config.ClientIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import io.grpc.stub.StreamObserver;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tn.iit.glow.challenges.grpc.ChallengePhoto;
import tn.iit.glow.challenges.grpc.GlowChallengesServiceGrpc;
import tn.iit.glow.challenges.grpc.JoinChallengeRequest;
import tn.iit.glow.challenges.grpc.LeaderboardEntry;
import tn.iit.glow.challenges.grpc.LeaderboardRequest;
import tn.iit.glow.challenges.grpc.ListChallengesRequest;
import tn.iit.glow.challenges.grpc.ListChallengesResponse;
import tn.iit.glow.challenges.grpc.ListParticipationPhotosRequest;
import tn.iit.glow.challenges.grpc.GetParticipationPhotoRequest;
import tn.iit.glow.challenges.grpc.ParticipationPhotoMetadata;
import tn.iit.glow.challenges.grpc.ParticipationPhotoData;
import tn.iit.glow.challenges.grpc.ParticipationResponse;
import tn.iit.glow.challenges.grpc.RewardsResponse;
import tn.iit.glow.challenges.grpc.SubmitProgressRequest;
import tn.iit.glow.challenges.grpc.UserRequest;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name="bearerAuth")
@RestController
@RequestMapping("/api/v1/challenges")
public class GlowChallengesController {
    private final GlowChallengesServiceGrpc.GlowChallengesServiceBlockingStub blockingStub;
    private final GlowChallengesServiceGrpc.GlowChallengesServiceStub asyncStub;

    public GlowChallengesController(
            GlowChallengesServiceGrpc.GlowChallengesServiceBlockingStub blockingStub,
            GlowChallengesServiceGrpc.GlowChallengesServiceStub asyncStub) {
        this.blockingStub = blockingStub;
        this.asyncStub = asyncStub;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<java.util.List<ApiDtos.ChallengeResponse>> listActive(@RequestParam(name = "userId") String userId, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, userId);
        ListChallengesRequest request = ListChallengesRequest.newBuilder().setUserId(userId).build();
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(10, TimeUnit.SECONDS).listActiveChallenges(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping(value = "/{challengeId}/join", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.ParticipationResponse> join(
            @PathVariable String challengeId,
            @RequestBody ApiDtos.JoinChallengeRequest body, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, body.userId());
        JoinChallengeRequest request = JoinChallengeRequest.newBuilder()
                .setUserId(value(body.userId())).setChallengeId(challengeId).build();
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(10, TimeUnit.SECONDS).joinChallenge(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping(value = "/{challengeId}/progress", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.ParticipationResponse> submitProgress(
            @PathVariable String challengeId,
            @RequestBody ApiDtos.SubmitProgressRequest body, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, body.userId());
        SubmitProgressRequest request = SubmitProgressRequest.newBuilder()
                .setUserId(value(body.userId())).setChallengeId(challengeId)
                .setProgressIncrement(body.progressIncrement()).setProofNote(value(body.proofNote())).build();
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(20, TimeUnit.SECONDS).submitProgress(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @io.swagger.v3.oas.annotations.Operation(summary="Envoyer une à trois photos", description="HTTP multipart vers gRPC client streaming SubmitPhotos ; une photo par message, un résultat global. Défi budget : une photo.")
    @PostMapping(value = "/{challengeId}/progress-with-photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.ParticipationResponse> submitProgressWithPhotos(
            @PathVariable String challengeId,
            @RequestPart("userId") String userId,
            @RequestPart("progressIncrement") String progressIncrement,
            @RequestPart(value = "proofNote", required = false) String proofNote,
            @RequestPart("photos") Flux<FilePart> photos, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, userId);
        final int increment;
        try {
            increment = (progressIncrement == null || progressIncrement.isBlank())
                    ? 1 : Integer.parseInt(progressIncrement.trim());
            if (increment <= 0 || increment > 3) throw new NumberFormatException("progressIncrement must be positive");
        } catch (NumberFormatException ex) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "progressIncrement doit être compris entre 1 et 3.", ex));
        }

        // Multipart HTTP is bounded before opening the gRPC client stream.
        return photos.take(4).concatMap(this::toProtoPhoto, 1).collectList().flatMap(photoList -> {
            if (photoList.isEmpty() || photoList.size() > 3 || increment != photoList.size()) {
                return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Une à trois photos ; progressIncrement doit correspondre au nombre de photos."));
            }
            if (challengeId.startsWith("budget-look-") && photoList.size() != 1) {
                return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Une seule photo par envoi pour le défi budget."));
            }
            return submitPhotoStream(userId, challengeId, proofNote, photoList);
        });
    }

    private Mono<ApiDtos.ParticipationResponse> submitPhotoStream(String userId, String challengeId,
            String proofNote, java.util.List<ChallengePhoto> photos) {
        return Mono.<ApiDtos.ParticipationResponse>create(sink -> {
            io.grpc.Context.CancellableContext callContext=io.grpc.Context.current().withCancellation();
            sink.onDispose(() -> callContext.cancel(null));
            callContext.run(() -> {
                try {
                    StreamObserver<SubmitProgressRequest> input=asyncStub
                            .withDeadlineAfter(photos.size()==1 ? 60 : 110, TimeUnit.SECONDS)
                            .submitPhotos(new StreamObserver<ParticipationResponse>() {
                                private ParticipationResponse result;
                                @Override public void onNext(ParticipationResponse response) { result=response; }
                                @Override public void onError(Throwable error) {
                                    io.grpc.Status status=io.grpc.Status.fromThrowable(error);
                                    HttpStatus http=switch(status.getCode()) {
                                        case INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST;
                                        case DEADLINE_EXCEEDED -> HttpStatus.GATEWAY_TIMEOUT;
                                        case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
                                        default -> HttpStatus.BAD_GATEWAY;
                                    };
                                    sink.error(new ResponseStatusException(http,
                                            status.getCode()==io.grpc.Status.Code.INVALID_ARGUMENT ? status.getDescription() : "Validation des photos indisponible", error));
                                }
                                @Override public void onCompleted() {
                                    if(result==null) sink.error(new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Réponse gRPC vide"));
                                    else sink.success(toResponse(result));
                                }
                            });
                    for (ChallengePhoto photo : photos) {
                        if(callContext.isCancelled()) return;
                        input.onNext(SubmitProgressRequest.newBuilder().setUserId(value(userId))
                                .setChallengeId(challengeId).setProgressIncrement(1)
                                .setProofNote(value(proofNote)).addPhotos(photo).build());
                    }
                    if(!callContext.isCancelled()) input.onCompleted();
                } catch (RuntimeException error) { callContext.cancel(error); sink.error(error); }
            });
        });
    }

    private Mono<ChallengePhoto> toProtoPhoto(FilePart part) {
        return DataBufferUtils.join(part.content(), 8 * 1024 * 1024).switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST,"Photo vide"))).onErrorMap(org.springframework.core.io.buffer.DataBufferLimitException.class, e -> new ResponseStatusException(org.springframework.http.HttpStatusCode.valueOf(413),"Photo supérieure à 8 Mo",e)).map((DataBuffer buffer) -> {
            try {
                byte[] bytes = new byte[buffer.readableByteCount()];
                buffer.read(bytes);
                MediaType contentType = part.headers().getContentType();
                if(bytes.length==0 || contentType==null || !(MediaType.IMAGE_JPEG.equals(contentType) || MediaType.IMAGE_PNG.equals(contentType)))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Utilise une photo JPEG ou PNG non vide.");
                return ChallengePhoto.newBuilder()
                        .setFileName(value(part.filename()))
                        .setContentType(contentType == null ? "" : contentType.toString().toLowerCase())
                        .setContent(com.google.protobuf.ByteString.copyFrom(bytes))
                        .build();
            } finally {
                DataBufferUtils.release(buffer);
            }
        });
    }

    @GetMapping(value = "/{challengeId}/photos", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<java.util.List<ApiDtos.ChallengePhotoResponse>> listPhotos(
            @PathVariable String challengeId, @RequestParam String userId, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, userId);
        ListParticipationPhotosRequest request = ListParticipationPhotosRequest.newBuilder()
                .setUserId(userId).setChallengeId(challengeId).build();
        return Mono.fromCallable(() -> blockingStub.withDeadlineAfter(10, TimeUnit.SECONDS)
                        .listParticipationPhotos(request).getPhotosList().stream()
                        .map(photo -> toPhotoResponse(photo, userId, challengeId)).toList())
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(value = "/{challengeId}/photos/{photoId}")
    public Mono<ResponseEntity<byte[]>> getPhoto(
            @PathVariable String challengeId, @PathVariable long photoId, @RequestParam String userId, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, userId);
        GetParticipationPhotoRequest request = GetParticipationPhotoRequest.newBuilder()
                .setUserId(userId).setChallengeId(challengeId).setPhotoId(photoId).build();
        return Mono.fromCallable(() -> {
            ParticipationPhotoData photo = blockingStub.withDeadlineAfter(15, TimeUnit.SECONDS)
                    .getParticipationPhoto(request);
            MediaType type = MediaType.parseMediaType(photo.getContentType());
            String filename = value(photo.getFileName()).replace("\"", "_");
            return ResponseEntity.ok().contentType(type)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(photo.getContent().toByteArray());
        }).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(value = "/rewards/{userId}", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ApiDtos.RewardsResponse> rewards(@PathVariable String userId, @AuthenticationPrincipal Jwt jwt) {
        ClientIdentity.require(jwt, userId);
        UserRequest request = UserRequest.newBuilder().setUserId(userId).build();
        return Mono.fromCallable(() -> toResponse(
                        blockingStub.withDeadlineAfter(10, TimeUnit.SECONDS).getMyRewards(request)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(value = "/leaderboard", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ApiDtos.LeaderboardEntryResponse> leaderboard(@RequestParam(name = "limit", defaultValue = "10") int limit) {
        LeaderboardRequest request = LeaderboardRequest.newBuilder().setLimit(limit).build();
        return Flux.create(sink -> asyncStub.withDeadlineAfter(30, TimeUnit.SECONDS)
                .streamLeaderboard(request, new StreamObserver<>() {
                    @Override public void onNext(LeaderboardEntry entry) { sink.next(toResponse(entry)); }
                    @Override public void onError(Throwable error) { sink.error(error); }
                    @Override public void onCompleted() { sink.complete(); }
                }));
    }

    private static java.util.List<ApiDtos.ChallengeResponse> toResponse(ListChallengesResponse response) {
        return response.getChallengesList().stream().map(challenge -> new ApiDtos.ChallengeResponse(
                challenge.getChallengeId(), challenge.getTitle(), challenge.getDescription(),
                challenge.getCategory(), challenge.getTarget(), challenge.getPointsReward(),
                challenge.getStartDate(), challenge.getEndDate(), challenge.getBadgeName(),
                challenge.getCurrentProgress(), challenge.getJoined())).toList();
    }

    private static ApiDtos.ParticipationResponse toResponse(ParticipationResponse response) {
        return new ApiDtos.ParticipationResponse(response.getSuccess(), response.getMessage(),
                response.getCurrentProgress(), response.getCompleted(), response.getPointsAwarded(), response.getBadgeUnlocked());
    }

    private static ApiDtos.RewardsResponse toResponse(RewardsResponse response) {
        return new ApiDtos.RewardsResponse(response.getUserId(), response.getTotalPoints(), response.getBadgesList());
    }

    private static ApiDtos.LeaderboardEntryResponse toResponse(LeaderboardEntry response) {
        return new ApiDtos.LeaderboardEntryResponse(response.getRank(), response.getUserId(),
                response.getPoints(), response.getDisplayName());
    }

    private static ApiDtos.ChallengePhotoResponse toPhotoResponse(ParticipationPhotoMetadata photo, String userId, String challengeId) {
        String url = "/api/v1/challenges/" + UriUtils.encodePathSegment(challengeId, java.nio.charset.StandardCharsets.UTF_8)
                + "/photos/" + photo.getPhotoId() + "?userId="
                + UriUtils.encodeQueryParam(userId, java.nio.charset.StandardCharsets.UTF_8);
        return new ApiDtos.ChallengePhotoResponse(photo.getPhotoId(), photo.getFileName(), photo.getContentType(),
                photo.getFileSize(), photo.getCreatedAt(), url);
    }

    private static String value(String value) { return value == null ? "" : value; }
}
