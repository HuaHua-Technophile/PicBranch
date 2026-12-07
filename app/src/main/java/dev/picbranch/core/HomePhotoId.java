package dev.picbranch.core;

/** Lossless identity of an item shown in a cross-album view. */
public record HomePhotoId(String source,String id) {
    public String packed(){return source.length()+":"+source+id;}

    public static HomePhotoId unpack(String token){
        if(token==null)return null;
        int divider=token.indexOf(':');
        if(divider<=0 || divider>8)return null;
        try{
            int length=Integer.parseInt(token.substring(0,divider)), start=divider+1;
            if(length<=0 || length>=token.length()-start)return null;
            return new HomePhotoId(token.substring(start,start+length),token.substring(start+length));
        }catch(NumberFormatException invalid){return null;}
    }
}
