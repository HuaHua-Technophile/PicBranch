package dev.picbranch;

import java.net.SocketTimeoutException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class FeedbackSessionTest {
    private final FeedbackSession session=new FeedbackSession();
    private final ArrayDeque<Runnable> worker=new ArrayDeque<>(), main=new ArrayDeque<>();
    private final List<Integer> receipts=new ArrayList<>();
    private final FeedbackSession.Listener listener=receipts::add;

    @Test public void sendsOnlyTheReviewedSnapshotEvenAfterDismissal(){
        String reviewed=AuthorFeedback.compose(" 测试 ",true,"START\nSCAN_FAILED IO",35);
        List<String> delivered=new ArrayList<>();
        session.attach(listener);
        assertTrue(session.submit(reviewed,s->{
            delivered.add(s);
            return R.string.pb_fb_sent;
        },worker::add,main::add));
        session.detach(listener);
        worker.remove().run();
        main.remove().run();
        assertEquals(Arrays.asList("测试\n\n[PicBranch / Android API 35 / UTC]\nSTART\nSCAN_FAILED IO"),delivered);
        assertTrue(session.submit(AuthorFeedback.compose("text",false,"CRASH",35),s->{
            delivered.add(s);
            return R.string.pb_fb_sent;
        },Runnable::run,Runnable::run));
        assertEquals("text",delivered.get(1));
    }

    @Test public void trimsExactlyLikeTheWebForm(){
        String spaces="\t\n\r\u000b\f\u00a0\ufeff\u3000\u2028\u2029\u2007";
        assertFalse(AuthorFeedback.canSend(spaces));
        assertEquals("A B",AuthorFeedback.normalize(spaces+"A B"+spaces));
        assertFalse(AuthorFeedback.canSend("\u0085"));
        assertFalse(session.submit("\u0085",s->failSend(),worker::add,main::add));
        assertEquals("A\u0085B",AuthorFeedback.normalize("A\u0085B"));
        assertFalse(session.submit(spaces,s->failSend(),worker::add,main::add));
        assertTrue(worker.isEmpty());
    }

    @Test public void reopeningAndDelayedDismissDoNotStartAnotherRequest(){
        FeedbackSession.Listener old=status->true;
        session.attach(old);
        assertTrue(session.submit("　Hi　",s->{
            assertEquals("Hi",s);
            return R.string.pb_fb_sent;
        },worker::add,main::add));
        session.attach(listener);
        session.detach(old);
        worker.remove().run();
        assertFalse(session.submit("again",s->failSend(),worker::add,main::add));
        assertTrue(worker.isEmpty());
        main.remove().run();
        assertEquals(Arrays.asList(R.string.pb_fb_pending,R.string.pb_fb_sent),receipts);
        assertFalse(session.pending());
    }

    @Test public void timeoutWhileClosedIsReportedOnceAndUserMayRetry(){
        session.attach(listener);
        session.submit("Hi",s->{throw new SocketTimeoutException();},worker::add,main::add);
        session.detach(listener);
        worker.remove().run();
        main.remove().run();
        assertEquals(1,receipts.size());
        session.attach(listener);
        session.attach(listener);
        assertEquals(Arrays.asList(R.string.pb_fb_pending,R.string.pb_fb_error),receipts);
        assertTrue(session.submit("Hi",s->R.string.pb_fb_sent,Runnable::run,Runnable::run));
        assertEquals(Integer.valueOf(R.string.pb_fb_sent),receipts.get(3));
    }

    @Test public void destroyedWindowCannotConsumeALateReceipt(){
        FeedbackSession.Listener destroyed=status->false;
        session.attach(destroyed);
        session.submit("test",s->R.string.pb_fb_duplicate,Runnable::run,Runnable::run);
        session.attach(listener);
        assertEquals(Arrays.asList(R.string.pb_fb_duplicate),receipts);
    }

    @Test public void splitWindowsSharePendingAndCompletion(){
        List<Integer> other=new ArrayList<>();
        FeedbackSession.Listener second=other::add;
        session.attach(listener);
        session.attach(second);
        session.submit("test",s->R.string.pb_fb_sent,Runnable::run,Runnable::run);
        assertEquals(Arrays.asList(R.string.pb_fb_pending,R.string.pb_fb_sent),receipts);
        assertEquals(receipts,other);
        session.detach(second);
    }

    private static int failSend(){throw new AssertionError("unexpected transport");}
}
