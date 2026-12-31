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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class MainActivity : ComponentActivity() {

    companion object {
        val TAG: String = MainActivity::class.java.simpleName
    }

    private val flow = MutableStateFlow(false)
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkPermissions()
        setContent {
            MaterialTheme(colorScheme = defaultColorScheme()) {
                val granted by flow.collectAsState()
                val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
                val uiState by viewModel.uiState.collectAsState()
                val testMailSubject = stringResource(
                    R.string.test_mail_subject, stringResource(R.string.app_name)
                )
                val testMailText = stringResource(R.string.test_mail_text)
                SideEffect(viewModel) { viewModel.initialize() }
                MainScreen(
                    granted = granted,
                    uiState = uiState,
                    fields = viewModel.fields,
                    callbacks = SettingsCallbacks(
                        onSendTestMail = {
                            viewModel.sendTestMail(testMailSubject, testMailText)
                        },
                        onContinue = viewModel::showMainUi
                    ),
                    requestPermissionsCallback = { launcher.launch(permissions) },
                    openSettingsCallback = viewModel::showSettings
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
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
    uiState: SettingsUiState,
    fields: SettingsFields,
    callbacks: SettingsCallbacks,
    requestPermissionsCallback: () -> Unit,
    openSettingsCallback: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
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
