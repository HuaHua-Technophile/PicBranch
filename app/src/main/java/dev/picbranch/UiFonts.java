package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/** Typeface choice belongs to this app; user-selected files are copied once under its private storage. */
public final class UiFonts {
    private UiFonts(){}
    private static final long LIMIT=32L*1024*1024;
    private static Typeface current;
    private static String loaded;
    private static long selectionRevision;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("interface-font",Context.MODE_PRIVATE);}
    public static String choice(Context c){return prefs(c).getString("choice","system");}
    static boolean hasCustom(Context c){return custom(c).isFile();}
    private static File custom(Context c){
        return new File(c.getFilesDir(),prefs(c).getString("file","unused-font"));
    }
    static synchronized void select(Context c,String option){
        if(!option.equals("system") && !option.equals("serif") && !option.equals("monospace") &&
                !(option.equals("custom")&&hasCustom(c))) return;
        selectionRevision++;
        prefs(c).edit().putString("choice",option).apply();
    }
    static synchronized long beginImport(){return ++selectionRevision;}
    static synchronized boolean isCurrentImport(long revision){return revision==selectionRevision;}
    static synchronized void reset(Context c){
        selectionRevision++;
        prefs(c).edit().remove("choice").apply();
    }
    static void importFont(Context c,Uri uri) throws IOException {importFont(c,uri,beginImport());}
    static void importFont(Context c,Uri uri,long revision) throws IOException {
        if(!isCurrentImport(revision))return;
        File file=new File(c.getFilesDir(),"font-"+UUID.randomUUID()+".ttf");
        boolean installed=false;
        try {
            try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(file)){
                if(in==null)throw new IOException(text(R.string.pb_settings_font_open_failed));
                byte[] buffer=new byte[16384];int n;long total=0;
                while((n=in.read(buffer))!=-1){
                    if((total+=n)>LIMIT)throw new IOException(text(R.string.pb_settings_font_size_error));
                    out.write(buffer,0,n);
                }
            }
            try(java.io.DataInputStream stream=new java.io.DataInputStream(new FileInputStream(file))){
                int magic=stream.readInt();
                if(magic!=0x00010000 && magic!=0x4F54544F && magic!=0x74746366 && magic!=0x74727565)
                    throw new IOException(text(R.string.pb_settings_font_pick_formats));
            }
            Typeface parsed=new Typeface.Builder(file).build();
            if(parsed==null)throw new IOException(text(R.string.pb_settings_font_parse_failed));
            synchronized(UiFonts.class){
                if(revision!=selectionRevision)return;
                File old=custom(c);
                if(!prefs(c).edit().putString("file",file.getName()).putString("choice","custom").commit())
                    throw new IOException(text(R.string.pb_settings_font_save_error));
                installed=true; loaded=null;
                if(old.getName().startsWith("font-") && !old.equals(file))old.delete();
            }
        } finally {if(!installed)file.delete();}
    }
    private static synchronized Typeface face(Context c,String name){
        if(!name.equals(loaded)){
            current=name.equals("system")?null:name.equals("custom")?new Typeface.Builder(custom(c)).build():
                    Typeface.create(name,Typeface.NORMAL);
            loaded=name;
        }
        return current;
    }
    private static final class Stamp {Typeface original,applied;String key;}
    private static void apply(View v,Typeface face,String key){
        if(v instanceof TextView){
            TextView text=(TextView)v;
            if(text.getTransformationMethod() instanceof PasswordTransformationMethod)return;
            Stamp stamp=(Stamp)v.getTag(R.id.pb_font_state);
            if(stamp==null && face==null)return;
            if(stamp==null){stamp=new Stamp();v.setTag(R.id.pb_font_state,stamp);}
            Typeface before=text.getTypeface();
            if(stamp.applied!=before || stamp.key==null)stamp.original=before;
            if(key.equals(stamp.key) && before==stamp.applied)return;
            stamp.key=key;
            stamp.applied=face==null?stamp.original:Typeface.create(face,stamp.original==null?Typeface.NORMAL:stamp.original.getStyle());
            if(before!=stamp.applied)text.setTypeface(stamp.applied);
        }else if(v instanceof RecyclerView list){
            RowFonts rows=(RowFonts)list.getTag(R.id.pb_font_rows);
            if(rows==null){
                if(face==null)return;
                rows=new RowFonts();
                list.setTag(R.id.pb_font_rows,rows);
                rows.update(list,face,key);
                list.addOnChildAttachStateChangeListener(rows);
                return;
            }
            rows.update(list,face,key);
        }else if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)apply(g.getChildAt(i),face,key);
        }
    }

    /** Fonts for a subtree inserted into a row that is already attached. */
    static void styleInserted(View view){
        for(ViewParent parent=view.getParent();parent instanceof View node;parent=node.getParent()){
            if(node instanceof RecyclerView){
                if(node.getTag(R.id.pb_font_rows) instanceof RowFonts rows)rows.onChildViewAttachedToWindow(view);
                return;
            }
        }
    }

    private static final class RowFonts implements RecyclerView.OnChildAttachStateChangeListener {
        private Typeface face;
        private String key;

        void update(RecyclerView list,Typeface face,String key){
            if(face==this.face && key.equals(this.key))return;
            this.face=face;
            this.key=key;
            for(int i=0;i<list.getChildCount();i++)apply(list.getChildAt(i),face,key);
        }

        @Override public void onChildViewAttachedToWindow(View view){apply(view,face,key);}
        @Override public void onChildViewDetachedFromWindow(View view){}
    }
    public static void watch(Window w){
        if(w==null)return;
        View root=w.getDecorView();
        if(root.getTag(R.id.pb_font_watch)!=null)return;
        Runnable update=new Runnable(){
            boolean previouslyCustom;
            public void run(){
                String name=choice(root.getContext());boolean custom=!name.equals("system");
                if(custom || previouslyCustom)apply(root,face(root.getContext(),name),
                        custom && name.equals("custom")?custom(root.getContext()).getName():name);
                previouslyCustom=custom;
            }
        };
        root.setTag(R.id.pb_font_watch,update);
        root.getViewTreeObserver().addOnGlobalLayoutListener(update::run);root.post(update);
    }
    static void refresh(Window window){
        watch(window);((Runnable)window.getDecorView().getTag(R.id.pb_font_watch)).run();
    }
}
