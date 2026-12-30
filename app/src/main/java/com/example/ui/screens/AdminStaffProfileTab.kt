package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppUpdateRelease
import com.example.data.model.ThemePreference
import com.example.data.model.UserProfile
import com.example.ui.components.GradientHeroBannerCard
import com.example.ui.components.IconBadgeStyle
import com.example.ui.components.InitialsMonogram
import com.example.ui.components.OutlinedEditorialCard
import com.example.ui.components.PortalAppDiagnosticsCard
import com.example.ui.components.PortalAppUpdateCheckSection
import com.example.ui.components.PortalCategoryTabItem
import com.example.ui.components.PortalCategoryTabStrip
import com.example.ui.components.PortalDesignStudioSection
import com.example.ui.components.PortalOutlinedActionButton
import com.example.ui.components.StylishIconBadge
import com.example.ui.components.currentPortalLayoutMetrics
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens
import com.example.ui.theme.PortalDesignConfig

@Composable
fun AdminStaffProfileTab(
  profile: UserProfile,
  isSuperAdmin: Boolean,
  coursesCount: Int,
  studentsCount: Int,
  staffCount: Int,
  appUpdateRelease: AppUpdateRelease?,
  isCheckingUpdates: Boolean = false,
  onInstallUpdate: () -> Unit,
  onCheckUpdates: () -> Unit,
  onSignOut: () -> Unit,
  initialCategory: String = "overview",
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  designConfig: PortalDesignConfig = LocalPortalDesignConfig.current,
  onSelectThemePreference: (ThemePreference) -> Unit = {},
  onUpdateDesignConfig: (PortalDesignConfig) -> Unit = {},
  onOpenDesignStudio: () -> Unit = {},
  onFeedbackMessage: (String) -> Unit = {},
) {
  val tokens = LocalPortalGlassTokens.current
  val hasUpdate = appUpdateRelease?.isUpdateAvailable(BuildConfig.VERSION_CODE) == true
  var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }

  val profileTabs = remember(hasUpdate) {
    listOf(
      PortalCategoryTabItem("overview", "Overview", Icons.Filled.Dashboard, testTag = "admin_profile_cat_overview"),
      PortalCategoryTabItem("appearance", "Appearance", Icons.Filled.Palette, testTag = "admin_profile_cat_appearance"),
      PortalCategoryTabItem("account", "Account", Icons.Filled.Badge, testTag = "admin_profile_cat_account"),
      PortalCategoryTabItem(
        key = "check_update",
        label = "Check Update",
        icon = Icons.Filled.SystemUpdate,
        badgeCount = if (hasUpdate) 1 else null,
        testTag = "admin_profile_cat_check_update",
      ),
    )
  }

  val roleLabel = if (isSuperAdmin) "Super Admin" else "Staff Member"
  val roleAccent = if (isSuperAdmin) tokens.primaryAccent else tokens.tealAccent
  val metrics = currentPortalLayoutMetrics()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .imePadding()
      .testTag("admin_profile_lazy_list"),
    contentPadding = metrics.listContentPadding(hasFab = false),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      PortalCategoryTabStrip(
        tabs = profileTabs,
        selectedKey = selectedCategory,
        onSelect = { selectedCategory = it },
        modifier = Modifier.testTag("admin_profile_category_tabs"),
      )
    }

    item {
      GradientHeroBannerCard(
        accentColor = roleAccent,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          InitialsMonogram(
            name = profile.displayName.ifBlank { roleLabel },
            size = 72.dp,
            containerColor = Color.White.copy(alpha = 0.22f),
            contentColor = Color.White,
          )
          Text(
            text = profile.displayName.ifBlank { roleLabel },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text = profile.email,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
          )
          Surface(
            color = Color.White.copy(alpha = 0.20f),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = if (isSuperAdmin) "SUPER ADMIN ACCESS" else "STAFF PORTAL ACCESS",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    if (selectedCategory == "overview" || selectedCategory == "account") {
      item {
        OutlinedEditorialCard(
          modifier = Modifier.fillMaxWidth(),
          accentColor = roleAccent,
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            AdminProfileDetailRow(
              icon = if (isSuperAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.VerifiedUser,
              label = "Portal Role",
              value = roleLabel,
              accentColor = roleAccent,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            AdminProfileDetailRow(
              icon = Icons.Filled.Email,
              label = "Signed-In Account",
              value = profile.email.ifBlank { "Verified Google Account" },
              accentColor = roleAccent,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            AdminProfileDetailRow(
              icon = Icons.Filled.MenuBook,
              label = "Active Courses",
              value = "$coursesCount course(s)",
              accentColor = roleAccent,
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            AdminProfileDetailRow(
              icon = Icons.Filled.School,
              label = "Managed Students",
              value = "$studentsCount student(s)",
              accentColor = roleAccent,
            )
            if (isSuperAdmin) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
              AdminProfileDetailRow(
                icon = Icons.Filled.Badge,
                label = "Staff Team",
                value = "$staffCount member(s)",
                accentColor = roleAccent,
              )
            }
          }
        }
      }
    }

    if (selectedCategory == "appearance") {
      item {
        PortalDesignStudioSection(
          themePreference = themePreference,
          designConfig = designConfig,
          onSelectThemePreference = onSelectThemePreference,
          onUpdateDesignConfig = onUpdateDesignConfig,
        )
      }
    }

    if (selectedCategory == "overview" || selectedCategory == "appearance" || selectedCategory == "account") {
      item {
        PortalAppDiagnosticsCard(
          roleLabel = roleLabel,
          onOpenDesignStudio = {
            if (selectedCategory == "appearance") {
              onOpenDesignStudio()
            } else {
              selectedCategory = "appearance"
            }
          },
          onCacheCleared = onFeedbackMessage,
        )
      }
    }

    if (selectedCategory == "overview" || selectedCategory == "check_update") {
      item {
        PortalAppUpdateCheckSection(
          appUpdateRelease = appUpdateRelease,
          currentVersionCode = BuildConfig.VERSION_CODE,
          currentVersionName = BuildConfig.VERSION_NAME,
          isChecking = isCheckingUpdates,
          onInstallUpdate = onInstallUpdate,
          onCheckUpdates = onCheckUpdates,
          installButtonTestTag = "admin_profile_install_update_button",
          checkButtonTestTag = "admin_profile_check_update_button",
        )
      }
    }

    item {
      PortalOutlinedActionButton(
        onClick = onSignOut,
        accentColor = tokens.dangerText,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_profile_sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.sign_out))
      }
    }
  }
}

@Composable
private fun AdminProfileDetailRow(
  icon: ImageVector,
  label: String,
  value: String,
  accentColor: Color,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    StylishIconBadge(
      icon = icon,
      contentDescription = label,
      accentColor = accentColor,
      size = 36.dp,
      iconSize = 18.dp,
      style = IconBadgeStyle.DUOTONE_PILL,
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
