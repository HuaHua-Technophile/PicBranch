package dev.picbranch;

import android.widget.FrameLayout;
import dev.picbranch.ExplorerDisplay.FolderMarker;

/** The folder marker drawn over a folder's photo cover, in the shared {@link ThumbnailBadge} style. */
final class ExplorerFolderBadge extends ThumbnailBadge {
    /** The glyph never outgrows the label, so it shrinks with the list row. */
    private final int iconSize;
    private FolderMarker marker;

    ExplorerFolderBadge(FrameLayout cover, boolean list) {
        super(cover, list, false);
        iconSize = Math.round(getResources().getDisplayMetrics().density * (list ? 10 : 12));
    }

    void marker(FolderMarker value) {
        if (marker == value) return;
        marker = value;
        var icon = value == FolderMarker.ICON ? getContext().getDrawable(R.drawable.ic_explorer_folder).mutate() : null;
        if (icon != null) {
            icon.setBounds(0, 0, iconSize, iconSize);
            icon.setTint(getCurrentTextColor());
        }
        setCompoundDrawablesRelative(icon, null, null, null);
        setText(value == FolderMarker.TEXT ? AppLanguage.text(R.string.pb_file_kind_folder) : "");
    }
}
