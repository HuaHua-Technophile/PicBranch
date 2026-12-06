package dev.picbranch.core;

import java.io.IOException;

/** An error that can be formatted in the current app language when shown. */
public class LocalizedIOException extends IOException {
    private final int resource;
    private final Object[] arguments;

    public LocalizedIOException(int resource,Object... arguments){
        this(resource,null,arguments);
    }

    public LocalizedIOException(int resource,Throwable cause,Object... arguments){
        super(cause);
        this.resource=resource;
        this.arguments=arguments.clone();
    }

    protected LocalizedIOException(String diagnostic){
        super(diagnostic);
        resource=0;
        arguments=new Object[0];
    }

    public final int resource(){return resource;}
    public final Object[] arguments(){return arguments.clone();}
}
