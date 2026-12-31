package de.thomaskuenneth.smsrelay

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PermissionRefreshOnResumeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private val appContext = instrumentation.targetContext

    @Test
    fun permissionsGrantedOutsideTheAppAreNoticedWhenItComesBack() {
        composeRule.onNodeWithText(appContext.getString(R.string.grant_permissions))
            .assertIsDisplayed()

        grantEveryRuntimePermission()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()

        composeRule.onNodeWithText(appContext.getString(R.string.permissions_granted))
            .assertIsDisplayed()
    }

    private fun grantEveryRuntimePermission() {
        val packageManager = appContext.packageManager
        val requested = packageManager.getPackageInfo(
            appContext.packageName, PackageManager.GET_PERMISSIONS
        ).requestedPermissionsOf()
        requested.filter { packageManager.isDangerous(it) }.forEach { permission ->
            instrumentation.uiAutomation.grantRuntimePermission(appContext.packageName, permission)
        }
    }

    private fun PackageInfo.requestedPermissionsOf() = requestedPermissions?.toList().orEmpty()

    private fun PackageManager.isDangerous(permission: String) = runCatching {
        getPermissionInfo(permission, 0).protection == PermissionInfo.PROTECTION_DANGEROUS
    }.getOrDefault(false)
}
