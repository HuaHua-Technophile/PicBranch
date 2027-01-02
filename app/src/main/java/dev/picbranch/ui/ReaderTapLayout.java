package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.R;

/** The normalized reader hit areas, shared by gesture handling and the settings diagrams. */
public enum ReaderTapLayout {
    SIDES("sides",R.string.pb_settings_tap_sides,false,new float[]{1f/3f,2f/3f},Action.PREVIOUS,Action.TOOLS,Action.NEXT),
    FORWARD("forward",R.string.pb_settings_tap_forward,false,new float[]{.28f},Action.PREVIOUS,Action.NEXT),
    REVERSE("reverse",R.string.pb_settings_tap_reverse,false,new float[]{1f/3f,2f/3f},Action.NEXT,Action.TOOLS,Action.PREVIOUS),
    VERTICAL("vertical",R.string.pb_settings_tap_vertical,true,new float[]{1f/3f,2f/3f},Action.PREVIOUS,Action.TOOLS,Action.NEXT),
    TOOLS("tools",R.string.pb_settings_tap_toolbar,Action.TOOLS),
    ZOOM("zoom",R.string.pb_settings_tap_zoom,Action.ZOOM),
    NEXT("next",R.string.pb_settings_next_image,Action.NEXT),
    PREVIOUS("prev",R.string.pb_settings_previous_image,Action.PREVIOUS),
    NONE("none",R.string.pb_settings_do_nothing,Action.NONE),
    CUSTOM("grid",R.string.tap_grid,Action.NONE);

    public enum Action {
        PREVIOUS('p',R.string.pb_settings_previous_image), NEXT('n',R.string.tap_next_default),
        TOOLS('t',R.string.pb_settings_tap_toolbar), ZOOM('z',R.string.pb_settings_tap_zoom),
        NONE('-',R.string.pb_settings_do_nothing), INFO('i',R.string.pb_reader_exif_info),
        FAVORITE('f',R.string.tap_favorite),
        ORDERED_NEXT('o',R.string.tap_next_ordered), RANDOM_NEXT('q',R.string.tap_next_random),
        SHUFFLE('h',R.string.tap_shuffle_toggle),
        SEND('s',R.string.pb_reader_send,R.drawable.ic_reader_send),
        RENAME('r',R.string.pb_reader_rename,R.drawable.ic_visual_rename),
        LEFT('l',R.string.pb_reader_rotate_left,R.drawable.ic_reader_rotate_left),
        RIGHT('u',R.string.pb_reader_rotate_right,R.drawable.ic_reader_rotate_right),
        EFFECTS('e',R.string.pb_reader_effects,R.drawable.ic_settings_image_adjustments),
        SLIDESHOW('a',R.string.pb_settings_slideshow,R.drawable.ic_reader_play),
        BACK('b',R.string.pb_action_back,R.drawable.ic_explorer_back),
        DELETE('d',R.string.pb_reader_delete,R.drawable.ic_visual_delete);

        final char code;
        final int label;
        public final int icon;
        Action(char code,int label){this(code,label,0);}
        Action(char code,int label,int icon){this.code=code;this.label=label;this.icon=icon;}
        boolean deferDouble(){return !turnsPage() && this!=ZOOM && this!=TOOLS && this!=NONE;}
        boolean turnsPage(){return this==PREVIOUS || this==NEXT || this==ORDERED_NEXT || this==RANDOM_NEXT;}
    }

    private static final ReaderTapLayout[] LAYOUTS=values();
    private final String key;
    private final int labelId;
    private final boolean vertical;
    private final float[] dividers;
    private final Action[] actions;

    ReaderTapLayout(String key,int labelId,Action action){this(key,labelId,false,new float[0],action);}

    ReaderTapLayout(String key,int labelId,boolean vertical,float[] dividers,Action... actions){
        this.key=key;
        this.labelId=labelId;
        this.vertical=vertical;
        this.dividers=dividers;
        this.actions=actions;
    }

    public static ReaderTapLayout of(String key){
        if(isGrid(key))return CUSTOM;
        for(ReaderTapLayout layout:LAYOUTS)if(layout.key.equals(key))return layout;
        return NONE;
    }

    // Stored codes are independent of enum ordinals and localized labels.
    private static final Action[] GRID_ACTIONS=Action.values();
    private static Action decode(char code){
        for(Action action:GRID_ACTIONS)if(action.code==code)return action;
        return null;
    }
    static boolean isGrid(String key){
        if(key==null || key.length()!=14 || !key.startsWith("grid:"))return false;
        for(int i=5;i<14;i++)if(decode(key.charAt(i))==null)return false;
        return true;
    }
    static String encode(Action[] cells){
        if(cells.length!=9)throw new IllegalArgumentException();
        StringBuilder key=new StringBuilder("grid:");
        for(Action action:cells)key.append(action.code);
        return key.toString();
    }
    private static int axis(float value){return value<1f/3f?0:value<2f/3f?1:2;}
    public static Action resolve(String key,float x,float y){
        if(!isGrid(key))return of(key).hit(x,y);
        return decode(key.charAt(5+3*axis(y)+axis(x)));
    }
    static boolean immediate(String single,String twice,float x,float y){
        // Explicit double-tap assignments must stay reachable in every custom cell.
        if(isGrid(single)||isGrid(twice))
            return resolve(single,x,y).turnsPage() && resolve(twice,x,y)==Action.NONE;
        return of(single).turnsImmediately(x,y,of(twice));
    }

    public static String[] labels(){
        String[] labels=new String[LAYOUTS.length];
        for(int i=0;i<labels.length;i++)labels[i]=LAYOUTS[i].label();
        return labels;
    }

    static ReaderTapLayout at(int index){return LAYOUTS[index];}
    String key(){return key;}
    public String label(){return text(labelId);}
    public boolean vertical(){return vertical;}
    public int zones(){return actions.length;}
    public Action action(int zone){return actions[zone];}
    public float end(int zone){return zone==dividers.length?1f:dividers[zone];}

    Action hit(float x,float y){
        float coordinate=vertical?y:x;
        if(dividers.length==0 || coordinate<dividers[0])return actions[0];
        if(dividers.length==1 || coordinate>dividers[1])return actions[actions.length-1];
        return actions[1];
    }

    boolean turnsImmediately(float x,float y,ReaderTapLayout doubleTap){
        if(!hit(x,y).turnsPage())return false;
        Action competing=doubleTap.hit(x,y);
        if(competing==Action.NONE)return true;
        // A page zone can give up double-tap arbitration when that same double-tap action
        // still has a reachable region that is not already reserved for single-tap paging.
        for(int single=0;single<zones();single++){
            if(action(single).turnsPage())continue;
            for(int twice=0;twice<doubleTap.zones();twice++){
                if(doubleTap.action(twice)!=competing)continue;
                if(vertical!=doubleTap.vertical || start(single)<doubleTap.end(twice)
                        && doubleTap.start(twice)<end(single))return true;
            }
        }
        return false;
    }

    private float start(int zone){return zone==0?0:dividers[zone-1];}
}
