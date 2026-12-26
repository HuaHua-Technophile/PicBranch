package dev.picbranch;

import org.junit.Test;
import static org.junit.Assert.*;

public final class AuthorFeedbackTest {
    @Test public void countsUnicodeAndLinksLikeTheWebEditor(){
        String message="🚀".repeat(2000);
        assertTrue(AuthorFeedback.canSend(message));
        assertFalse(AuthorFeedback.canSend(message+"a"));
        assertFalse(AuthorFeedback.canSend("\u200b\u200d\ufeff\u0085"));
        assertFalse(AuthorFeedback.canSend("abc\0"));
        assertTrue(AuthorFeedback.canSend("https://www.example.org/a HTTPS://WWW.example.org/b www.example.org"));
        assertFalse(AuthorFeedback.canSend("https://www.example.org ".repeat(4)));
        assertFalse(AuthorFeedback.canSend("www.example.org ".repeat(4)));
        String draft="🚀".repeat(1950);
        String combined=AuthorFeedback.compose(draft,true,"old ".repeat(20)+"\nnew",35);
        assertEquals(draft+"\n\n[PicBranch / Android API 35 / UTC]\nnew",combined);
        assertTrue(AuthorFeedback.canSend(combined));
    }
    @Test public void requiresContentWithinTheEditorLimit(){
        assertFalse(AuthorFeedback.canSend(" \n\t "));
        assertTrue(AuthorFeedback.canSend("图枝"));
        assertTrue(AuthorFeedback.canSend("a".repeat(2000)));
        assertFalse(AuthorFeedback.canSend("a".repeat(2001)));
    }

    @Test public void reportsDuplicateAndRateLimitSeparately(){
        assertEquals(R.string.pb_fb_duplicate,AuthorFeedback.failureMessage(409));
        assertEquals(R.string.pb_fb_limit,AuthorFeedback.failureMessage(429));
        assertEquals(R.string.pb_fb_error,AuthorFeedback.failureMessage(503));
        assertEquals(R.string.pb_fb_error,AuthorFeedback.failureMessage(400));
    }

    @Test public void logsRequireExplicitConsentAndCanStandAlone(){
        String events="start\nscan failed\n";
        assertEquals("  draft",AuthorFeedback.compose("  draft",false,events,35));
        assertEquals("[PicBranch / Android API 35 / UTC]\nstart\nscan failed",
                AuthorFeedback.compose("　",true,events,35));
        assertFalse(AuthorFeedback.canSend(AuthorFeedback.compose("draft",true,"",35)));
    }

    @Test public void keepNewestCompleteLinesWithoutCuttingTheMessage(){
        String body="文".repeat(1950);
        String result=AuthorFeedback.compose(body,true,"old ".repeat(15)+"\nnew",35);
        assertEquals(body+"\n\n[PicBranch / Android API 35 / UTC]\nnew",result);
        assertTrue(AuthorFeedback.canSend(result));
        assertEquals("",AuthorFeedback.compose("a".repeat(2000),true,"new",35));
    }
}
