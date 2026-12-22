package com.notebookplush.update

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ContentAlpha
import androidx.compose.material.Divider
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.LocalContentAlpha
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notebookplush.BuildConfig
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun UpdatesDialog(model: UpdatesViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var launchError by remember(state.dialogVisible) { mutableStateOf<String?>(null) }
    fun open(intent: Intent) {
        launchError = null
        try { context.startActivity(intent) }
        catch (_: Exception) { launchError = "Android could not open the installer. Try Install update again." }
    }
    // Registered even while hidden so rotation and the Android permission screen keep the request.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (model.state.value.dialogVisible && model.state.value.downloaded) {
            if ((android.os.Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls())) model.install(::open)
            else launchError = "Install permission was not granted. Try Install update to allow it."
        }
    }
    LaunchedEffect(state.installRequested, state.busy) {
        // Download cleanup still owns the work slot after verification; wait until it releases
        // it before asking the ViewModel to install, or the single-operation guard drops it.
        if (state.installRequested && !state.busy) {
            // Consume before leaving the app: rotation or returning must not relaunch the installer.
            model.consumeInstallRequest()
            if (state.dialogVisible && state.downloaded) {
                launchError = null
                if ((android.os.Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls())) model.install(::open)
                else try {
                    permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")))
                } catch (_: Exception) {
                    launchError = "Allow NotebookPlush to install unknown apps in Android Settings, then try Install update."
                }
            }
        }
    }
    if (!state.dialogVisible) return
    val installed = remember {
        runCatching { context.assets.open(ChangesAsset).bufferedReader().use { it.readText() } }.getOrDefault("")
    }
    val offered = state.available
    val releases = remember(offered, state.releases) {
        if (offered != null) newReleases(state.releases, installed)
        else latestReleases(state.releases.ifEmpty { latestChanges(installed) })
    }
    val density = LocalDensity.current
    val window = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    // In a low window the rest would leave the list next to no room, so there everything scrolls together.
    val low = window < 480.dp * density.fontScale

    // Not an AlertDialog: that one gives its text the full height, whatever its title takes of it.
    Dialog(onDismissRequest = model::dismiss) {
        Surface(shape = MaterialTheme.shapes.medium) {
            Column(Modifier.fillMaxWidth().heightIn(max = window * MostOfTheWindow)) {
                Text(if (offered != null) "NotebookPlush update available" else "App updates",
                    Modifier.padding(start = 24.dp, top = 20.dp, end = 24.dp).semantics { heading() },
                    style = MaterialTheme.typography.subtitle1)
                CompositionLocalProvider(LocalContentAlpha provides ContentAlpha.medium) {
                    ProvideTextStyle(MaterialTheme.typography.body2) {
                        Column(
                            Modifier.weight(1f, fill = false)
                                .then(if (low) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                                .padding(horizontal = 24.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Installed: ${BuildConfig.VERSION_NAME}")
                            Text(state.message, color = MaterialTheme.colors.onSurface, fontWeight = FontWeight.Bold)
                            launchError?.let { Text(it, color = MaterialTheme.colors.error) }
                            if (state.busy) {
                                val size = offered?.manifest?.size ?: 0
                                if (size > 0 && state.downloadedBytes > 0) {
                                    LinearProgressIndicator(
                                        progress = (state.downloadedBytes.toFloat() / size).coerceIn(0f, 1f),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Text("${state.downloadedBytes / 1024} / ${size / 1024} KB")
                                } else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            if (releases.isNotEmpty() && !state.busy) {
                                Text(if (offered != null) "What\u2019s new" else "Latest changes in this version",
                                    Modifier.semantics { heading() }, style = MaterialTheme.typography.subtitle2)
                                if (low) ReleaseList(releases) else Column(Modifier.weight(1f, fill = false)) {
                                    // The lines show that there is more of the list above or below.
                                    val scroll = rememberScrollState()
                                    val line = MaterialTheme.colors.onSurface.copy(alpha = .2f)
                                    Divider(color = if (scroll.canScrollBackward) line else Color.Transparent)
                                    ReleaseList(releases, Modifier.weight(1f, fill = false).verticalScroll(scroll))
                                    Divider(color = if (scroll.canScrollForward) line else Color.Transparent)
                                }
                            }
                            if (offered != null) {
                                Text("Android will ask you to confirm installation." +
                                    if (state.prompted) " Later hides automatic reminders for a week." else "")
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(8.dp, Alignment.End), Alignment.CenterVertically) {
                    TextButton(onClick = model::dismiss) { Text(if (offered != null) "Later" else "Close") }
                    if (state.busy) {
                        TextButton(onClick = model::cancel) { Text("Cancel") }
                    } else if (offered != null) {
                        Button(onClick = model::updateNow) {
                            Text(if (state.downloaded) "Install update"
                                else "Update now (${offered.manifest.size / 1024 / 1024} MB)")
                        }
                    } else {
                        TextButton(onClick = model::check) { Text("Check again") }
                    }
                }
            }
        }
    }
}

/** How much of the window's height the dialog may take. */
private const val MostOfTheWindow = .75f

@Composable
private fun ReleaseList(releases: List<ReleaseChanges>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        releases.forEachIndexed { at, release ->
            Text(nameOf(release), Modifier.padding(top = if (at > 0) 8.dp else 0.dp).semantics { heading() },
                color = MaterialTheme.colors.primary, style = MaterialTheme.typography.caption, fontWeight = FontWeight.Bold)
            release.changes.forEach { change ->
                Row {
                    Text("\u2022", Modifier.width(14.dp))
                    Text(change)
                }
            }
        }
    }
}

private fun nameOf(release: ReleaseChanges): String {
    val date = runCatching {
        DateFormat.getDateInstance().format(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(release.date)!!)
    }.getOrDefault(release.date)
    return if (release.version.isEmpty()) date else "${release.version} \u00b7 $date"
}
