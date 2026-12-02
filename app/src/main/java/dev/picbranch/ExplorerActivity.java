package dev.picbranch;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.ui.AlbumCover;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.PageWindow;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The same album browser is used from both presentations of the shelf. */
public final class ExplorerActivity extends BranchActivity {
    private final ArrayList<Folder> trail=new ArrayList<>();
    private final ThreadPoolExecutor loader=new ThreadPoolExecutor(1,1,5,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
    private final Runnable changed=this::catalogChanged;
    private final Runnable read=this::readDirectory;
    private Catalog catalog;
    private Prefs prefs;
    private String key;
    private RecyclerView files;
    private GridLayoutManager layout;
    private Rows adapter;
    private PageWindow rows;
    private TextView title,path,status,empty;
    private Button mode,refresh,all;
    private int motion,restoreSequence;
    private volatile int request;
    private boolean active,listMode,pendingAnchor,loading,readAgain,resolved;
    private long lastRevision=Long.MIN_VALUE;
    private boolean readPosted;
    private BackHandler back;

    private static final class Folder {
        final String id,name;
        final boolean flat;
        int position,offset;
        String anchor;
        boolean anchorFolder;
        Folder(String id,String name){this(id,name,false);}
        Folder(String id,String name,boolean flat){this.id=id;this.name=name;this.flat=flat;}
        Folder(Bundle b){
            this(b.getString("id"),b.getString("name"),b.getBoolean("flat"));position=b.getInt("position");offset=b.getInt("offset");
            anchor=b.getString("anchor");anchorFolder=b.getBoolean("folder");
        }
        Bundle save(){
            Bundle b=new Bundle();b.putString("id",id);b.putString("name",name);b.putInt("position",position);
            b.putInt("offset",offset);b.putString("anchor",anchor);b.putBoolean("folder",anchorFolder);b.putBoolean("flat",flat);return b;
        }
    }
    @android.annotation.TargetApi(33)
    private static final class BackHandler {
        private final android.window.OnBackInvokedDispatcher dispatcher;
        private final android.window.OnBackInvokedCallback callback;
        private boolean enabled;
        BackHandler(ExplorerActivity a){dispatcher=a.getOnBackInvokedDispatcher();callback=a::goBack;}
        void enable(boolean next){
            if(enabled==next)return;enabled=next;
            if(next)dispatcher.registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
            else dispatcher.unregisterOnBackInvokedCallback(callback);
        }
    }
    private Folder folder(){return trail.get(trail.size()-1);}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);key=getIntent().getStringExtra("key");
        if(key==null){finish();return;}
        String label=getIntent().getStringExtra("label");
        if(saved!=null){
            ArrayList<Bundle> folders=saved.getParcelableArrayList("trail");
            if(folders!=null)for(Bundle f:folders)trail.add(new Folder(f));
        }
        if(trail.isEmpty())trail.add(new Folder(null,label==null?"画册":label));
        catalog=App.get(this).catalog();prefs=new Prefs(this);listMode=prefs.grid().equals("list");
        visited=saved!=null && catalog.state(key)!=null;
        if(android.os.Build.VERSION.SDK_INT>=33)back=new BackHandler(this);
        Appearance.systemBars(this,false);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(ink(R.color.pb_background));
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i.consumeSystemWindowInsets();});
        GlassPane.Scene scene=new GlassPane.Scene(this);
        root.addView(scene,-1,-1);
        View wash=new View(this);wash.setBackground(Appearance.wash(this));scene.addView(wash,-1,dp(230));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0,dp(52),0,0);scene.addView(body,-1,-1);
        GlassPane header=new GlassPane(this,0);
        header.backdrop(scene);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button up=button("‹",this::goBack);up.setTextSize(28);up.setContentDescription("返回");
        header.addView(up,dp(46),dp(52));
        title=text(20,R.color.pb_text);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        mode=button("",this::toggleMode);header.addView(mode);
        refresh=button("刷新",()->{Catalog.State s=catalog.state(key);if(s!=null&&s.scanning)catalog.cancel(key);else catalog.refresh(key);});
        header.addView(refresh);
        root.addView(header,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(body.getPaddingTop()!=b-t)body.setPadding(0,b-t,0,0);
        });
        path=text(13,R.color.pb_secondary);path.setContentDescription("当前位置");path.setEllipsize(TextUtils.TruncateAt.START);
        path.setPadding(dp(12),dp(7),dp(6),dp(1));
        LinearLayout breadcrumb=new LinearLayout(this);breadcrumb.setGravity(Gravity.CENTER_VERTICAL);
        breadcrumb.addView(path,new LinearLayout.LayoutParams(0,-2,1));
        all=button("全部图片",()->{remember();trail.add(new Folder(null,"全部图片",true));newWindow();chrome();readDirectory();});
        all.setContentDescription("查看画册所有子目录的图片");breadcrumb.addView(all);body.addView(breadcrumb);
        status=text(12,R.color.pb_secondary);status.setPadding(dp(12),0,dp(12),dp(7));body.addView(status);
        empty=text(15,R.color.pb_secondary);empty.setGravity(Gravity.CENTER);empty.setSingleLine(false);
        body.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        files=new RecyclerView(this);files.setPadding(dp(4),0,dp(4),dp(4));files.setClipToPadding(false);files.setItemAnimator(null);
        layout=new GridLayoutManager(this,1);files.setLayoutManager(layout);adapter=new Rows();files.setAdapter(adapter);
        files.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(r-l!=or-ol)files.post(()->{if(!isDestroyed())layout.setSpanCount(columns());});
        });
        files.addOnScrollListener(new RecyclerView.OnScrollListener(){
            @Override public void onScrollStateChanged(RecyclerView r,int state){if(state==RecyclerView.SCROLL_STATE_DRAGGING){motion++;pendingAnchor=false;}}
        });
        body.addView(files,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        newWindow();chrome();
    }
    private void newWindow(){
        request++;loading=false;readAgain=false;restoreSequence++;
        files.removeCallbacks(read);readPosted=false;resolved=false;
        loader.getQueue().clear();if(rows!=null)rows.close();
        Folder scope=folder();
        rows=new PageWindow((offset,limit)->page(scope,offset,limit),(first,size)->adapter.notifyItemRangeChanged(first,size));
        pendingAnchor=true;adapter.notifyDataSetChanged();
    }
    private List<Entry> page(Folder scope,int offset,int limit){
        return scope.flat?catalog.page(key,offset,limit):catalog.children(key,scope.id,offset,limit);
    }
    @Override protected void onStart(){
        super.onStart();if(rows==null)return;
        active=true;catalog.listen(changed);
        boolean media=key.startsWith("media.");
        if(media || catalog.state(key)==null || !visited){catalog.enter(key);visited=true;}
        if(listMode!=prefs.grid().equals("list")){listMode=prefs.grid().equals("list");layout.setSpanCount(columns());adapter.notifyDataSetChanged();}
        chrome();readDirectory();
    }
    private boolean visited;
    @Override protected void onStop(){
        if(rows!=null){
            remember();pendingAnchor=true;active=false;request++;restoreSequence++;loading=false;readAgain=false;
            loader.getQueue().clear();catalog.unlisten(changed);files.removeCallbacks(read);readPosted=false;
            if(key.startsWith("media.")){newWindow();chrome();}
        }
        super.onStop();
    }
    @Override protected void onDestroy(){
        if(back!=null)back.enable(false);if(rows!=null)rows.close();loader.shutdownNow();super.onDestroy();
    }
    private void remember(){
        if(pendingAnchor || rows==null)return;
        int i=layout.findFirstVisibleItemPosition();if(i<0)return;View v=layout.findViewByPosition(i);
        Folder f=folder();f.position=i;f.offset=v==null?0:layout.getDecoratedTop(v)-files.getPaddingTop();
        Entry item=rows.peek(i);if(item!=null){f.anchor=item.id;f.anchorFolder=item.directory;}else f.anchor=null;
    }
    @Override protected void onSaveInstanceState(Bundle out){
        if(rows!=null)remember();ArrayList<Bundle> state=new ArrayList<>();for(Folder f:trail)state.add(f.save());
        out.putParcelableArrayList("trail",state);super.onSaveInstanceState(out);
    }
    private void catalogChanged(){
        Catalog.State state=catalog.state(key);if(!active || state==null || state.revision==lastRevision)return;
        lastRevision=state.revision;chrome();
        if(!state.scanning){files.removeCallbacks(read);readPosted=false;readDirectory();}
        else if(!readPosted){readPosted=true;files.postDelayed(read,160);}
    }
    private void readDirectory(){
        readPosted=false;if(!active)return;
        // Publish an in-flight read even if the same folder received another scan batch.
        // Coalesce those notifications into one follow-up rather than starving a slow source.
        if(loading){readAgain=true;return;}loading=true;
        remember();Folder f=folder();int version=request,gesture=motion,position=f.position,offset=f.offset;
        boolean idle=files.getScrollState()==RecyclerView.SCROLL_STATE_IDLE;
        String anchor=f.anchor;boolean anchorIsDir=f.anchorFolder;
        loader.getQueue().clear();
        loader.execute(()->{
            if(version!=request)return;
            try{
                int total=f.flat?catalog.indexedCount(key):catalog.childCount(key,f.id);
                int found=anchor==null?-1:f.flat?catalog.position(key,anchor):catalog.childPosition(key,f.id,anchor,anchorIsDir);
                int restore=Math.max(0,Math.min(Math.max(0,total-1),found<0?position:found));
                int first=restore/PageWindow.BLOCK*PageWindow.BLOCK;
                List<Entry> entries=total==0?Collections.emptyList():page(f,first,PageWindow.BLOCK);
                runOnUiThread(()->{
                    if(!active || version!=request)return;
                    resolved=true;rows.replace(total,first,entries);adapter.notifyDataSetChanged();chrome();
                    if(total>0 && idle && motion==gesture && files.getScrollState()==RecyclerView.SCROLL_STATE_IDLE)
                        restoreAfterLayout(restore,offset);
                    finishRead();
                });
            }catch(RuntimeException err){runOnUiThread(()->{if(active && request==version){
                status.setText("目录读取失败，可点刷新重试");finishRead();
            }});}
        });
    }
    private void finishRead(){
        loading=false;
        if(readAgain){
            readAgain=false;files.removeCallbacks(read);readPosted=true;files.postOnAnimation(read);
        }
    }
    private void restoreAfterLayout(int pos,int offset){
        pendingAnchor=true;
        int sequence=++restoreSequence;
        folder().position=pos;folder().offset=offset;
        layout.scrollToPositionWithOffset(pos,offset);
        files.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(files.getViewTreeObserver().isAlive())files.getViewTreeObserver().removeOnPreDrawListener(this);
                if(active && sequence==restoreSequence)pendingAnchor=false;
                return true;
            }
        });
    }
    private void enter(Entry e){
        if(e.directory){remember();trail.add(new Folder(e.id,e.name));newWindow();chrome();readDirectory();}
        else startActivity(new Intent(this,GalleryActivity.class).putExtra("key",key).putExtra("label",trail.get(0).name)
                .putExtra("openId",e.id).putExtra("fromExplorer",true));
    }
    @Override public void onBackPressed(){goBack();}
    private void goBack(){
        if(trail.size()<=1){finish();return;}
        trail.remove(trail.size()-1);newWindow();chrome();readDirectory();
    }
    private int columns(){return listMode?1:Math.max(1,Math.min(14,(files.getWidth()-dp(8))/dp(110)));}
    private void toggleMode(){
        remember();listMode=!listMode;prefs.setGrid(listMode?"list":"grid");
        layout.setSpanCount(columns());adapter.notifyDataSetChanged();chrome();
        restoreAfterLayout(folder().position,folder().offset);
    }
    private void chrome(){
        title.setText(folder().name);StringBuilder where=new StringBuilder();
        for(Folder f:trail){
            if(f.flat){where.setLength(0);where.append(trail.get(0).name);}
            if(where.length()>0)where.append(" / ");where.append(f.name);
        }
        all.setVisibility(!folder().flat && !key.startsWith("media.")?View.VISIBLE:View.GONE);
        path.setText(where.toString());if(back!=null)back.enable(trail.size()>1);
        int n=rows==null?0:rows.size();Catalog.State s=catalog.state(key);
        boolean scanning=s!=null&&s.scanning;
        String message=s==null?"读取目录中":s.status;
        status.setText(resolved?n+" 项  ·  "+message:"正在读取目录…");
        empty.setText(scanning||!resolved?"正在读取目录…":"此目录暂无可显示的项目");
        empty.setVisibility(n==0?View.VISIBLE:View.GONE);files.setVisibility(n==0?View.GONE:View.VISIBLE);
        mode.setText(listMode?"缩略图":"列表");mode.setContentDescription(listMode?"切换为缩略图":"切换为文件列表");
        files.setContentDescription(listMode?"资源管理器列表":"资源管理器缩略图");refresh.setText(scanning?"取消":"刷新");
    }
    private Button button(String label,Runnable action){
        Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setText(label);b.setAllCaps(false);
        b.setTextColor(ink(R.color.pb_accent));b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));b.setOnClickListener(v->action.run());return b;
    }
    private TextView text(int sp,int color){TextView t=new TextView(this);t.setTextSize(sp);t.setTextColor(ink(color));
        t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private final class Tile extends LinearLayout {
        final boolean line;
        Tile(boolean line){super(ExplorerActivity.this);this.line=line;}
        @Override protected void onMeasure(int w,int h){
            if(!line)h=MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w),MeasureSpec.EXACTLY);
            super.onMeasure(w,h);
        }
    }
    private final class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;final TextView name,detail;Entry bound;
        Holder(Tile tile){
            super(tile);boolean line=tile.line;tile.setFocusable(true);tile.setGravity(Gravity.CENTER_VERTICAL);
            tile.setOrientation(line?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
            tile.setPadding(dp(3),dp(3),dp(3),dp(3));
            icon=new ImageView(ExplorerActivity.this);icon.setBackgroundColor(ink(R.color.pb_placeholder));
            tile.addView(icon,line?new LinearLayout.LayoutParams(dp(66),dp(56)):new LinearLayout.LayoutParams(-1,0,1));
            LinearLayout labels=new LinearLayout(ExplorerActivity.this);labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(dp(line?10:3),dp(2),dp(3),dp(2));name=text(line?16:13,R.color.pb_text);detail=text(12,R.color.pb_secondary);
            labels.addView(name);if(line)labels.addView(detail);tile.addView(labels,new LinearLayout.LayoutParams(line?0:-1,-2,line?1:0));
            tile.setOnClickListener(v->{if(bound!=null && getBindingAdapterPosition()!=RecyclerView.NO_POSITION)enter(bound);});
        }
        void bind(Entry e){
            bound=e;name.setText(e==null?"":e.name);
            if(e==null){detail.setText("");itemView.setContentDescription(null);AlbumCover.clear(ExplorerActivity.this,icon);icon.setImageDrawable(null);return;}
            detail.setText(e.directory?"文件夹":e.size>=0?Formatter.formatShortFileSize(ExplorerActivity.this,e.size):"图片");
            itemView.setContentDescription(e.name+(e.directory?"，文件夹":"，图片"));
            if(e.directory){
                AlbumCover.clear(ExplorerActivity.this,icon);icon.setScaleType(ImageView.ScaleType.CENTER);icon.setImageResource(R.drawable.ic_explorer_folder);
            }else{
                icon.setScaleType(ImageView.ScaleType.CENTER_CROP);Catalog.State state=catalog.state(key);
                AlbumCover.show(ExplorerActivity.this,icon,key,e,state==null?0:state.generation);
            }
        }
    }
    private final class Rows extends RecyclerView.Adapter<Holder>{
        @Override public int getItemCount(){return rows==null?0:rows.size();}
        @Override public int getItemViewType(int index){return listMode?1:0;}
        @Override public Holder onCreateViewHolder(ViewGroup parent,int type){return new Holder(new Tile(type==1));}
        @Override public void onBindViewHolder(Holder h,int pos){h.bind(rows.get(pos));}
        @Override public void onViewRecycled(Holder h){AlbumCover.clear(ExplorerActivity.this,h.icon);h.bound=null;}
    }
}
