package dev.picbranch.source;

import dev.picbranch.index.ScanMeasurement;

/** Host fixture on an isolated, fixed loopback port. No filesystem operations on the server. */
public final class ScanFixtureBenchmark {
    static String run(int port,int samples,java.util.function.Consumer<String> progress)throws Exception{
        try(SmbSource source=new SmbSource(new SmbEndpoint("127.0.0.1",port,"GALLERY","album","","fixture",
                "local-fixture".toCharArray()),SmbSource.config().build())){
            return ScanMeasurement.measure(source,samples,progress);
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=0)throw new IllegalArgumentException("No arguments permitted");
        System.out.print(run(18448,5,msg->{}));
    }
}
