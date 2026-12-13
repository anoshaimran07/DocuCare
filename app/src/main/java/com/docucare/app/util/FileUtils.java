package com.docucare.app.util;

import android.content.Context;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * FR4 helper: copies a picked / shared file into the app's PRIVATE folder.
 * Why copy? The Uri from Gallery or another app may stop working later.
 * A copy inside our own storage always works and never leaves the phone (NFR2).
 */
public final class FileUtils {

    private static final Logger LOG = Logger.getLogger(FileUtils.class.getName());

    private static final String SCAN_DIR = "scans";

    private FileUtils() { }

    /** @return absolute path of the copy, or null if copying failed. */
    @Nullable
    public static String copyToPrivateStorage(Context context, Uri source) {
        String mime = context.getContentResolver().getType(source);
        String ext = mime == null ? null : MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if (ext == null) ext = "bin";

        File dir = new File(context.getFilesDir(), SCAN_DIR);
        if (!dir.exists() && !dir.mkdirs()) return null;
        File dest = new File(dir, "scan_" + System.currentTimeMillis() + "." + ext);

        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return dest.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            LOG.log(Level.WARNING, "Could not copy the scanned file", e);
            return null;
        }
    }

    /** Builds a content:// Uri that other apps are allowed to read (through FileProvider). */
    public static Uri shareableUri(Context context, String path) {
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", new File(path));
    }

    public static String mimeOf(String path) {
        String ext = MimeTypeMap.getFileExtensionFromUrl(Uri.fromFile(new File(path)).toString());
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        return mime != null ? mime : "*/*";
    }

    public static boolean isImage(String path) {
        return path != null && mimeOf(path).startsWith("image/");
    }

    public static void deleteQuietly(String path) {
        if (path == null) return;
        File f = new File(path);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }
}