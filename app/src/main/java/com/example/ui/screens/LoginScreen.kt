package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ThemePreference
import com.example.ui.components.AuroraBackground
import com.example.ui.components.ProvidePortalLayoutMetrics
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalPortalDesignConfig
import com.example.ui.theme.LocalPortalGlassTokens

@Composable
fun LoginScreen(
  isSigningIn: Boolean,
  errorMessage: String?,
  onSignInClick: (Activity) -> Unit,
  onClearError: () -> Unit,
  themePreference: ThemePreference = ThemePreference.SYSTEM,
  onCycleTheme: () -> Unit = {},
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val tokens = LocalPortalGlassTokens.current
  val designConfig = LocalPortalDesignConfig.current

  AuroraBackground {
    ProvidePortalLayoutMetrics(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .imePadding(),
    ) { metrics ->
      val outerHorizontalPadding = if (metrics.isVeryCompactWidth) 16.dp else 24.dp
      val outerVerticalPadding = if (metrics.isCompactHeight) 12.dp else 20.dp
      val logoSize = if (metrics.isCompactHeight || metrics.isVeryCompactWidth) 88.dp else 108.dp

      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = outerHorizontalPadding, vertical = outerVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Compact top bar with brand mark + theme switcher
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = tokens.primaryAccentBg,
              modifier = Modifier.size(34.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.School,
                  contentDescription = null,
                  tint = tokens.primaryAccent,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Text(
              text = "Learning Portal",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          ThemeToggleButton(
            themePreference = themePreference,
            onCycleTheme = onCycleTheme,
          )
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))
        Spacer(modifier = Modifier.height(16.dp))

        // Clean centered app emblem honoring active corner preset
        Surface(
          shape = RoundedCornerShape(designConfig.corners.largeDp),
          color = tokens.glassSurfaceElevated,
          border = BorderStroke(1.dp, tokens.glassBorder),
          shadowElevation = 0.dp,
          modifier = Modifier.size(logoSize),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_launcher_art),
            contentDescription = stringResource(R.string.portal_full_title),
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(designConfig.corners.largeDp))
              .testTag("login_app_logo"),
            contentScale = ContentScale.Crop,
          )
        }

        Spacer(modifier = Modifier.height(if (metrics.isCompactHeight) 14.dp else 20.dp))

        Column(
          modifier = Modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = stringResource(R.string.portal_full_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
          )

          if (!errorMessage.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = RoundedCornerShape(designConfig.corners.mediumDp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Button(
            onClick = {
              onClearError()
              activity?.let { onSignInClick(it) }
            },
            enabled = !isSigningIn && activity != null,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .minimumInteractiveComponentSize()
              .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(designConfig.corners.buttonDp),
            colors = ButtonDefaults.buttonColors(
              containerColor = tokens.primaryButtonBg,
              contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(
              defaultElevation = 0.dp,
              pressedElevation = 0.dp,
            ),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = "Signing in...",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.Login,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = stringResource(R.string.sign_in_with_google),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Spacer(modifier = Modifier.weight(1f, fill = true))
      }
    }
  }
}
