package dev.hiarni.gimbo.launcher.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.hiarni.gimbo.launcher.R
import dev.hiarni.gimbo.launcher.tr

// Die QR-Codes (qr_github_*.png) enthalten genau diese Adressen
private enum class GitHubPage(path: String, @DrawableRes val code: Int) {
    Repository("", R.drawable.qr_github_repository),
    Releases("/releases", R.drawable.qr_github_releases),
    Issues("/issues", R.drawable.qr_github_issues),
    License("/blob/main/LICENSE", R.drawable.qr_github_license);

    val url = "https://github.com/Hiarni/Gimbo-Launcher$path"

    val title: String get() = when (this) {
        Repository -> tr("Projektseite von Hiarni", "Project page by Hiarni")
        Releases -> tr("Versionen und Neuigkeiten", "Versions and news")
        Issues -> tr("Fehler melden", "Report a problem")
        License -> tr("Lizenz", "License")
    }
    val hint: String get() = when (this) {
        Repository -> tr("Beschreibung, Bilder und der ganze Quellcode", "Description, pictures and all of the source code")
        Releases -> tr("Was sich geändert hat, und die APK zum Herunterladen", "What has changed, and the APK to download")
        Issues -> tr("Oder einen Wunsch loswerden", "Or tell us what you would like")
        License -> "MIT"
    }
}

// Am Fernseher ist selten ein Browser da: der QR-Code des gewählten Eintrags führt am Handy hin
@Composable
fun GitHubSheet() {
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(GitHubPage.Repository) }
    SideSheet(
        title = tr("Gimbo auf GitHub", "Gimbo on GitHub"),
        subtitle = tr("Mit dem Handy scannen oder mit OK im Browser öffnen", "Scan with your phone, or press OK to open it in the browser"),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(page.code),
                contentDescription = page.url,
                modifier = Modifier.size(170.dp).clip(RoundedCornerShape(10.dp)),
            )
            Spacer(Modifier.width(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(page.title, style = RowValue.copy(color = Palette.Text, fontWeight = FontWeight.SemiBold))
                BasicText(page.hint, style = RowValue.copy(color = Palette.TextDim))
                BasicText(page.url.removePrefix("https://"), style = SheetLabel)
            }
        }
        Spacer(Modifier.height(12.dp))
        GitHubPage.entries.forEach { p ->
            SheetRow(p.title, autoFocus = p == GitHubPage.Repository, onFocus = { page = p }, focusKey = "github:${p.name}") {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure {
                    Toast.makeText(context, tr("Kein Browser da: bitte mit dem Handy scannen", "No browser here: please scan with your phone"), Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
