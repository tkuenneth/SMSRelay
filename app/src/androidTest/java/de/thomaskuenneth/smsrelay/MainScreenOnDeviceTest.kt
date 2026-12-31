package de.thomaskuenneth.smsrelay

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainScreenOnDeviceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var continued = false
    private var restrictionsOpened = false
    private var settingsOpened = false
    private lateinit var fields: SettingsFields

    private fun string(resId: Int) = context.getString(resId)

    private fun restrictionsMessage() = context.getString(
        R.string.unused_app_restrictions, string(R.string.app_name)
    )

    private fun show(
        settings: SmtpSettings = COMPLETE,
        uiState: SettingsUiState = SettingsUiState(),
        granted: Boolean = true,
        unusedAppRestricted: Boolean = false
    ) {
        fields = SettingsFields(settings)
        composeTestRule.setContent {
            MainScreen(
                granted = granted,
                unusedAppRestricted = unusedAppRestricted,
                uiState = uiState,
                fields = fields,
                callbacks = SettingsCallbacks(
                    onSendTestMail = {},
                    onContinue = { continued = true }
                ),
                requestPermissionsCallback = {},
                openUnusedAppRestrictionsCallback = { restrictionsOpened = true },
                openSettingsCallback = { settingsOpened = true }
            )
        }
    }

    @Test
    fun aRestrictedAppAsksTheUserToKeepItActive() {
        show(unusedAppRestricted = true)

        composeTestRule.onNodeWithText(restrictionsMessage()).assertExists()
        composeTestRule.onNodeWithText(string(R.string.button_unused_app_restrictions))
            .performClick()

        assertTrue(restrictionsOpened)
    }

    @Test
    fun anUnrestrictedAppSaysNothingAboutBeingPaused() {
        show()

        composeTestRule.onNodeWithText(restrictionsMessage()).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.button_unused_app_restrictions))
            .assertDoesNotExist()
    }

    @Test
    fun incompleteSettingsShowTheFieldsAndRefuseToContinue() {
        show(settings = COMPLETE.copy(password = ""))

        composeTestRule.onNodeWithText(string(R.string.label_host)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.label_password)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.label_to)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.button_continue)).assertIsNotEnabled()
        composeTestRule.onNodeWithText(string(R.string.button_test_mail)).assertIsNotEnabled()
    }

    @Test
    fun completeSettingsLetTheUserContinue() {
        show()

        composeTestRule.onNodeWithText(string(R.string.button_test_mail)).assertIsEnabled()
        composeTestRule.onNodeWithText(string(R.string.button_continue)).assertIsEnabled()
        composeTestRule.onNodeWithText(string(R.string.button_continue)).performClick()

        assertTrue(continued)
    }

    @Test
    fun theMainUiHidesTheFieldsAndLeadsBackToThem() {
        show(uiState = SettingsUiState(showSettings = false))

        composeTestRule.onNodeWithText(string(R.string.label_host)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.button_settings)).performClick()

        assertTrue(settingsOpened)
    }

    @Test
    fun anImpossiblePortIsMarked() {
        show(settings = COMPLETE.copy(port = "99999"))

        composeTestRule.onNodeWithText(string(R.string.error_port)).assertExists()
    }

    @Test
    fun anIncompleteAddressIsMarked() {
        show(settings = COMPLETE.copy(to = "inbox"))

        composeTestRule.onNodeWithText(string(R.string.error_address)).assertExists()
    }

    @Test
    fun aValidPortIsNotMarked() {
        show()

        composeTestRule.onNodeWithText(string(R.string.error_port)).assertDoesNotExist()
        composeTestRule.onNodeWithText(string(R.string.error_address)).assertDoesNotExist()
    }

    @Test
    fun theResultOfATestMailIsShown() {
        show(uiState = SettingsUiState(testMailResult = TestMailResult.Failed))

        composeTestRule.onNodeWithText(string(R.string.test_mail_failed)).assertExists()
    }

    @Test
    fun aTestMailThatIsOnItsWayBlocksTheButton() {
        show(uiState = SettingsUiState(testMailResult = TestMailResult.Sending))

        composeTestRule.onNodeWithText(string(R.string.test_mail_sending)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.button_test_mail)).assertIsNotEnabled()
    }

    @Test
    fun whatIsTypedIntoTheServerFieldReachesTheState() {
        show(settings = SmtpSettings())

        composeTestRule.onNodeWithText(string(R.string.label_host)).performTextInput("smtp")

        assertEquals("smtp", fields.host.text.toString())
    }

    @Test
    fun thePortFieldTakesDigitsOnly() {
        show(settings = SmtpSettings())
        val port = composeTestRule.onNodeWithText(string(R.string.label_port))

        port.performTextInput("5")
        port.performTextInput("a")
        port.performTextInput("8")

        assertEquals("58", fields.port.text.toString())
    }

    @Test
    fun thePortFieldStopsAtTheLengthOfAPortNumber() {
        show(settings = SmtpSettings())
        val port = composeTestRule.onNodeWithText(string(R.string.label_port))
        val highest = PORT_RANGE.last.toString()

        port.performTextInput(highest)
        port.performTextInput("9")

        assertEquals(highest, fields.port.text.toString())
    }

    @Test
    fun missingPermissionsAreAskedForAboveTheSettings() {
        show(granted = false)

        composeTestRule.onNodeWithText(string(R.string.button_grant_permissions)).assertExists()
        composeTestRule.onNodeWithText(string(R.string.label_host)).assertExists()
    }

    private companion object {
        val COMPLETE = SmtpSettings(
            host = "smtp.example.com",
            port = "587",
            username = "relay",
            password = "secret",
            from = "relay@example.com",
            to = "inbox@example.com"
        )
    }
}
