package dev.hiarni.gimbo.stick

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast

// Kachel „Fire TV Stick“ für die Startseite eines Android-TV-Fernsehers: schaltet direkt auf den HDMI-Eingang
// des Sticks. Ist die Gimbo Home-Brücke eingerichtet, nimmt sie deren gewählten Eingang; sonst den HDMI-Anschluss,
// an dem per HDMI-CEC ein Fire TV gemeldet ist.
class StickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!viaBridge() && !direct()) {
            Toast.makeText(this, getString(R.string.not_found), Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun viaBridge(): Boolean = runCatching {
        startActivity(Intent().setComponent(ComponentName(BRIDGE, "$BRIDGE.StickActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    private fun direct(): Boolean {
        val input = findStickInput(this) ?: return false
        val intent = Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(input))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { startActivity(intent); true }.getOrDefault(false)
    }

    companion object {
        private const val BRIDGE = "dev.hiarni.gimbo.bridge"
        private val NAMES = listOf("fire tv", "firetv", "amazon")

        // HDMI-Anschluss, an dem ein per CEC erkanntes Fire TV hängt (Unter-Eingang mit dessen Namen)
        fun findStickInput(context: Context): String? {
            val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return null
            val all = runCatching { manager.tvInputList }.getOrNull().orEmpty().filter { it.type == TvInputInfo.TYPE_HDMI }
            val child = all.firstOrNull { info ->
                info.parentId != null && label(context, info).let { l -> NAMES.any { l.contains(it) } }
            } ?: return null
            return child.parentId
        }

        private fun label(context: Context, info: TvInputInfo): String {
            val custom = if (Build.VERSION.SDK_INT >= 24) runCatching { info.loadCustomLabel(context) }.getOrNull() else null
            return (custom ?: info.loadLabel(context))?.toString().orEmpty().lowercase()
        }
    }
}
