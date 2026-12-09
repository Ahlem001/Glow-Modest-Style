package tn.iit.glow.challenges.grpc;

import io.grpc.Status;
import jakarta.annotation.PreDestroy;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import tn.iit.glow.challenges.service.ChallengeService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@GrpcService
public class GlowChallengesGrpcService extends GlowChallengesServiceGrpc.GlowChallengesServiceImplBase {
 private final ChallengeService service;
 private final ExecutorService streamExecutor=Executors.newFixedThreadPool(2);
 public GlowChallengesGrpcService(ChallengeService service){this.service=service;}

 @PreDestroy
 public void shutdown(){ streamExecutor.shutdown(); }

 @Override public void listActiveChallenges(ListChallengesRequest req,StreamObserver<ListChallengesResponse> out){
  try { out.onNext(ListChallengesResponse.newBuilder().addAllChallenges(service.activeChallenges(req.getUserId())).build()); out.onCompleted(); }
  catch(Exception e){out.onError(Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());}
 }
 @Override public void joinChallenge(JoinChallengeRequest req,StreamObserver<ParticipationResponse> out){
  try{out.onNext(service.join(req.getUserId(),req.getChallengeId()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur lors de l'inscription").asRuntimeException());}
 }
 @Override public void submitProgress(SubmitProgressRequest req,StreamObserver<ParticipationResponse> out){
  try{out.onNext(service.submit(req.getUserId(),req.getChallengeId(),req.getProgressIncrement(),req.getProofNote(),req.getPhotosList()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur lors de la progression").asRuntimeException());}
 }
 /** Receive bounded individual photo messages and validate only after client half-close. */
 @Override public StreamObserver<SubmitProgressRequest> submitPhotos(StreamObserver<ParticipationResponse> out) {
  return new StreamObserver<>() {
   private final java.util.List<ChallengePhoto> photos=new java.util.ArrayList<>();
   private SubmitProgressRequest metadata;
   private boolean terminated;

   private void fail(String message) {
    terminated=true; photos.clear(); metadata=null;
    out.onError(Status.INVALID_ARGUMENT.withDescription(message).asRuntimeException());
   }
   @Override public void onNext(SubmitProgressRequest req) {
    if(terminated) return;
    if(req.getUserId().isBlank() || req.getChallengeId().isBlank() || req.getProgressIncrement()!=1 || req.getPhotosCount()!=1) {
     fail("Une photo et une étape par message ; utilisateur et défi obligatoires"); return;
    }
    if(photos.size()>=3) { fail("Trois photos maximum par flux"); return; }
    if(metadata==null) metadata=req.toBuilder().clearPhotos().build();
    else if(!metadata.getUserId().equals(req.getUserId()) || !metadata.getChallengeId().equals(req.getChallengeId()) || !metadata.getProofNote().equals(req.getProofNote())) {
     fail("Les métadonnées doivent rester identiques pendant le flux"); return;
    }
    ChallengePhoto photo=req.getPhotos(0);
    if(photo.getContent().isEmpty() || photo.getContent().size()>8*1024*1024 || photo.getFileName().isBlank() || !java.util.Set.of("image/jpeg","image/png").contains(photo.getContentType().toLowerCase(java.util.Locale.ROOT))) {
     fail("Photo invalide : JPEG/PNG, 8 Mo maximum"); return;
    }
    photos.add(photo);
   }
   @Override public void onError(Throwable error) { terminated=true; photos.clear(); metadata=null; }
   @Override public void onCompleted() {
    if(terminated) return;
    if(photos.isEmpty()) { fail("Flux sans photo"); return; }
    terminated=true;
    try {
     if(io.grpc.Context.current().isCancelled()) return;
     ParticipationResponse response=service.submitBatch(metadata.getUserId(),metadata.getChallengeId(),metadata.getProofNote(),java.util.List.copyOf(photos));
     if(!io.grpc.Context.current().isCancelled()) { out.onNext(response); out.onCompleted(); }
    } catch(IllegalArgumentException e) { out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException()); }
    catch(Exception e) { out.onError(Status.INTERNAL.withDescription("Erreur lors de la validation des photos").asRuntimeException()); }
    finally { photos.clear(); metadata=null; }
   }
  };
 }
 @Override public void listParticipationPhotos(ListParticipationPhotosRequest req, StreamObserver<ListParticipationPhotosResponse> out) {
  try { out.onNext(ListParticipationPhotosResponse.newBuilder().addAllPhotos(service.listPhotos(req.getUserId(), req.getChallengeId())).build()); out.onCompleted(); }
  catch (IllegalArgumentException e) { out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException()); }
  catch (Exception e) { out.onError(Status.INTERNAL.withDescription("Impossible de récupérer les photos").asRuntimeException()); }
 }
 @Override public void getParticipationPhoto(GetParticipationPhotoRequest req, StreamObserver<ParticipationPhotoData> out) {
  try { out.onNext(service.getPhoto(req.getUserId(), req.getChallengeId(), req.getPhotoId())); out.onCompleted(); }
  catch (IllegalArgumentException e) { out.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException()); }
  catch (Exception e) { out.onError(Status.INTERNAL.withDescription("Impossible de récupérer la photo").asRuntimeException()); }
 }
 @Override public void getMyRewards(UserRequest req,StreamObserver<RewardsResponse> out){
  try{out.onNext(service.rewards(req.getUserId()));out.onCompleted();}
  catch(IllegalArgumentException e){out.onError(Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());}
  catch(Exception e){out.onError(Status.INTERNAL.withDescription("Impossible de récupérer les récompenses").asRuntimeException());}
 }
 @Override public void streamLeaderboard(LeaderboardRequest req,StreamObserver<LeaderboardEntry> out){
  streamExecutor.submit(()->{
   try { for(LeaderboardEntry e:service.leaderboard(req.getLimit())) { if(out instanceof io.grpc.stub.ServerCallStreamObserver<?> s && s.isCancelled()) return; out.onNext(e); Thread.sleep(80); } out.onCompleted(); }
   catch(InterruptedException e){Thread.currentThread().interrupt();out.onError(Status.CANCELLED.asRuntimeException());}
   catch(Exception e){out.onError(Status.INTERNAL.withDescription("Erreur du classement").asRuntimeException());}
  });
 }
}
