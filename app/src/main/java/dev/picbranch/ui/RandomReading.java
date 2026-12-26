package dev.picbranch.ui;

import java.util.ArrayList;
import java.util.Random;

/** A fixed permutation for each round and a separate trail of images that actually appeared. */
final class RandomReading {
    record Visit(String id,int position,long revision){
        int positionAt(long orderRevision){return revision==orderRevision?position:-1;}
    }

    private final Random random;
    private final ArrayList<Visit> history=new ArrayList<>();
    private Round round,following;
    private int cursor=-1;

    RandomReading(){this(new Random());}
    RandomReading(Random random){this.random=random;}

    void clear(){
        history.clear();
        cursor=-1;
        resetOrder();
    }

    void resetOrder(){round=null;following=null;}

    int next(int count,int current,boolean loop,boolean consume){
        if(count<2)return -1;
        if(round==null || round.count!=count){
            round=new Round(count,current,random.nextLong());
            following=null;
        }
        int position=round.peek(current);
        if(position>=0){
            if(consume)round.advance();
            return position;
        }
        if(!loop)return -1;
        if(following==null || following.origin!=current)following=new Round(count,current,random.nextLong());
        int upcoming=following.peek(current);
        if(consume){
            round=following;
            following=null;
            round.advance();
        }
        return upcoming;
    }

    Visit current(){return cursor<0?null:history.get(cursor);}
    Visit relative(int direction){
        int index=cursor+direction;
        return index>=0 && index<history.size()?history.get(index):null;
    }

    boolean replay(Visit target,int direction,String id,int position,long revision){
        if(target==null || relative(direction)!=target || !target.id().equals(id))return false;
        cursor+=direction;
        history.set(cursor,new Visit(id,position,revision));
        return true;
    }

    boolean discard(Visit target,int direction){
        if(relative(direction)!=target)return false;
        history.remove(cursor+direction);
        if(direction<=0)cursor--;
        return true;
    }

    void visit(String id,int position,long revision){
        Visit current=current();
        if(current!=null && current.id().equals(id)){
            if(current.position()!=position || current.revision()!=revision)
                history.set(cursor,new Visit(id,position,revision));
            return;
        }
        history.subList(cursor+1,history.size()).clear();
        if(history.size()>=256)history.remove(0);
        history.add(new Visit(id,position,revision));
        cursor=history.size()-1;
    }

    static final class History {
        final ArrayList<String> ids;
        final int cursor;
        History(ArrayList<String> ids,int cursor){this.ids=ids;this.cursor=cursor;}
    }

    History snapshot() {
        ArrayList<String> ids=new ArrayList<>();
        if(cursor<0 || current().id().length()>1024)return new History(ids,-1);
        // Keep a contiguous trail around the visible item. Older long paths must not
        // exhaust the saved-state budget before we reach the cursor or its next replay.
        int start=cursor,end=cursor,chars=current().id().length();
        if(cursor+1<history.size() && relative(1).id().length()<=1024){
            end++;
            chars+=relative(1).id().length();
        }
        while(start>0 && cursor-start<31){
            int length=history.get(start-1).id().length();
            if(length>1024 || chars+length>12000)break;
            chars+=length;
            start--;
        }
        while(end+1<history.size() && end-start+1<48){
            int length=history.get(end+1).id().length();
            if(length>1024 || chars+length>12000)break;
            chars+=length;
            end++;
        }
        for(int i=start;i<=end;i++)ids.add(history.get(i).id());
        return new History(ids,cursor-start);
    }

    void restore(ArrayList<String> ids,int index) {
        if(ids==null || index<0 || index>=ids.size() || ids.size()>48)return;
        clear();
        for(String id:ids)history.add(new Visit(id,-1,-1));
        cursor=index;
    }

    private static final class Round {
        private final int count,origin,mask,shift,multiplier,bias;
        private int rank;
        private int reserved=-1;

        Round(int count,int origin,long seed){
            this.count=count;
            this.origin=origin;
            int bits=32-Integer.numberOfLeadingZeros(count-1);
            mask=-1>>>(32-bits);
            shift=Math.max(1,bits/2);
            multiplier=(int)(seed>>>32)|1;
            bias=(int)seed;
        }

        int peek(int current){
            if(reserved>=0 && reserved==current)advance();
            while(reserved<0 && rank<count){
                int position=permuted(rank);
                if(position==origin || position==current)rank++;
                else reserved=position;
            }
            return reserved;
        }

        void advance(){rank++;reserved=-1;}

        private int permuted(int position){
            // Odd multiplication, addition and xor-shift are bijections on the masked bits.
            // Walking the same permutation past out-of-range slots keeps a bijection on [0,count).
            int value=position;
            do {
                value=(value*multiplier+bias)&mask;
                value^=value>>>shift;
                value=(value*0x9E3779B1+(bias>>>shift))&mask;
                value^=value>>>Math.max(1,shift-1);
                value=(value*0x85EBCA77+(multiplier>>>shift))&mask;
            } while(value>=count);
            return value;
        }
    }
}
