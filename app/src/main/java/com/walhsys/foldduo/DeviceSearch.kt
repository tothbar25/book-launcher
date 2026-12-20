package com.walhsys.foldduo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.MediaStore

/**
 * v26 Boo(k) Search everywhere (Barney): contacts + files in
 * device search, predictive like apps (prefix first, then
 * contains). On-device only; each source needs its permission
 * (prompted in the wizard and in Settings -> Search, and inline
 * in search results when missing). Files come from MediaStore
 * (documents, images, video, audio — everything MediaStore
 * indexes); no broad storage access is requested on Android 13+.
 */
data class ContactHit(val id: Long, val name: String, val detail: String,
                      val lookupUri: Uri)
data class FileHit(val uri: Uri, val name: String, val detail: String,
                   val mime: String)

fun hasContactsPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

fun mediaPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= 33) arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO)
    else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

fun hasFilesPermission(context: Context): Boolean =
    mediaPermissions().any {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

private fun rank(name: String, q: String): Int {
    val n = name.lowercase()
    return when {
        n.startsWith(q) -> 0
        n.split(' ', '-', '_', '.').any { it.startsWith(q) } -> 1
        n.contains(q) -> 2
        else -> 3
    }
}

fun searchContacts(context: Context, query: String,
                   limit: Int = 6): List<ContactHit> {
    if (!hasContactsPermission(context) || query.isBlank()) return emptyList()
    val q = query.trim()
    val out = mutableListOf<ContactHit>()
    try {
        val uri = Uri.withAppendedPath(
            ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(q))
        context.contentResolver.query(uri,
            arrayOf(ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.LOOKUP_KEY),
            null, null, null)?.use { c ->
            while (c.moveToNext() && out.size < limit * 2) {
                val id = c.getLong(0)
                val name = c.getString(1) ?: continue
                val lookup = ContactsContract.Contacts.getLookupUri(
                    id, c.getString(2)) ?: continue
                out += ContactHit(id, name, "Contact", lookup)
            }
        }
    } catch (e: Exception) { }
    return out.sortedWith(compareBy({ rank(it.name, q.lowercase()) },
        { it.name.lowercase() })).take(limit)
}

fun searchFiles(context: Context, query: String,
                limit: Int = 8): List<FileHit> {
    if (!hasFilesPermission(context) || query.isBlank()) return emptyList()
    val q = query.trim()
    val out = mutableListOf<FileHit>()
    try {
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.SIZE)
        // Escape LIKE wildcards in the user's query.
        val esc = q.replace("\\", "\\\\").replace("%", "\\%")
            .replace("_", "\\_")
        context.contentResolver.query(collection, projection,
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE ? ESCAPE '\\'",
            arrayOf("%$esc%"),
            "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC")?.use { c ->
            while (c.moveToNext() && out.size < limit * 3) {
                val id = c.getLong(0)
                val name = c.getString(1) ?: continue
                val mime = c.getString(2) ?: "application/octet-stream"
                val mediaType = c.getInt(3)
                val size = c.getLong(4)
                val kind = when (mediaType) {
                    MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE -> "Image"
                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> "Video"
                    MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO -> "Audio"
                    MediaStore.Files.FileColumns.MEDIA_TYPE_DOCUMENT -> "Document"
                    else -> mime.substringBefore('/').replaceFirstChar {
                        it.uppercase() }
                }
                val sizeText = when {
                    size >= 1_000_000 -> "%.1f MB".format(size / 1_000_000.0)
                    size >= 1_000 -> "%.0f KB".format(size / 1_000.0)
                    else -> "$size B"
                }
                out += FileHit(
                    Uri.withAppendedPath(collection, id.toString()),
                    name, "$kind · $sizeText", mime)
            }
        }
    } catch (e: Exception) { }
    return out.sortedWith(compareBy({ rank(it.name, q.lowercase()) },
        { it.name.lowercase() })).take(limit)
}
