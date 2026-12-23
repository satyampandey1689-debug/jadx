package com.jadxmobile.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.jadxmobile.app.ui.JadxWorkspaceScreen
import com.jadxmobile.app.ui.MainViewModel
import com.jadxmobile.app.ui.i18n.stringsFor
import com.jadxmobile.app.ui.theme.JadxMobileTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val pickApkLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.decompileFromUri(uri)
        }
    }

    private val exportZipLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            val s = stringsFor(viewModel.uiState.value.language)
            viewModel.exportProjectZipToUri(uri, s.fileSavedToast)
        }
    }

    private val saveApkLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            val s = stringsFor(viewModel.uiState.value.language)
            viewModel.saveRebuiltApkToUri(uri, s.fileSavedToast)
        }
    }

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            JadxMobileTheme {
                JadxWorkspaceScreen(
                    viewModel = viewModel,
                    onPickSystemFile = {
                        pickApkLauncher.launch(arrayOf("*/*"))
                    },
                    onExportZip = { suggestedName ->
                        exportZipLauncher.launch(suggestedName)
                    },
                    onSaveRebuiltApk = { suggestedName ->
                        saveApkLauncher.launch(suggestedName)
                    },
                    onShareOrInstallRebuiltApk = { apkPath ->
                        shareApkFile(File(apkPath))
                    },
                    onOpenTermux = {
                        openTermuxApp()
                    }
                )
            }
        }
    }

    private fun shareApkFile(apkFile: File) {
        if (!apkFile.isFile) return
        val uri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            apkFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, apkFile.name))
    }

    private fun openTermuxApp() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("jadx", "jadx-web"))
        val launch = packageManager.getLaunchIntentForPackage("com.termux")
        if (launch != null) {
            Toast.makeText(this, "Copied: jadx-web", Toast.LENGTH_SHORT).show()
            startActivity(launch)
        } else {
            val s = stringsFor(viewModel.uiState.value.language)
            viewModel.showToast(s.termuxNotInstalled)
        }
    }
}
