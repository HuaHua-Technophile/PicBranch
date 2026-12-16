package dev.picbranch;

import org.junit.Test;
import static org.junit.Assert.*;

public final class AuthorFeedbackTest {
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
}
