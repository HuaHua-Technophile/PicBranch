package dev.picbranch.ui;

import android.graphics.Bitmap;

/** Immutable operation on a worker-owned ARGB bitmap. Replay at export resolution. */
interface EditorOp {
    Bitmap apply(Bitmap input);
    default android.util.Size outputSize(android.util.Size input){return input;}
}
