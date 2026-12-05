package dev.picbranch;

import android.content.Context;

public final class HistoryTestData {
    private HistoryTestData(){}

    public static void removeVisit(Context context,String source,String id){
        App.get(context).history().remove(source,id);
    }
}
