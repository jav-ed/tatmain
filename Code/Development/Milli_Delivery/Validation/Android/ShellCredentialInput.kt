package quran.delivery

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import java.io.File

/** Private input for this release-like test APK only: ADB stdin avoids passwords in arguments or shared storage. */
class ShellCredentialInput : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        // Android's shell UID is 2000; ordinary apps, including this APK's own UID, cannot use the endpoint.
        if (Binder.getCallingUid() != 2000) throw SecurityException("Validation input requires the ADB shell UID")
        val owner = context ?: error("Validation provider has no context")
        check(uri.authority == owner.packageName + ".validation" && uri.path == "/auth" && uri.query == null && uri.fragment == null)
        check(mode == "w") { "Validation input is write-only" }
        val file = File(owner.filesDir, "preview-authorization")
        check(!file.exists()) { "Validation input already exists" }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE)
    }

    override fun getType(uri: Uri) = "application/octet-stream"
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? =
        throw UnsupportedOperationException("Validation input has no query API")
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("Validation input has no insert API")
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException("Validation input has no update API")
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException("Validation input has no delete API")
}
