package dev.picbranch.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ReaderCaption {
    static final String[] PATTERNS={
        "${folder} ${sep} ${file} [${page}/${total}]",
        "[${page}/${total}] ${folder} ${sep} ${file}",
        "${file} [${page}/${total}]",
        "[${page}/${total}] ${file}",
        "${pathname} [${page}/${total}]",
        "${file}(${width}x${height}, ${filesize}) [${page}/${total}]",
        "${folder}${sep}${file}(${width}x${height},${filesize})[${page}/${total}]"};
    private static final Pattern TOKEN=Pattern.compile("\\$\\{([a-z]+)\\}");

    record Part(String text, boolean name) {}
    record Content(String text, List<Part> parts) {}

    static String fill(String template,String sep,String folder,String file,String path,int page,int total,int width,int height,long bytes) {
        return content(template,sep,folder,file,path,page,total,width,height,bytes).text();
    }

    static Content content(String template,String sep,String folder,String file,String path,int page,int total,int width,int height,long bytes) {
        Matcher m=TOKEN.matcher(template);
        StringBuilder result=new StringBuilder();
        List<Part> parts=new ArrayList<>();
        int end=0;
        while(m.find()) {
            add(parts,result,template.substring(end,m.start()),false);
            String token=m.group(1);
            boolean name=token.equals("folder") || token.equals("file") || token.equals("pathname");
            String v=switch(token) {
                case "folder" -> folder;
                case "file" -> file;
                case "pathname" -> path;
                case "page" -> Integer.toString(page);
                case "total" -> Integer.toString(total);
                case "width" -> width>0?Integer.toString(width):"—";
                case "height" -> height>0?Integer.toString(height):"—";
                case "filesize" -> bytes>=0?Long.toString(bytes):"—";
                case "sep" -> sep;
                default -> m.group();
            };
            add(parts,result,v==null?"—":v,name);
            end=m.end();
        }
        add(parts,result,template.substring(end),false);
        return new Content(result.toString(),Collections.unmodifiableList(parts));
    }

    private static void add(List<Part> parts,StringBuilder result,String text,boolean name) {
        if(text.isEmpty())return;
        parts.add(new Part(text,name));
        result.append(text);
    }
    static String example(String template,String sep,String folder,String file) {
        return fill(template,sep,folder,file,folder+"/"+file,2,10,1024,768,123456);
    }
    private ReaderCaption() {}
}
