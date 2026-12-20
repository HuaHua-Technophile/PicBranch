package dev.picbranch.source;

import dev.picbranch.R;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SmbDeleteResultTest {
    private static final List<Entry> PLAN=List.of(new Entry("folder/a","a","",false,1,1),
            new Entry("folder/b","b","",false,1,1),new Entry("folder","folder","",true,-1,-1));

    @Test public void preservedLengthAndModificationTimeDoNotHideChangedIdentity()throws Exception{
        var selected=new Entry("folder/a","a","",false,4096,15,null,null,10,20,30);
        SmbSource.requireSameFile(selected,4096,15,10,30);
        assertThrows(IOException.class,()->SmbSource.requireSameFile(selected,4096,15,11,30));
        assertThrows(IOException.class,()->SmbSource.requireSameFile(selected,4096,15,10,31));
        var legacy=new Entry("folder/a","a","",false,4096,15);
        SmbSource.requireSameFile(legacy,4096,15,11,31);
    }

    @Test public void singleFileDistinguishesOpenFailureFromLostWriteOrCloseResponse(){
        IOException lost=new SourceUnavailableException("disconnected"),denied=new IOException("denied");
        assertSame(lost,SmbSource.deleteFailure(false,false,lost));
        assertSame(denied,SmbSource.deleteFailure(true,false,denied));
        assertEquals(R.string.pb_source_smb_delete_uncertain,
                ((LocalizedIOException)SmbSource.deleteFailure(true,false,lost)).resource());
        assertEquals(R.string.pb_source_smb_delete_uncertain,
                ((LocalizedIOException)SmbSource.deleteFailure(true,true,denied)).resource());
    }

    @Test public void firstDeniedWriteKeepsTheOriginalError(){
        IOException denied=new IOException("denied");
        assertSame(denied,assertThrows(IOException.class,()->SmbSource.deleteListedEntries(PLAN,item->{throw denied;})));
    }

    @Test public void interruptedAfterOneWriteStopsAndReportsUncertainResult(){
        List<String> attempted=new ArrayList<>();
        LocalizedIOException error=assertThrows(LocalizedIOException.class,()->SmbSource.deleteListedEntries(PLAN,item->{
            attempted.add(item.id);
            if(attempted.size()==2)throw new IOException("denied");
        }));
        assertEquals(R.string.pb_source_smb_delete_uncertain,error.resource());
        assertEquals(List.of("folder/a","folder/b"),attempted);
    }

    @Test public void lostFirstReplyIsNotReportedAsAConfirmedRefusal(){
        List<String> attempted=new ArrayList<>();
        LocalizedIOException error=assertThrows(LocalizedIOException.class,()->SmbSource.deleteListedEntries(PLAN,item->{
            attempted.add(item.id);
            throw new SourceUnavailableException("disconnected");
        }));
        assertEquals(R.string.pb_source_smb_delete_uncertain,error.resource());
        assertEquals(List.of("folder/a"),attempted);
    }

    @Test public void successfulPlanRunsExactlyOnceInChildFirstOrder()throws IOException{
        List<String> attempted=new ArrayList<>();
        SmbSource.deleteListedEntries(PLAN,item->attempted.add(item.id));
        assertEquals(List.of("folder/a","folder/b","folder"),attempted);
    }
}
