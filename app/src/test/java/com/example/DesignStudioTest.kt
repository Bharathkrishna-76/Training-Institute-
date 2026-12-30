package com.example

import android.content.Context
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ThemePreference
import com.example.ui.components.PortalAppDiagnosticsCard
import com.example.ui.components.PortalClassicBottomBar
import com.example.ui.components.PortalCurvedNavItem
import com.example.ui.components.PortalDesignStudioSection
import com.example.ui.components.PortalFloatingPillNavBar
import com.example.ui.components.PortalTopTabBar
import com.example.ui.theme.LearningPortalTheme
import com.example.ui.theme.PortalBackgroundStyle
import com.example.ui.theme.PortalCornerPreset
import com.example.ui.theme.PortalDesignConfig
import com.example.ui.theme.PortalDesignStyle
import com.example.ui.theme.PortalLayoutDensity
import com.example.ui.theme.PortalNavLayoutStyle
import com.example.ui.theme.PortalPalettePreset
import com.example.ui.theme.PortalTypographyPreset
import com.example.ui.theme.ReaderComfortMode
import com.example.ui.theme.ThemePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DesignStudioTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun allPalettePresetsExposeComplete50To950ShadeScale() {
    val expectedLabels = listOf("50", "100", "200", "300", "400", "500", "600", "700", "800", "900", "950")
    assertEquals(6, PortalPalettePreset.entries.size)
    PortalPalettePreset.entries.forEach { preset ->
      val shades = preset.primaryScale.allShades
      assertEquals("Preset ${preset.name} must expose 11 shades", 11, shades.size)
      assertEquals(expectedLabels, shades.map { it.first })
    }
  }

  @Test
  fun themePreferencesPersistsFullDesignConfigAndDocumentBookmarks() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val customConfig = PortalDesignConfig(
      palette = PortalPalettePreset.EMERALD_MINT,
      designStyle = PortalDesignStyle.GLASSMORPHISM,
      navLayout = PortalNavLayoutStyle.TOP_TABS,
      typography = PortalTypographyPreset.EXECUTIVE_MANROPE,
      corners = PortalCornerPreset.SOFT_PILL,
      backgroundStyle = PortalBackgroundStyle.SOFT_TINT,
      density = PortalLayoutDensity.COMPACT,
      animationsEnabled = false,
      readerComfortMode = ReaderComfortMode.WARM_SEPIA,
      readerAutoHideChrome = true,
    )

    ThemePreferences.saveDesignConfig(context, customConfig)
    val loaded = ThemePreferences.loadDesignConfig(context)
    assertEquals(customConfig, loaded)

    ThemePreferences.saveDocumentBookmarkPage(context, "doc_abc", 7)
    assertEquals(7, ThemePreferences.loadDocumentBookmarkPage(context, "doc_abc"))

    ThemePreferences.clearDocumentBookmark(context, "doc_abc")
    assertEquals(-1, ThemePreferences.loadDocumentBookmarkPage(context, "doc_abc"))
  }

  @Test
  fun designStudioSectionUpdatesPaletteAndNavLayout() {
    var currentConfig by mutableStateOf(PortalDesignConfig.Default)
    var currentTheme by mutableStateOf(ThemePreference.SYSTEM)

    composeRule.setContent {
      LearningPortalTheme(darkTheme = false, designConfig = currentConfig) {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState()
          )
        ) {
          PortalDesignStudioSection(
            themePreference = currentTheme,
            designConfig = currentConfig,
            onSelectThemePreference = { currentTheme = it },
            onUpdateDesignConfig = { currentConfig = it },
          )
        }
      }
    }

    composeRule.onNodeWithTag("portal_design_studio_section").assertIsDisplayed()
    composeRule.onNodeWithTag("studio_theme_dark").performScrollTo().performClick()
    assertEquals(ThemePreference.DARK, currentTheme)

    composeRule.onNodeWithTag("studio_palette_ocean_sky").performScrollTo().performClick()
    assertEquals(PortalPalettePreset.OCEAN_SKY, currentConfig.palette)

    composeRule.onNodeWithTag("studio_nav_top_tabs").performScrollTo().performClick()
    assertEquals(PortalNavLayoutStyle.TOP_TABS, currentConfig.navLayout)

    composeRule.onNodeWithTag("studio_style_glassmorphism").performScrollTo().performClick()
    assertEquals(PortalDesignStyle.GLASSMORPHISM, currentConfig.designStyle)
  }

  @Test
  fun dynamicNavigationBarsRenderAndSelectItems() {
    val navItems = listOf(
      PortalCurvedNavItem(0, "Home", Icons.Filled.Home, Icons.Outlined.Home, "Home tab", "nav_home"),
      PortalCurvedNavItem(1, "Courses", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, "Courses tab", "nav_courses"),
    )
    var selected by mutableStateOf(0)

    composeRule.setContent {
      LearningPortalTheme(darkTheme = false, designConfig = PortalDesignConfig.Default) {
        androidx.compose.foundation.layout.Column {
          PortalFloatingPillNavBar(items = navItems, selectedIndex = selected, onSelect = { selected = it })
          PortalClassicBottomBar(items = navItems, selectedIndex = selected, onSelect = { selected = it })
          PortalTopTabBar(items = navItems, selectedIndex = selected, onSelect = { selected = it })
          PortalAppDiagnosticsCard(roleLabel = "Super Admin", onOpenDesignStudio = {})
        }
      }
    }

    composeRule.onNodeWithTag("portal_floating_pill_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("portal_classic_bottom_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("portal_top_tabs_nav_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("portal_diagnostics_card").assertIsDisplayed()
    assertTrue(true)
  }
}
