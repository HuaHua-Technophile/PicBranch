package dev.picbranch;

import java.io.*;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public final class DiagnosticsTest {
    @Test public void previousAnrPreservesNewLaunchAndIsNotDuplicated(){
        var journal=new Diagnostics.Journal();
        journal.add(new Diagnostics.Entry(90000,Diagnostics.Event.START,Diagnostics.Reason.NONE));
        journal.priorExit(89990,90000,Diagnostics.Event.PRIOR_ANR);
        journal.priorExit(89990,90000,Diagnostics.Event.PRIOR_ANR);
        journal.priorExit(1,90000,Diagnostics.Event.PRIOR_LOW_MEMORY);
        journal.priorExit(90001,90000,Diagnostics.Event.PRIOR_ANR);
        var recent=journal.recent(90000);
        assertEquals(2,recent.length);
        assertEquals(Diagnostics.Event.PRIOR_ANR,recent[0].event());
        assertEquals(Diagnostics.Event.START,recent[1].event());
    }

    @Test public void onlyCodesReachStorageAndPreview() throws IOException {
        Diagnostics.Journal history = new Diagnostics.Journal();
        Throwable failure = new FileNotFoundException("smb://user:password@host/secret.jpg");
        history.add(new Diagnostics.Entry(100, Diagnostics.Event.IMAGE_READ_FAILED, Diagnostics.Reason.of(failure)));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        history.write(new DataOutputStream(buffer), 101);
        assertFalse(buffer.toString("UTF-8").contains("secret"));
        Diagnostics.Journal reopened = new Diagnostics.Journal();
        reopened.add(new Diagnostics.Entry(102, Diagnostics.Event.START, Diagnostics.Reason.NONE));
        reopened.restore(new DataInputStream(new ByteArrayInputStream(buffer.toByteArray())), 101);
        assertEquals("1970-01-01T00:01:40Z IMAGE_READ_FAILED MISSING", reopened.recent(102)[0].line());
        assertEquals(Diagnostics.Event.START, reopened.recent(102)[1].event());
        assertEquals(1, reopened.recent(86501).length);
        assertEquals(0, reopened.recent(86503).length);
    }

    @Test public void startupWhileReadingHistoryKeepsBothSessions() throws IOException {
        Diagnostics.Journal prior=new Diagnostics.Journal();
        prior.add(new Diagnostics.Entry(100,Diagnostics.Event.CRASH,Diagnostics.Reason.NULL));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        prior.write(new DataOutputStream(bytes),100);
        Diagnostics.Journal active=new Diagnostics.Journal();
        active.add(new Diagnostics.Entry(102,Diagnostics.Event.START,Diagnostics.Reason.NONE));
        active.restore(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())),101);
        Diagnostics.Entry[] entries=active.recent(102);
        assertEquals(2,entries.length);
        assertEquals(Diagnostics.Event.CRASH,entries[0].event());
        assertEquals(Diagnostics.Event.START,entries[1].event());
    }

    @Test public void capsAndCoalescesBursts() {
        Diagnostics.Journal history = new Diagnostics.Journal();
        for(int i=0;i<300;i++) history.add(new Diagnostics.Entry(i, Diagnostics.Event.IMAGE_FAILED, Diagnostics.Reason.NONE));
        Diagnostics.Entry[] copy = history.recent(300);
        assertEquals(64,copy.length);
        assertEquals(297,copy[63].seconds());
        assertEquals(108,copy[0].seconds());
        assertTrue(Arrays.stream(copy).allMatch(e -> e.line().length() <= 120));
    }

    @Test public void corruptDataCannotEnterSnapshot() throws IOException {
        Diagnostics.Journal history = new Diagnostics.Journal();
        history.add(new Diagnostics.Entry(5, Diagnostics.Event.START, Diagnostics.Reason.NONE));
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buffer);
        out.writeByte(1);
        out.writeLong(3);
        out.writeUTF("secret");
        assertThrows(IllegalArgumentException.class, () -> history.restore(
                new DataInputStream(new ByteArrayInputStream(buffer.toByteArray())), 5));
        assertEquals(1,history.recent(5).length);
        assertEquals(Diagnostics.Event.START,history.recent(5)[0].event());
    }
}
