package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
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
import com.example.ui.components.GlassCard
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.bounceClick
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

  AuroraBackground {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopEnd),
        horizontalArrangement = Arrangement.End,
      ) {
        ThemeToggleButton(
          themePreference = themePreference,
          onCycleTheme = onCycleTheme,
        )
      }

      val tokens = LocalPortalGlassTokens.current
      GlassCard(
        shape = RoundedCornerShape(28.dp),
        elevated = true,
        accentColor = tokens.primaryAccent,
        modifier = Modifier
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .align(Alignment.Center),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.size(112.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_art),
              contentDescription = stringResource(R.string.portal_full_title),
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .testTag("login_app_logo"),
              contentScale = ContentScale.Crop,
            )
          }

          Text(
            text = stringResource(R.string.portal_full_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
          )

          if (!errorMessage.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer,
              shape = MaterialTheme.shapes.small,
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

          Button(
            onClick = {
              onClearError()
              activity?.let { onSignInClick(it) }
            },
            enabled = !isSigningIn && activity != null,
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .minimumInteractiveComponentSize()
              .bounceClick(enabled = !isSigningIn && activity != null)
              .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          ) {
            if (isSigningIn) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
              )
              Spacer(Modifier.width(12.dp))
              Text("Signing in...", style = MaterialTheme.typography.labelLarge)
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
              )
            }
          }
        }
      }
    }
  }
}
