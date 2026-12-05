package dev.picbranch;

import android.content.SharedPreferences;

/** Keeps each presentation's name and detail presets together. */
record DisplayFonts(Size thumbnails,Size list) {
    record Size(int title,int detail) {
        Size{
            title=DisplayTextSize.NAME.clamp(title);
            detail=DisplayTextSize.DETAIL.clamp(detail);
        }
    }

    private static final Size DEFAULT_SIZE=new Size(DisplayTextSize.NAME.defaultSp,DisplayTextSize.DETAIL.defaultSp);
    static final DisplayFonts DEFAULT=new DisplayFonts(DEFAULT_SIZE,DEFAULT_SIZE);

    Size forMode(boolean grid){return grid?thumbnails:list;}

    DisplayFonts withMode(boolean grid,Size value){return grid?new DisplayFonts(value,list):new DisplayFonts(thumbnails,value);}

    static DisplayFonts read(SharedPreferences store,String title,String detail){
        Size prior=new Size(store.getInt(title,DEFAULT_SIZE.title),store.getInt(detail,DEFAULT_SIZE.detail));
        return new DisplayFonts(readMode(store,title,detail,"Grid",prior),readMode(store,title,detail,"List",prior));
    }

    private static Size readMode(SharedPreferences store,String title,String detail,String suffix,Size prior){
        return new Size(store.getInt(title+suffix,prior.title),store.getInt(detail+suffix,prior.detail));
    }

    SharedPreferences.Editor write(SharedPreferences.Editor edit,String title,String detail){
        return writeMode(writeMode(edit,title,detail,true,thumbnails),title,detail,false,list);
    }

    static SharedPreferences.Editor writeMode(SharedPreferences.Editor edit,String title,String detail,boolean grid,Size size){
        String suffix=grid?"Grid":"List";
        return edit.putInt(title+suffix,size.title).putInt(detail+suffix,size.detail);
    }
}
