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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
import org.librecellar.data.repository.WineRepository
import org.librecellar.ui.components.CountryDropdownSelect
import org.librecellar.ui.components.GrapeTagInput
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
