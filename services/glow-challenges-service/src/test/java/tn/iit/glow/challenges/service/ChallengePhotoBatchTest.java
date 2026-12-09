package tn.iit.glow.challenges.service;

import com.google.protobuf.ByteString;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import tn.iit.glow.challenges.grpc.ChallengePhoto;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChallengePhotoBatchTest {
    private static final String USER="profile-1", CHALLENGE="beige-week-test";
    private final JdbcTemplate jdbc=mock(JdbcTemplate.class);
    private final GeminiChallengeValidator validator=mock(GeminiChallengeValidator.class);
    private final ChallengeService service=new ChallengeService(jdbc,validator);
    private static ChallengePhoto photo(String n) {
        return ChallengePhoto.newBuilder().setFileName(n+".jpg").setContentType("image/jpeg")
                .setContent(ByteString.copyFromUtf8(n)).build();
    }
    private void participation(int target) {
        when(jdbc.queryForObject(contains("SELECT count(*) FROM participations"),eq(Integer.class),eq(USER),eq(CHALLENGE))).thenReturn(1);
        when(jdbc.query(contains("FOR UPDATE OF p"),org.mockito.ArgumentMatchers.<RowMapper<Object[]>>any(),eq(USER),eq(CHALLENGE)))
                .thenReturn(java.util.Collections.singletonList(new Object[]{target,100,0,false}));
        when(jdbc.query(contains("ai_verified=true ORDER BY photo_id"),org.mockito.ArgumentMatchers.<RowMapper<ChallengePhoto>>any(),eq(USER),eq(CHALLENGE))).thenReturn(List.of());
    }
    @Test void allValidPhotosAdvanceAndAwardOnce() {
        participation(3); var a=photo("a"); var b=photo("b"); var c=photo("c");
        when(validator.validate(USER,CHALLENGE,a,List.of(),"note")).thenReturn(new GeminiChallengeValidator.Verdict(true,"ok"));
        when(validator.validate(USER,CHALLENGE,b,List.of(a),"note")).thenReturn(new GeminiChallengeValidator.Verdict(true,"ok"));
        when(validator.validate(USER,CHALLENGE,c,List.of(a,b),"note")).thenReturn(new GeminiChallengeValidator.Verdict(true,"ok"));
        var result=service.submitBatch(USER,CHALLENGE,"note",List.of(a,b,c));
        assertTrue(result.getSuccess()); assertTrue(result.getCompleted()); assertEquals(3,result.getCurrentProgress()); assertEquals(100,result.getPointsAwarded());
        verify(jdbc).update(contains("UPDATE participations SET"),eq(3),eq(true),eq("note"),eq(USER),eq(CHALLENGE));
        verify(jdbc,times(3)).update(contains("INSERT INTO participation_photos"),eq(USER),eq(CHALLENGE),anyString(),eq("image/jpeg"),anyInt(),any(byte[].class));
        verify(jdbc).update(contains("INSERT INTO user_rewards"),eq(USER),eq(100));
    }
    @Test void rejectedSecondPhotoMakesNoWrites() {
        participation(3); var a=photo("a"); var b=photo("b");
        when(validator.validate(USER,CHALLENGE,a,List.of(),"note")).thenReturn(new GeminiChallengeValidator.Verdict(true,"ok"));
        when(validator.validate(USER,CHALLENGE,b,List.of(a),"note")).thenReturn(new GeminiChallengeValidator.Verdict(false,"duplicate"));
        var result=service.submitBatch(USER,CHALLENGE,"note",List.of(a,b));
        assertFalse(result.getSuccess()); assertEquals(0,result.getCurrentProgress());
        verify(jdbc,never()).update(anyString(),any(Object[].class));
    }
    @Test void budgetAndRemainingStepsAreEnforced() {
        var batch=List.of(photo("a"),photo("b"));
        assertThrows(IllegalArgumentException.class,()->service.submitBatch(USER,"budget-look-test","note",batch));
        participation(1);
        assertFalse(service.submitBatch(USER,CHALLENGE,"note",batch).getSuccess());
        verifyNoInteractions(validator);
    }
}
