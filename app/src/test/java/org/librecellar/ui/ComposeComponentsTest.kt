package org.librecellar.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.librecellar.data.model.CellarLocation
import org.librecellar.data.repository.WineRepository
import org.librecellar.ui.cellar.CellarDesignScreen
import org.librecellar.ui.components.CountryDropdownSelect
import org.librecellar.ui.components.GrapeTagInput
import org.librecellar.ui.components.ServerVersionBanner
import org.librecellar.ui.settings.ServerSettingsScreen
import org.robolectric.RobolectricTestRunner

/** UI tests for the input components that the Material3 1.5 / Compose 1.13 upgrade touched. */
@RunWith(RobolectricTestRunner::class)
class ComposeComponentsTest {

  @get:Rule val compose = createComposeRule()

  @Test
  fun `country dropdown filters and selects a country`() {
    var selected: String? = null
    compose.setContent {
      var country by remember { mutableStateOf<String?>(null) }
      CountryDropdownSelect(
        selectedCountry = country,
        onCountrySelected = {
          country = it
          selected = it
        },
      )
    }

    compose.onNodeWithTag("country_dropdown_select").performClick()
    compose.onNodeWithTag("country_dropdown_select").performTextInput("Fran")
    compose.onNodeWithTag("country_option_FR").performClick()

    assertEquals("France", selected)
  }

  @Test
  fun `grape input adds suggestions and registers new grapes`() {
    var grapes = emptyList<String>()
    val registered = mutableListOf<String>()
    compose.setContent {
      var selection by remember { mutableStateOf(emptyList<String>()) }
      GrapeTagInput(
        selectedGrapes = selection,
        onGrapesChange = {
          selection = it
          grapes = it
        },
        availableGrapes = listOf("Merlot", "Malbec"),
        onNewGrapeEntered = { registered += it },
      )
    }

    compose.onNodeWithTag("grape_tag_input").performTextInput("Mer")
    compose.onNodeWithTag("grape_tag_input_suggestion_Merlot").performClick()
    assertEquals(listOf("Merlot"), grapes)
    assertTrue(registered.isEmpty())

    // A comma finishes a grape that is not in the list yet
    compose.onNodeWithTag("grape_tag_input").performTextInput("Rkatsiteli,")
    assertEquals(listOf("Merlot", "Rkatsiteli"), grapes)
    assertEquals(listOf("Rkatsiteli"), registered)
  }

  @Test
  fun `server password is hidden until shown`() {
    val repository = WineRepository(ApplicationProvider.getApplicationContext<Context>())
    compose.setContent { ServerSettingsScreen(repository) }

    val password = compose.onNodeWithTag("settings_password_input")
    password.performScrollTo()
    password.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    password.performTextInput("s3cret-pass")
    // The field keeps the real text; only what is drawn is masked
    assertEquals("s3cret-pass", password.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    assertFalse(shownText().contains("s3cret"))

    compose.onNodeWithContentDescription("Show password").performClick()
    assertEquals("s3cret-pass", shownText())

    compose.onNodeWithContentDescription("Hide password").performClick()
    assertFalse(shownText().contains("s3cret"))
  }

  @Test
  fun `cellar opens with the default rack and the star changes it`() {
    val racks = listOf(
      CellarLocation(id = "a", name = "Rack A"),
      CellarLocation(id = "b", name = "Rack B"),
      CellarLocation(id = "c", name = "Fridge"),
    )
    var defaultId by mutableStateOf<String?>("b")
    var selectedId by mutableStateOf<String?>(null)
    compose.setContent {
      CellarDesignScreen(
        locations = racks,
        wines = emptyList(),
        onAddLocation = {},
        onUpdateLocation = {},
        onDeleteLocation = {},
        onAssignSlot = { _, _, _, _ -> },
        onWineSelected = {},
        defaultLocationId = defaultId,
        onSetDefaultLocation = {
          defaultId = it
          true
        },
        selectedLocationId = selectedId,
        onSelectLocation = { selectedId = it },
      )
    }

    // Opens with the default rack, not the first or last one
    compose.onNodeWithTag("location_chip_b").assertIsSelected()
    compose.onNodeWithTag("location_chip_a").assertIsNotSelected()
    compose.onNodeWithContentDescription("Default rack (tap to unset)").assertExists()

    // A rack picked stays selected; the star makes it the default, listed first
    compose.onNodeWithTag("location_chip_c").performClick()
    assertEquals("c", selectedId)
    compose.onNodeWithTag("location_chip_c").assertIsSelected()
    compose.onNodeWithContentDescription("Make this the default rack").performClick()
    compose.waitForIdle()
    assertEquals("c", defaultId)
    assertTrue(chipLeft("c") < chipLeft("a") && chipLeft("a") < chipLeft("b"))

    // Tapping the filled star clears the default
    compose.onNodeWithContentDescription("Default rack (tap to unset)").performClick()
    compose.waitForIdle()
    assertEquals(null, defaultId)
  }

  private fun chipLeft(id: String): Float =
    compose.onNodeWithTag("location_chip_$id").fetchSemanticsNode().boundsInRoot.left

  @Test
  fun `version banner explains the problem and retries`() {
    var retries = 0
    compose.setContent { ServerVersionBanner(problem = "Upgrade the server", onRetry = { retries++ }) }

    compose.onNodeWithText("Upgrade the server").assertExists()
    compose.onNodeWithTag("server_version_retry").performClick()
    assertEquals(1, retries)
  }

  /** The password field's text as laid out on screen. */
  private fun shownText(): String {
    val layouts = mutableListOf<TextLayoutResult>()
    compose
      .onNodeWithTag("settings_password_input")
      .fetchSemanticsNode()
      .config[SemanticsActions.GetTextLayoutResult]
      .action
      ?.invoke(layouts)
    return layouts.first().layoutInput.text.text
  }
}
