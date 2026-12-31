package de.thomaskuenneth.smsrelay

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.PackageManagerCompat
import androidx.core.content.UnusedAppRestrictionsConstants
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class MainActivity : ComponentActivity() {

    companion object {
        val TAG: String = MainActivity::class.java.simpleName
    }

    private val flow = MutableStateFlow(false)
    private val restricted = MutableStateFlow(false)
    private val permissions = arrayOf(
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.READ_SMS,
        Manifest.permission.RECEIVE_MMS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS
    )
    private val launcher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            flow.update { results.all { result -> result.value } }
            if (shouldOpenAppDetails(results, ::shouldShowRequestPermissionRationale)) {
                openAppDetails()
            }
        }

    private val unusedAppRestrictionsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            checkUnusedAppRestrictions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkPermissions()
        setContent {
            MaterialTheme(colorScheme = defaultColorScheme()) {
                val granted by flow.collectAsState()
                val unusedAppRestricted by restricted.collectAsState()
                val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
                val uiState by viewModel.uiState.collectAsState()
                val testMailSubject = stringResource(
                    R.string.test_mail_subject, stringResource(R.string.app_name)
                )
                val testMailText = stringResource(R.string.test_mail_text)
                SideEffect(viewModel) { viewModel.initialize() }
                MainScreen(
                    granted = granted,
                    unusedAppRestricted = unusedAppRestricted,
                    uiState = uiState,
                    fields = viewModel.fields,
                    callbacks = SettingsCallbacks(
                        onSendTestMail = {
                            viewModel.sendTestMail(testMailSubject, testMailText)
                        },
                        onContinue = viewModel::showMainUi
                    ),
                    requestPermissionsCallback = { launcher.launch(permissions) },
                    openUnusedAppRestrictionsCallback = ::openUnusedAppRestrictions,
                    openSettingsCallback = viewModel::showSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
        checkUnusedAppRestrictions()
    }

    private fun openUnusedAppRestrictions() {
        val intent = IntentCompat.createManageUnusedAppRestrictionsIntent(this, packageName)
        try {
            unusedAppRestrictionsLauncher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "openUnusedAppRestrictions()", e)
        }
    }

    private fun checkUnusedAppRestrictions() {
        val future = PackageManagerCompat.getUnusedAppRestrictionsStatus(this)
        future.addListener(
            { restricted.update { isUnusedAppRestricted(future.get()) } },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun openAppDetails() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "openAppDetails()", e)
        }
    }

    private fun checkPermissions() {
        flow.update {
            permissions.all { permission ->
                ContextCompat.checkSelfPermission(
                    this, permission
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
    }
}

@Composable
fun MainScreen(
    granted: Boolean,
    unusedAppRestricted: Boolean,
    uiState: SettingsUiState,
    fields: SettingsFields,
    callbacks: SettingsCallbacks,
    requestPermissionsCallback: () -> Unit,
    openUnusedAppRestrictionsCallback: () -> Unit,
    openSettingsCallback: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background)
            .imePadding()
            .fadingEdgeForScreens(reachesNavigationBar = !WindowInsets.isImeVisible)
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(CONTENT_SIDE_SPACING),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.welcome, stringResource(R.string.app_name)),
            style = MaterialTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 32.dp),
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!granted) {
            Text(
                text = stringResource(R.string.grant_permissions),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Button(onClick = requestPermissionsCallback) {
                Text(stringResource(R.string.button_grant_permissions))
            }
        } else {
            Text(
                text = stringResource(R.string.permissions_granted),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        if (unusedAppRestricted) {
            Text(
                text = stringResource(
                    R.string.unused_app_restrictions, stringResource(R.string.app_name)
                ),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 24.dp)
            )
            TextButton(
                onClick = openUnusedAppRestrictionsCallback,
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.button_unused_app_restrictions))
            }
        }
        if (uiState.showSettings) {
            SettingsSection(
                uiState = uiState,
                fields = fields,
                callbacks = callbacks,
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            FilledTonalButton(
                onClick = openSettingsCallback,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Text(stringResource(R.string.button_settings))
            }
        }
    }
}

fun shouldOpenAppDetails(
    results: Map<String, Boolean>,
    showsRationale: (String) -> Boolean
) = results.any { (permission, granted) -> !granted && !showsRationale(permission) }

fun isUnusedAppRestricted(status: Int) = when (status) {
    UnusedAppRestrictionsConstants.API_30_BACKPORT,
    UnusedAppRestrictionsConstants.API_30,
    UnusedAppRestrictionsConstants.API_31 -> true

    else -> false
}
