package dev.hiarni.gimbo.launcher

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Eigene Fotos für den Ruhemodus: aus der Fotobibliothek des Jellyfin-/Emby-Servers oder aus den Bildern am Fire TV.
// Jedes Foto wird als MediaItem geführt (Adresse in backdropUrl, Album und Datum als Titel), so zeigt sie dieselbe
// Diashow wie die Weiterschauen-Bilder, samt Überblendung und Einbrennschutz.
object AmbientPhotos {
    // Bilder am Fire TV: Adresse mit angehängter Drehung („#rot=90“), weil Fire OS 5 kein EXIF aus Datenströmen liest
    const val ROTATION = "#rot="

    suspend fun load(context: Context, source: PhotoSource): List<MediaItem> = withContext(Dispatchers.IO) {
        val list = when (source) {
            PhotoSource.Jellyfin -> when {
                Jellyfin.account(context) != null -> Jellyfin.fetchPhotos(context)
                Emby.account(context) != null -> Emby.fetchPhotos(context)
                else -> emptyList()
            }
            PhotoSource.Geraet -> runCatching { device(context) }.getOrDefault(emptyList())
        }
        list.shuffled()
    }

    fun canReadDevice(context: Context): Boolean = ContextCompat.checkSelfPermission(
        context,
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE,
    ) == PackageManager.PERMISSION_GRANTED

    // „August 2025“ in der Sprache von Gimbo
    fun caption(album: String?, millis: Long): String {
        val date = if (millis > 0) SimpleDateFormat("LLLL yyyy", I18n.locale).format(Date(millis)) else ""
        return listOf(album.orEmpty(), date).filter { it.isNotBlank() }.joinToString(" · ")
    }

    private fun device(context: Context): List<MediaItem> {
        if (!canReadDevice(context)) return emptyList()
        val base = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.ORIENTATION,
        )
        val out = ArrayList<MediaItem>()
        context.contentResolver.query(base, projection, null, null, "${MediaStore.Images.Media.DATE_ADDED} DESC")?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val bucket = c.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val taken = c.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
            val added = c.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
            val orientation = c.getColumnIndex(MediaStore.Images.Media.ORIENTATION)
            while (c.moveToNext() && out.size < 400) {
                val n = c.getLong(id)
                val millis = (if (taken >= 0) c.getLong(taken) else 0L).takeIf { it > 0 }
                    ?: (if (added >= 0) c.getLong(added) * 1000L else 0L)
                val rot = if (orientation >= 0) c.getInt(orientation) else 0
                out += MediaItem(
                    id = "photo:$n",
                    title = caption(if (bucket >= 0) c.getString(bucket) else null, millis),
                    subtitle = "",
                    progress = 0f,
                    thumbUrl = null,
                    backdropUrl = ContentUris.withAppendedId(base, n).toString() + if (rot != 0) "$ROTATION$rot" else "",
                )
            }
        }
        return out
    }

    // Datum aus Jellyfin („2025-08-14T10:22:00.0000000Z“) in Millisekunden; als Tag in der Zeitzone des Geräts gelesen,
    // weil `caption` auch dort formatiert (sonst wird westlich von UTC aus dem 1. August der Juli)
    fun parseIso(date: String): Long = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date.take(10))!!.time
    }.getOrDefault(0L)
}
