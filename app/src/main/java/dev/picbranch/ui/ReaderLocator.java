package dev.picbranch.ui;

import android.os.Bundle;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** Resolves stable image IDs off the UI thread and discards obsolete restore requests. */
final class ReaderLocator {
    interface Position { int find(String id)throws IOException; }
    record Result(int photo,int grid,boolean available){}

    private final Executor worker,main;
    private final Position position;
    private boolean opening;
    private volatile boolean closed;
    private volatile long restoreRequest;

    ReaderLocator(Executor worker,Executor main,Position position){
        this.worker=worker;
        this.main=main;
        this.position=position;
    }

    boolean opening(){return opening;}

    void open(String id,Consumer<Result> callback){
        opening=true;
        worker.execute(()->{
            if(closed)return;
            Result result=lookup(id,null);
            main.execute(()->{
                opening=false;
                if(!closed)callback.accept(result);
            });
        });
    }

    void restore(Anchor anchor,boolean includeGrid,Consumer<Result> callback){
        long request=++restoreRequest;
        worker.execute(()->{
            if(closed || request!=restoreRequest)return;
            Result result=lookup(anchor.viewer?anchor.viewId:null,includeGrid?anchor.gridId:null);
            main.execute(()->{
                if(!closed && request==restoreRequest)callback.accept(result);
            });
        });
    }

    private Result lookup(String photo,String grid){
        try{return new Result(photo==null?-1:position.find(photo),grid==null?-1:position.find(grid),true);}
        catch(IOException | RuntimeException unavailable){return new Result(-1,-1,false);}
    }

    void cancelRestore(){restoreRequest++;}

    void close(){closed=true;cancelRestore();}

    static final class Anchor {
        final boolean viewer;
        final String gridId,viewId;
        final int gridIndex,viewIndex,offset;

        Anchor(boolean viewer,String gridId,int gridIndex,int offset,String viewId,int viewIndex){
            this.viewer=viewer;
            this.gridId=gridId;
            this.gridIndex=gridIndex;
            this.offset=offset;
            this.viewId=viewId;
            this.viewIndex=viewIndex;
        }

        Anchor(Bundle state){
            this(state.getBoolean("viewer"),state.getString("gridId"),state.getInt("gridIndex"),
                    state.getInt("offset"),state.getString("viewId"),state.getInt("viewIndex"));
        }

        void save(Bundle state){
            state.putBoolean("viewer",viewer);
            state.putString("gridId",gridId);
            state.putInt("gridIndex",gridIndex);
            state.putInt("offset",offset);
            state.putString("viewId",viewId);
            state.putInt("viewIndex",viewIndex);
        }
    }
}
