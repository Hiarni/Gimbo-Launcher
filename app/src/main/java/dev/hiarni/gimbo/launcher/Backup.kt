package dev.hiarni.gimbo.launcher

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import org.json.JSONObject
import java.io.File

object Backup {
    const val FILE_NAME = "Gimbo-Launcher-Sicherung.json"

    fun export(context: Context, config: LauncherConfig): Boolean = runCatching {
        val images = JSONObject()
        (config.tiles.mapNotNull { it.imagePath } + listOfNotNull(config.backdropImage)).forEach { path ->
            val file = File(path)
            if (file.exists()) images.put(file.name, Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
        }
        val json = JSONObject()
            .put("version", 1)
            .put("config", JSONObject(TileStore.toJson(config)))
            .put("images", images)
            .toString()
        write(context, json)
    }.getOrDefault(false)

    fun import(context: Context): LauncherConfig? = runCatching {
        val root = JSONObject(read(context) ?: return null)
        val config = TileStore.fromJson(root.getJSONObject("config").toString())
        val dir = File(context.filesDir, "tiles").apply { mkdirs() }
        val images = root.optJSONObject("images")
        images?.keys()?.forEach { name ->
            File(dir, File(name).name).writeBytes(Base64.decode(images.getString(name), Base64.DEFAULT))
        }
        fun relocate(path: String?) = path?.let { File(dir, File(it).name).absolutePath }
        config.copy(
            tiles = config.tiles.map { it.copy(imagePath = relocate(it.imagePath)) },
            backdropImage = relocate(config.backdropImage),
        )
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun downloadFile() = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), FILE_NAME)

    // Direkter Dateizugriff: bis Android 9, oder mit „Alle Dateien“-Freigabe (per ADB, siehe README)
    private fun fileAccess() = Build.VERSION.SDK_INT < 29 || (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager())

    // Auch „Gimbo-Launcher-Sicherung (1).json“: so benennt Android die Datei, wenn eine gleichnamige einer früheren Installation gehört
    private const val NAME_LIKE = "Gimbo-Launcher-Sicherung%.json"

    private fun write(context: Context, text: String): Boolean {
        if (fileAccess()) {
            // Erst vollständig in eine Nebendatei schreiben: Ist der Speicher voll, bleibt die alte Sicherung heil
            val file = downloadFile()
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            return runCatching {
                tmp.writeText(text)
                if (!tmp.renameTo(file)) {
                    file.delete()
                    check(tmp.renameTo(file))
                }
                true
            }.getOrElse {
                tmp.delete()
                false
            }
        }
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        // Neue Datei erst unsichtbar fertig schreiben, dann die alten löschen: Scheitert etwas, bleibt die alte Sicherung
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, FILE_NAME)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return false
        val written = runCatching { resolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null }.getOrDefault(false)
        if (!written) {
            runCatching { resolver.delete(uri, null, null) }
            return false
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        val newId = android.content.ContentUris.parseId(uri)
        runCatching {
            resolver.delete(
                collection,
                "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND ${MediaStore.MediaColumns._ID} != ?",
                arrayOf(NAME_LIKE, newId.toString()),
            )
        }
        // Hieß die neue Datei wegen der alten „… (1).json“, jetzt wieder den festen Namen geben (wie in der Meldung)
        runCatching { resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, FILE_NAME) }, null, null) }
        return true
    }

    // Neueste zuerst: ohne Freigabe geschriebene heißen „… (1).json“ und sind dann jünger als die mit dem festen Namen
    internal fun newestBackup(files: List<File>): List<File> =
        files.filter { it.name.startsWith(FILE_NAME.removeSuffix(".json")) && it.name.endsWith(".json") }
            .distinct().sortedByDescending { it.lastModified() }

    internal fun readNewest(own: File): String? =
        newestBackup(own.parentFile?.listFiles().orEmpty().toList() + own)
            .firstNotNullOfOrNull { file -> runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull() }

    private fun read(context: Context): String? {
        // Direkt lesen klappt auch ohne Freigabe, wenn die Datei dieser Installation gehört oder Fire OS es erlaubt
        readNewest(downloadFile())?.let { return it }
        if (Build.VERSION.SDK_INT < 29) return null
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?",
            arrayOf(NAME_LIKE),
            "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
        )?.use { c ->
            // Neueste zuerst; eine, die einer früheren Installation gehört und sich nicht öffnen lässt, überspringen
            while (c.moveToNext()) {
                val uri = android.content.ContentUris.withAppendedId(collection, c.getLong(0))
                runCatching { resolver.openInputStream(uri)?.use { it.bufferedReader().readText() } }.getOrNull()?.let { return it }
            }
        }
        return null
    }
}
