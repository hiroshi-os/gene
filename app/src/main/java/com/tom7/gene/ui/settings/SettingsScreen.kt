package com.tom7.gene.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.ImportSummary
import com.tom7.gene.data.LlmSettings
import com.tom7.gene.service.FloatingCaptureService
import com.tom7.gene.ui.common.BlobAvatar
import com.tom7.gene.ui.common.BlobConfig
import com.tom7.gene.ui.common.BlobShape
import com.tom7.gene.ui.common.GrokBackButton
import com.tom7.gene.ui.common.GrokCard
import com.tom7.gene.ui.common.GrokCloseButton
import com.tom7.gene.ui.common.GrokHelpText
import com.tom7.gene.ui.common.GrokSectionLabel
import com.tom7.gene.ui.common.GrokSettingsRow
import com.tom7.gene.ui.common.personBlob
import com.tom7.gene.ui.theme.GeneColors
import com.tom7.gene.ui.theme.GeneFontFamily
import com.tom7.gene.ui.theme.GeneRadius
import com.tom7.gene.ui.theme.rememberGeneColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private sealed interface SettingsPage {
    data object Root : SettingsPage
    data object Appearance : SettingsPage
    data object Intelligence : SettingsPage
    data object Data : SettingsPage
    data object Usage : SettingsPage
    data object Haptics : SettingsPage
    data object Language : SettingsPage
    data object FloatingBubble : SettingsPage
    data object Help : SettingsPage
    data object Privacy : SettingsPage
    data object Terms : SettingsPage
    data object Feedback : SettingsPage
}

@Composable
fun SettingsScreen(
    dark: Boolean,
    onSetDark: (Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    context: Context,
    db: GeneDatabase,
    onDataChanged: () -> Unit
) {
    val colors = rememberGeneColors(dark)
    val prefs = remember { context.getSharedPreferences(LlmSettings.PREFS, Context.MODE_PRIVATE) }
    var page by remember { mutableStateOf<SettingsPage>(SettingsPage.Root) }

    BackHandler(enabled = page != SettingsPage.Root) {
        page = SettingsPage.Root
    }

    when (page) {
        SettingsPage.Root -> SettingsRootPage(
            dark = dark,
            colors = colors,
            prefs = prefs,
            db = db,
            context = context,
            onBack = onBack,
            onOpenProfile = onOpenProfile,
            onNavigate = { page = it }
        )
        SettingsPage.Appearance -> AppearanceSettingsPage(
            dark = dark,
            colors = colors,
            onBack = { page = SettingsPage.Root },
            onSetDark = onSetDark
        )
        SettingsPage.Intelligence -> IntelligenceSettingsPage(
            colors = colors,
            prefs = prefs,
            onBack = { page = SettingsPage.Root }
        )
        SettingsPage.Data -> DataSettingsPage(
            colors = colors,
            context = context,
            db = db,
            onBack = { page = SettingsPage.Root },
            onDataChanged = onDataChanged
        )
        SettingsPage.Usage -> UsageSettingsPage(
            colors = colors,
            db = db,
            onBack = { page = SettingsPage.Root }
        )
        SettingsPage.Haptics -> HapticsSettingsPage(
            colors = colors,
            prefs = prefs,
            onBack = { page = SettingsPage.Root }
        )
        SettingsPage.Language -> LanguageSettingsPage(
            colors = colors,
            onBack = { page = SettingsPage.Root }
        )
        SettingsPage.FloatingBubble -> FloatingBubbleSettingsPage(
            colors = colors,
            prefs = prefs,
            context = context,
            onBack = { page = SettingsPage.Root }
        )
        SettingsPage.Help -> InfoSettingsPage(
            title = "Help Center",
            colors = colors,
            onBack = { page = SettingsPage.Root },
            body = "Gene keeps people, chats, and memories on this device.\n\n" +
                "• Add people from Home, then capture notes and audio memories.\n" +
                "• Chat with Gene AI or your own key under Intelligence.\n" +
                "• Use the floating bubble to jump in quickly while using other apps.\n" +
                "• Export a backup anytime from Data."
        )
        SettingsPage.Privacy -> InfoSettingsPage(
            title = "Privacy Policy",
            colors = colors,
            onBack = { page = SettingsPage.Root },
            body = "Gene stores your people, memories, and chats locally on this device.\n\n" +
                "When you use Gene AI, messages needed for a reply are sent to Gene’s hosted service. " +
                "When you use BYOK, requests go to the endpoint you configure.\n\n" +
                "Backups you export stay under your control. Gene does not sell your personal data."
        )
        SettingsPage.Terms -> InfoSettingsPage(
            title = "Terms of Service",
            colors = colors,
            onBack = { page = SettingsPage.Root },
            body = "Gene is provided as-is for personal use.\n\n" +
                "You are responsible for content you store and for any API keys or endpoints you configure. " +
                "Hosted Gene AI availability may change. Keep backups of important data."
        )
        SettingsPage.Feedback -> FeedbackSettingsPage(
            colors = colors,
            onBack = { page = SettingsPage.Root }
        )
    }
}

@Composable
private fun SettingsRootPage(
    dark: Boolean,
    colors: GeneColors,
    prefs: android.content.SharedPreferences,
    db: GeneDatabase,
    context: Context,
    onBack: () -> Unit,
    onOpenProfile: (Long) -> Unit,
    onNavigate: (SettingsPage) -> Unit
) {
    val self = remember { db.getOrCreateSelf() }
    val stats = remember { db.usageStats() }
    var notifications by remember {
        mutableStateOf(prefs.getBoolean("notifications_enabled", true))
    }
    val hapticsOn = prefs.getBoolean("haptics_enabled", true)
    val llmMode = LlmSettings.mode(prefs)
    val intelligenceValue = if (llmMode == LlmSettings.MODE_BYOK) "BYOK" else "Gene AI"
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.0" }
    }
    val versionCode = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt()
            else @Suppress("DEPRECATION") info.versionCode
        }.getOrNull() ?: 0
    }

    SettingsScaffold(colors = colors, onClose = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = self.name.ifBlank { "You" },
                    subtitle = "Your profile",
                    colors = colors,
                    showChevron = true,
                    leading = {
                        BlobAvatar(
                            config = personBlob(self.avatar, self.name),
                            size = 40.dp
                        )
                    },
                    onClick = { onOpenProfile(self.id) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Usage",
                    colors = colors,
                    value = usageLabel(stats.memoryCount, stats.sessionCount),
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Usage) }
                )
            }
        }

        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Intelligence",
                    subtitle = "How Gene replies in chat",
                    colors = colors,
                    value = intelligenceValue,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Intelligence) }
                )
            }
        }

        item {
            GrokSectionLabel("General", colors)
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Notifications",
                    subtitle = "Reminders and capture prompts",
                    colors = colors,
                    toggle = notifications,
                    onToggle = {
                        notifications = it
                        prefs.edit().putBoolean("notifications_enabled", it).apply()
                    },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Floating bubble",
                    subtitle = "Quick capture overlay",
                    colors = colors,
                    value = if (prefs.getBoolean("bubble_enabled", false)) "On" else "Off",
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.FloatingBubble) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Appearance",
                    colors = colors,
                    value = if (dark) "Black" else "Light",
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Appearance) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Language",
                    colors = colors,
                    value = "System",
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Language) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Haptics",
                    colors = colors,
                    value = if (hapticsOn) "On" else "Off",
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Haptics) }
                )
            }
        }

        item {
            GrokSectionLabel("Data", colors)
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Backup & restore",
                    subtitle = "Export or import your library",
                    colors = colors,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Data) }
                )
            }
        }

        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Help Center",
                    colors = colors,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Help) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Privacy Policy",
                    colors = colors,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Privacy) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Terms of Service",
                    colors = colors,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Terms) }
                )
            }
        }

        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Send Feedback",
                    colors = colors,
                    showChevron = true,
                    onClick = { onNavigate(SettingsPage.Feedback) }
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BlobAvatar(
                    config = BlobConfig(
                        shape = BlobShape.Circle,
                        color = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                        eyeColor = androidx.compose.ui.graphics.Color(0xFF111111)
                    ),
                    size = 48.dp
                )
                Spacer(Modifier.height(12.dp))
                Text("Gene", color = colors.textPrimary, fontSize = 22.sp, fontFamily = GeneFontFamily)
                Text(
                    if (versionCode > 0) "$versionName ($versionCode)" else versionName,
                    color = colors.textTertiary,
                    fontSize = 14.sp,
                    fontFamily = GeneFontFamily
                )
            }
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AppearanceSettingsPage(
    dark: Boolean,
    colors: GeneColors,
    onBack: () -> Unit,
    onSetDark: (Boolean) -> Unit
) {
    SettingsSubScaffold(title = "Appearance", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Black",
                    colors = colors,
                    value = if (dark) "Selected" else null,
                    onClick = { onSetDark(true) },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Light",
                    colors = colors,
                    value = if (!dark) "Selected" else null,
                    onClick = { onSetDark(false) }
                )
            }
            GrokHelpText(
                "Gene follows the look you pick here across the whole app.",
                colors
            )
        }
    }
}

@Composable
private fun IntelligenceSettingsPage(
    colors: GeneColors,
    prefs: android.content.SharedPreferences,
    onBack: () -> Unit
) {
    var llmMode by remember { mutableStateOf(LlmSettings.mode(prefs)) }
    var endpoint by remember { mutableStateOf(prefs.getString("llm_endpoint", "").orEmpty()) }
    var apiKey by remember { mutableStateOf(prefs.getString("llm_api_key", "").orEmpty()) }
    var model by remember {
        mutableStateOf(prefs.getString("llm_model", LlmSettings.DEFAULT_BYOK_MODEL).orEmpty())
    }
    var saved by remember { mutableStateOf(false) }

    fun persist(mode: String = llmMode) {
        val editor = prefs.edit().putString("llm_mode", mode)
        if (mode == LlmSettings.MODE_BYOK) {
            editor
                .putString("llm_endpoint", endpoint.trim())
                .putString("llm_model", model.trim())
                .putString("llm_api_key", apiKey.trim())
        }
        editor.apply()
        saved = true
    }

    SettingsSubScaffold(title = "Intelligence", colors = colors, onBack = onBack) {
        item {
            GrokSectionLabel("Provider", colors)
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Gene AI",
                    subtitle = "Hosted replies — no API key",
                    colors = colors,
                    value = if (llmMode == LlmSettings.MODE_GENE_AI) "Selected" else null,
                    onClick = {
                        llmMode = LlmSettings.MODE_GENE_AI
                        saved = false
                        persist(LlmSettings.MODE_GENE_AI)
                    },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "BYOK",
                    subtitle = "Your OpenAI-compatible endpoint",
                    colors = colors,
                    value = if (llmMode == LlmSettings.MODE_BYOK) "Selected" else null,
                    onClick = {
                        llmMode = LlmSettings.MODE_BYOK
                        saved = false
                        persist(LlmSettings.MODE_BYOK)
                    }
                )
            }
        }

        if (llmMode == LlmSettings.MODE_BYOK) {
            item {
                GrokSectionLabel("BYOK", colors)
                GrokCard(colors = colors) {
                    SoftField("Endpoint", endpoint, colors) { endpoint = it; saved = false }
                    SoftField("Model", model, colors) { model = it; saved = false }
                    SoftField("API key", apiKey, colors, password = true) { apiKey = it; saved = false }
                    Text(
                        if (saved) "Saved" else "Save",
                        color = colors.accent,
                        fontSize = 16.sp,
                        fontFamily = GeneFontFamily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { persist() }
                            .padding(vertical = 14.dp),
                        textAlign = TextAlign.Center
                    )
                }
                GrokHelpText(
                    "Use a base URL that ends in /v1 (or the full chat completions path).",
                    colors
                )
            }
        } else {
            item {
                GrokHelpText(
                    "Gene AI uses Gene’s hosted model. Switch to BYOK if you want your own key and endpoint.",
                    colors
                )
            }
        }
    }
}

@Composable
private fun DataSettingsPage(
    colors: GeneColors,
    context: Context,
    db: GeneDatabase,
    onBack: () -> Unit,
    onDataChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingImportContent by remember { mutableStateOf<String?>(null) }
    var pendingImportSummary by remember { mutableStateOf<ImportSummary?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isExporting = true
            scope.launch(Dispatchers.IO) {
                try {
                    val json = db.exportToJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open file")
                    launch(Dispatchers.Main) {
                        isExporting = false
                        Toast.makeText(context, "Exported", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    launch(Dispatchers.Main) {
                        isExporting = false
                        Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isImporting = true
            scope.launch(Dispatchers.IO) {
                try {
                    val content = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: throw IllegalStateException("Could not read file")
                    val summary = db.parseBackupSummary(content)
                    launch(Dispatchers.Main) {
                        isImporting = false
                        if (summary == null) {
                            Toast.makeText(context, "Invalid backup", Toast.LENGTH_SHORT).show()
                        } else {
                            pendingImportContent = content
                            pendingImportSummary = summary
                            showImportDialog = true
                        }
                    }
                } catch (_: Exception) {
                    launch(Dispatchers.Main) {
                        isImporting = false
                        Toast.makeText(context, "Import failed", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    SettingsSubScaffold(title = "Data", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = if (isExporting) "Exporting…" else "Export backup",
                    subtitle = "Save people, chats, and memories as JSON",
                    colors = colors,
                    showChevron = true,
                    onClick = {
                        if (!isExporting) {
                            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                            exportLauncher.launch("gene-backup-$stamp.json")
                        }
                    },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = if (isImporting) "Importing…" else "Import backup",
                    subtitle = "Replace everything on this device",
                    colors = colors,
                    showChevron = true,
                    onClick = {
                        if (!isImporting) {
                            importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        }
                    }
                )
            }
            GrokHelpText(
                "Import replaces your current library. Export a backup first if you might need it.",
                colors
            )
        }
    }

    if (showImportDialog && pendingImportSummary != null) {
        val summary = pendingImportSummary!!
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                pendingImportContent = null
                pendingImportSummary = null
            },
            containerColor = colors.surface,
            title = {
                Text("Replace data?", color = colors.textPrimary, fontFamily = GeneFontFamily, fontSize = 20.sp)
            },
            text = {
                Text(
                    "${summary.peopleCount} people · ${summary.memoryCount} memories · ${summary.sessionCount} chats",
                    color = colors.textSecondary,
                    fontFamily = GeneFontFamily,
                    fontSize = 15.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val content = pendingImportContent
                    showImportDialog = false
                    pendingImportContent = null
                    pendingImportSummary = null
                    if (content != null) {
                        scope.launch(Dispatchers.IO) {
                            try {
                                db.importFromJson(content)
                                launch(Dispatchers.Main) {
                                    onDataChanged()
                                    Toast.makeText(context, "Imported", Toast.LENGTH_SHORT).show()
                                }
                            } catch (_: Exception) {
                                launch(Dispatchers.Main) {
                                    Toast.makeText(context, "Import failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }) {
                    Text("Replace", color = colors.danger, fontFamily = GeneFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showImportDialog = false
                    pendingImportContent = null
                    pendingImportSummary = null
                }) {
                    Text("Cancel", color = colors.textSecondary, fontFamily = GeneFontFamily)
                }
            }
        )
    }
}

@Composable
private fun UsageSettingsPage(
    colors: GeneColors,
    db: GeneDatabase,
    onBack: () -> Unit
) {
    val stats = remember { db.usageStats() }
    SettingsSubScaffold(title = "Usage", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "People",
                    colors = colors,
                    value = stats.peopleCount.toString(),
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Memories",
                    colors = colors,
                    value = stats.memoryCount.toString(),
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Chats",
                    colors = colors,
                    value = stats.sessionCount.toString(),
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Messages",
                    colors = colors,
                    value = stats.messageCount.toString()
                )
            }
            GrokHelpText(
                "Counts are local to this device. Time zone: ${TimeZone.getDefault().id}",
                colors
            )
        }
    }
}

@Composable
private fun HapticsSettingsPage(
    colors: GeneColors,
    prefs: android.content.SharedPreferences,
    onBack: () -> Unit
) {
    var enabled by remember { mutableStateOf(prefs.getBoolean("haptics_enabled", true)) }
    SettingsSubScaffold(title = "Haptics", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "On",
                    subtitle = "Light taps for key actions",
                    colors = colors,
                    value = if (enabled) "Selected" else null,
                    onClick = {
                        enabled = true
                        prefs.edit().putBoolean("haptics_enabled", true).apply()
                    },
                    showDivider = true
                )
                GrokSettingsRow(
                    title = "Off",
                    subtitle = "No vibration feedback",
                    colors = colors,
                    value = if (!enabled) "Selected" else null,
                    onClick = {
                        enabled = false
                        prefs.edit().putBoolean("haptics_enabled", false).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun LanguageSettingsPage(
    colors: GeneColors,
    onBack: () -> Unit
) {
    SettingsSubScaffold(title = "Language", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "System",
                    subtitle = "Follow this device’s language",
                    colors = colors,
                    value = "Selected"
                )
            }
            GrokHelpText(
                "Gene currently ships in English and follows your system locale for dates and numbers.",
                colors
            )
        }
    }
}

@Composable
private fun FloatingBubbleSettingsPage(
    colors: GeneColors,
    prefs: android.content.SharedPreferences,
    context: Context,
    onBack: () -> Unit
) {
    var bubble by remember { mutableStateOf(prefs.getBoolean("bubble_enabled", false)) }
    val needsPermission = bubble && !Settings.canDrawOverlays(context)

    fun applyBubble(next: Boolean) {
        bubble = next
        prefs.edit().putBoolean("bubble_enabled", next).apply()
        if (next && Settings.canDrawOverlays(context)) {
            context.startService(Intent(context, FloatingCaptureService::class.java))
        } else if (!next) {
            context.stopService(Intent(context, FloatingCaptureService::class.java))
        } else {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
    }

    SettingsSubScaffold(title = "Floating bubble", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Enable bubble",
                    subtitle = if (needsPermission) {
                        "Needs overlay permission"
                    } else {
                        "Show a capture bubble over other apps"
                    },
                    colors = colors,
                    toggle = bubble,
                    onToggle = { applyBubble(it) }
                )
            }
            if (needsPermission) {
                Spacer(Modifier.height(8.dp))
                GrokCard(colors = colors) {
                    GrokSettingsRow(
                        title = "Grant overlay permission",
                        colors = colors,
                        showChevron = true,
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    )
                }
            }
            GrokHelpText(
                "Long-press the bubble to pick a persona, open Gene, or close it.",
                colors
            )
        }
    }
}

@Composable
private fun FeedbackSettingsPage(
    colors: GeneColors,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    SettingsSubScaffold(title = "Send Feedback", colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                GrokSettingsRow(
                    title = "Email feedback",
                    subtitle = "Opens your mail app",
                    colors = colors,
                    showChevron = true,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:")
                            putExtra(Intent.EXTRA_EMAIL, arrayOf("feedback@gene.app"))
                            putExtra(Intent.EXTRA_SUBJECT, "Gene feedback")
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure {
                                Toast.makeText(context, "No mail app found", Toast.LENGTH_SHORT).show()
                            }
                    }
                )
            }
            GrokHelpText(
                "Tell us what’s broken, missing, or confusing. Include your app version if you can.",
                colors
            )
        }
    }
}

@Composable
private fun InfoSettingsPage(
    title: String,
    colors: GeneColors,
    onBack: () -> Unit,
    body: String
) {
    SettingsSubScaffold(title = title, colors = colors, onBack = onBack) {
        item {
            GrokCard(colors = colors) {
                Text(
                    body,
                    color = colors.textSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsScaffold(
    colors: GeneColors,
    onClose: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                GrokCloseButton(onClick = onClose, colors = colors)
            }
            content()
        }
    }
}

@Composable
private fun SettingsSubScaffold(
    title: String,
    colors: GeneColors,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                GrokBackButton(onClick = onBack, colors = colors)
                Spacer(Modifier.height(16.dp))
                Text(
                    title,
                    color = colors.textPrimary,
                    fontSize = 28.sp,
                    fontFamily = GeneFontFamily,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            content()
            item {
                Spacer(Modifier.height(24.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

private fun usageLabel(memories: Int, chats: Int): String {
    return when {
        memories == 0 && chats == 0 -> "Empty"
        else -> "$memories mem · $chats chats"
    }
}

@Composable
private fun SoftField(
    label: String,
    value: String,
    colors: GeneColors,
    password: Boolean = false,
    onChange: (String) -> Unit
) {
    Box(Modifier.padding(vertical = 10.dp).fillMaxWidth()) {
        Column {
            Text(label, color = colors.textSecondary, fontSize = 13.sp, fontFamily = GeneFontFamily)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                textStyle = TextStyle(color = colors.textPrimary, fontSize = 16.sp, fontFamily = GeneFontFamily),
                cursorBrush = SolidColor(colors.accent),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(GeneRadius.sm))
                    .background(colors.input)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}
