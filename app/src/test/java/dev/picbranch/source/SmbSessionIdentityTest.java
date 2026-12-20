package dev.picbranch.source;

import dev.picbranch.R;
import dev.picbranch.core.LocalizedIOException;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SmbSessionIdentityTest {
    @Test public void namedUserCannotFallBackToGuestOrAnonymous()throws Exception{
        SmbSource.requireIdentity("member",false,false);
        for(boolean anonymous:new boolean[]{false,true}){
            var denied=assertThrows(LocalizedIOException.class,
                    ()->SmbSource.requireIdentity("member",anonymous,!anonymous));
            assertEquals(R.string.pb_source_folder_permissions,denied.resource());
        }
    }

    @Test public void explicitlyRequestedGuestAndAnonymousStillWork()throws Exception{
        for(String username:new String[]{"","guest","Guest","GUEST"}){
            SmbSource.requireIdentity(username,false,true);
            SmbSource.requireIdentity(username,true,false);
            SmbSource.requireIdentity(username,false,false);
        }
    }
}
