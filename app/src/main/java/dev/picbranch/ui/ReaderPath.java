package dev.picbranch.ui;

/** One display-path query, shared by the visible header and the immersive caption. */
record ReaderPath(String id,long generation,String filename,String album) {
    record Resolved(String caption,String folder) {}

    Resolved resolve(String relative,String label,String location,boolean media){
        String caption=full(label,relative);
        // MediaStore's location already includes the volume and the entire album directory.
        String directory=media?location:folder(full(location,relative),location);
        return new Resolved(caption,directory);
    }

    static String full(String album,String relative){
        if(relative==null || relative.isEmpty())return null;
        if(album==null || album.isEmpty())return relative;
        return album+(album.endsWith("/")?"":"/")+relative;
    }

    String folder(String full,String fallback){
        if(full==null || full.isEmpty())return fallback;
        String suffix="/"+filename;
        if(full.endsWith(suffix))return full.substring(0,full.length()-suffix.length());
        return full.equals(filename)?fallback:full;
    }
}
