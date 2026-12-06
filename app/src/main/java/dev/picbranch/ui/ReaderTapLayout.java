package dev.picbranch.ui;

/** The normalized reader hit areas, shared by gesture handling and the settings diagrams. */
public enum ReaderTapLayout {
    SIDES("sides",false,new float[]{1f/3f,2f/3f},Action.PREVIOUS,Action.TOOLS,Action.NEXT),
    FORWARD("forward",false,new float[]{.28f},Action.PREVIOUS,Action.NEXT),
    REVERSE("reverse",false,new float[]{1f/3f,2f/3f},Action.NEXT,Action.TOOLS,Action.PREVIOUS),
    VERTICAL("vertical",true,new float[]{1f/3f,2f/3f},Action.PREVIOUS,Action.TOOLS,Action.NEXT),
    TOOLS("tools",Action.TOOLS),
    ZOOM("zoom",Action.ZOOM),
    NEXT("next",Action.NEXT),
    PREVIOUS("prev",Action.PREVIOUS),
    NONE("none",Action.NONE);

    public enum Action { PREVIOUS, NEXT, TOOLS, ZOOM, NONE }

    private static final ReaderTapLayout[] LAYOUTS=values();
    private final String key;
    private final boolean vertical;
    private final float[] dividers;
    private final Action[] actions;

    ReaderTapLayout(String key,Action action){this(key,false,new float[0],action);}

    ReaderTapLayout(String key,boolean vertical,float[] dividers,Action... actions){
        this.key=key;
        this.vertical=vertical;
        this.dividers=dividers;
        this.actions=actions;
    }

    public static ReaderTapLayout of(String key){
        for(ReaderTapLayout layout:LAYOUTS)if(layout.key.equals(key))return layout;
        return NONE;
    }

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
}
