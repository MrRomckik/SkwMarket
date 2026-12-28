package com.skwayzi.skwmarket;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** Serves downloaded APK files to the system package installer. */
public final class ApkProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        File file = resolve(uri);
        MatrixCursor cursor = new MatrixCursor(new String[]{"_display_name", "_size"});
        if (file != null) {
            cursor.addRow(new Object[]{file.getName(), Long.valueOf(file.length())});
        }
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolve(uri);
        if (file == null || !file.exists()) {
            throw new FileNotFoundException(String.valueOf(uri));
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    static Uri uriFor(Context context, File apk) {
        return Uri.parse("content://com.skwayzi.skwmarket.files/"
                + apk.getParentFile().getName() + "/" + apk.getName());
    }

    private File resolve(Uri uri) {
        if (uri == null) {
            return null;
        }
        java.util.List<String> parts = uri.getPathSegments();
        if (parts == null || parts.isEmpty()) {
            return null;
        }
        String name = parts.get(parts.size() - 1);
        if (name == null || name.indexOf("..") >= 0 || name.indexOf('/') >= 0) {
            return null;
        }
        File internal = new File(new File(getContext().getFilesDir(), "downloads"), name);
        if (internal.exists()) {
            return internal;
        }
        File external = ApkDownloader.downloadDir(getContext());
        File candidate = new File(external, name);
        if (candidate.exists()) {
            return candidate;
        }
        return internal;
    }
}
