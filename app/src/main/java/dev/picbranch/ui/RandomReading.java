package dev.picbranch.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

/** A lazy Fisher-Yates deck with stable-ID back and forward history. */
final class RandomReading {
    private final Random random;
    private final HashMap<Integer,Integer> swaps=new HashMap<>();
    private final ArrayList<String> history=new ArrayList<>();
    private int remaining, size, cursor=-1;
    RandomReading() { this(new Random()); }
    RandomReading(Random random) { this.random=random; }
    void reset(int count,int current,String id) {
        size=count; remaining=count; swaps.clear(); history.clear(); cursor=-1;
        if(id!=null) visit(id);
        exclude(current);
    }
    private void exclude(int current) {
        if(current<0 || current>=remaining)return;
        if(current!=remaining-1)swaps.put(current,remaining-1);
        remaining--;
    }
    int draw(int count,int current,boolean loop) {
        if(size!=count || remaining==0 && loop) {
            size=count; remaining=count; swaps.clear(); exclude(current);
        }
        while(remaining>0) {
            int i=random.nextInt(remaining);
            int v=swaps.getOrDefault(i,i), last=--remaining;
            int tail=swaps.getOrDefault(last,last);
            swaps.remove(last);
            if(i!=last)swaps.put(i,tail);
            if(v!=current)return v;
        }
        return -1;
    }
    String peekHistory(int direction) {
        int next=cursor+direction;
        if(next<0 || next>=history.size())return null;
        return history.get(next);
    }
    String history(int direction) {
        String id=peekHistory(direction);if(id!=null)cursor+=direction;return id;
    }
    void prepend(String id) {
        if(id==null || startsAt(id))return;
        if(cursor>0) {visit(id);return;}
        history.add(0,id);cursor=0;
        if(history.size()>256)history.remove(history.size()-1);
    }
    void visit(String id) {
        if(id==null || cursor>=0 && history.get(cursor).equals(id))return;
        while(history.size()>cursor+1)history.remove(history.size()-1);
        if(history.size()>=256){history.remove(0);cursor--;}
        history.add(id);cursor++;
    }
    boolean startsAt(String id) { return cursor>=0 && history.get(cursor).equals(id); }
    static final class History {
        final ArrayList<String> ids;
        final int cursor;
        History(ArrayList<String> ids,int cursor){this.ids=ids;this.cursor=cursor;}
    }
    History snapshot() {
        ArrayList<String> ids=new ArrayList<>();
        int start=Math.max(0,cursor-31), chars=0, saved=-1;
        for(int i=start;i<history.size() && ids.size()<48;i++){
            String id=history.get(i);
            if(id.length()>1024 || chars+id.length()>12000)break;
            if(i==cursor)saved=ids.size();
            ids.add(id);chars+=id.length();
        }
        return new History(ids,saved);
    }
    void restore(ArrayList<String> ids,int index) {
        if(ids==null || index<0 || index>=ids.size() || ids.size()>48)return;
        history.clear();history.addAll(ids);cursor=index;
    }
}
