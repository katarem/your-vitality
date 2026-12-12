package com.katarem.yourvitality

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.katarem.yourvitality.domain.profile.ActivityLevel
import com.katarem.yourvitality.domain.profile.Sex
import com.katarem.yourvitality.domain.profile.WeightGoal
import com.katarem.yourvitality.navigation.TopLevelDestination
import com.katarem.yourvitality.ui.profile.ProfileTags
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The profile tab computes and shows the daily calorie target with the real app wiring (fixed clock: 2027-01-04). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class ProfileFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun maleMaintainingWeightSeesTargetWithoutFloorNotice() {
        openProfileTab()

        fillAndSave(
            birthDate = "1996-06-15",
            sex = Sex.MALE,
            weightKg = "80",
            heightCm = "180",
            activityLevel = ActivityLevel.MODERATE,
            goal = WeightGoal.MAINTAIN,
        )

        awaitText("2759 kcal/day")
        composeRule.onNodeWithTag(ProfileTags.TARGET).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(ProfileTags.FLOOR_NOTICE).assertDoesNotExist()
        composeRule.onNodeWithText(FLOOR_NOTICE_EN).assertDoesNotExist()
    }

    @Test
    fun sedentaryWomanLosingWeightSeesFlooredTargetWithNotice() {
        openProfileTab()

        fillAndSave(
            birthDate = "2001-06-15",
            sex = Sex.FEMALE,
            weightKg = "60",
            heightCm = "165",
            activityLevel = ActivityLevel.SEDENTARY,
            goal = WeightGoal.LOSE,
        )

        awaitText("1345 kcal/day")
        composeRule.onNodeWithText(FLOOR_NOTICE_EN).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "es")
    fun spanishLocaleShowsTargetAndFloorNoticeInSpanish() {
        openProfileTab()

        fillAndSave(
            birthDate = "2001-06-15",
            sex = Sex.FEMALE,
            weightKg = "60",
            heightCm = "165",
            activityLevel = ActivityLevel.SEDENTARY,
            goal = WeightGoal.LOSE,
        )

        awaitText("1345 kcal/día")
        composeRule.onNodeWithText(FLOOR_NOTICE_ES).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun invalidInputShowsFieldErrorsAndNoTarget() {
        openProfileTab()

        fillAndSave(
            birthDate = "2027-01-05",
            sex = Sex.MALE,
            weightKg = "20",
            heightCm = "180",
            activityLevel = ActivityLevel.MODERATE,
            goal = WeightGoal.MAINTAIN,
        )

        composeRule.onNodeWithText("The date cannot be in the future").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Weight must be between 30 and 300 kg").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag(ProfileTags.TARGET).assertDoesNotExist()
    }

    /** A text field inside the dialog brings up a keyboard, and every keyboard change makes the dialog jump. */
    @Test
    fun datePickerDialogHasNoTextInput() {
        openProfileTab()

        openDatePicker()

        val insidePicker = hasAnyAncestor(hasTestTag(ProfileTags.BIRTH_DATE_PICKER))
        composeRule.onAllNodes(hasSetTextAction() and insidePicker).assertCountEquals(0)
        composeRule
            .onAllNodes(hasContentDescription("input mode", substring = true, ignoreCase = true) and insidePicker)
            .assertCountEquals(0)
    }

    @Test
    fun pickingDayInCalendarFillsBirthDateField() {
        openProfileTab()
        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE).performScrollTo().performTextReplacement("1996-06-15")

        openDatePicker()
        composeRule
            .onNode(
                hasText("June 20, 1996", substring = true) and hasClickAction() and
                    hasAnyAncestor(hasTestTag(ProfileTags.BIRTH_DATE_PICKER)),
            ).performClick()
        composeRule.onNodeWithText("OK").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE_PICKER).assertDoesNotExist()
        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE).assert(hasText("1996-06-20"))
    }

    private fun openDatePicker() {
        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE_PICKER_BUTTON).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE_PICKER).assertExists()
    }

    private fun openProfileTab() {
        composeRule.onNodeWithTag(TopLevelDestination.PROFILE.testTag).performClick()
        composeRule.waitForIdle()
    }

    @Suppress("LongParameterList")
    private fun fillAndSave(
        birthDate: String,
        sex: Sex,
        weightKg: String,
        heightCm: String,
        activityLevel: ActivityLevel,
        goal: WeightGoal,
    ) {
        composeRule.onNodeWithTag(ProfileTags.BIRTH_DATE).performScrollTo().performTextReplacement(birthDate)
        composeRule.onNodeWithTag(ProfileTags.sex(sex)).performScrollTo().performClick()
        composeRule.onNodeWithTag(ProfileTags.WEIGHT).performScrollTo().performTextReplacement(weightKg)
        composeRule.onNodeWithTag(ProfileTags.HEIGHT).performScrollTo().performTextReplacement(heightCm)
        composeRule.onNodeWithTag(ProfileTags.activityLevel(activityLevel)).performScrollTo().performClick()
        composeRule.onNodeWithTag(ProfileTags.goal(goal)).performScrollTo().performClick()
        composeRule.onNodeWithTag(ProfileTags.SAVE).performScrollTo().performClick()
    }

    /** Saving goes through DataStore on the IO dispatcher, so the result appears asynchronously. */
    @OptIn(ExperimentalTestApi::class)
    private fun awaitText(text: String) {
        composeRule.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = SAVE_TIMEOUT_MILLIS)
    }

    private companion object {
        const val SAVE_TIMEOUT_MILLIS = 5_000L
        const val FLOOR_NOTICE_EN =
            "Your target was raised to a safe minimum: it never goes below your basal metabolic rate " +
                "or 1200 kcal (women) / 1500 kcal (men)."
        const val FLOOR_NOTICE_ES =
            "Tu objetivo se ha elevado a un mínimo seguro: nunca baja de tu metabolismo basal " +
                "ni de 1200 kcal (mujeres) / 1500 kcal (hombres)."
    }
}
