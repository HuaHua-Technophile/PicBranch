package dev.picbranch.ui;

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
    static String fill(String template,String sep,String folder,String file,String path,int page,int total,int width,int height,long bytes) {
        Matcher m=TOKEN.matcher(template);
        StringBuffer result=new StringBuffer();
        while(m.find()) {
            String v=switch(m.group(1)) {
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
            m.appendReplacement(result,Matcher.quoteReplacement(v==null?"—":v));
        }
        m.appendTail(result); return result.toString();
    }
    static String example(String template,String sep) {
        return fill(template,sep,"FolderName","FileName.jpg","FolderName/FileName.jpg",2,10,1024,768,123456);
    }
    private ReaderCaption() {}
}
