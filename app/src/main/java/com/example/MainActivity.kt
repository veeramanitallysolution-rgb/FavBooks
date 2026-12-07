package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppFontStyle
import com.example.data.model.AppThemeMode
import com.example.data.repository.BookshelfRepository
import com.example.data.repository.ThemePreferencesStore
import com.example.notifications.ReadingReminderScheduler
import com.example.ui.screens.MainLibraryRoot
import com.example.ui.theme.DigitalBookshelfTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigitalBookshelfApp(launchIntent = intent)
        }
    }
}

@Composable
fun DigitalBookshelfApp(launchIntent: Intent? = null) {
    val context = LocalContext.current
    val themeStore = remember { ThemePreferencesStore(context.applicationContext) }
    val appTheme by themeStore.appThemeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
    val appFontStyle by themeStore.appFontStyleFlow.collectAsStateWithLifecycle(initialValue = AppFontStyle.DEFAULT)
    val fontScale by themeStore.fontScaleFlow.collectAsStateWithLifecycle(initialValue = 1.0f)

    var showStartupSplash by remember { mutableStateOf(true) }
    var mountLibrary by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Draw Frame 1 (StartupSplashScreen only) immediately on launch before heavy initialization.
        withFrameNanos { }
        configureAppCheck(context.applicationContext, launchIntent)
        ReadingReminderScheduler.ensureNotificationChannel(context.applicationContext)
        mountLibrary = true
        delay(350L)
        showStartupSplash = false
    }

    DigitalBookshelfTheme(
        appThemeMode = appTheme,
        appFontStyle = appFontStyle,
        fontScale = fontScale,
        forceLightSystemBars = showStartupSplash
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (mountLibrary) {
                MainLibraryRoot(
                    currentUserId = BookshelfRepository.LOCAL_USER_ID,
                    themeStore = themeStore
                )
            }

            AnimatedVisibility(
                visible = showStartupSplash,
                enter = fadeIn(animationSpec = tween(60)),
                exit = fadeOut(animationSpec = tween(150))
            ) {
                StartupSplashScreen()
            }
        }
    }
}

@Composable
private fun StartupSplashScreen() {
    val logoBackdrop = Color(239, 237, 251)
    val logoNavy = Color(0xFF1A2B40)
    val logoNavyHighlight = Color(0xFF2E4766)
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(logoBackdrop)
            .padding(horizontal = 32.dp)
            .testTag("startup_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_open_splash_logo),
                contentDescription = "FavBooks Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .fillMaxWidth(0.68f)
                    .aspectRatio(674f / 544f)
            )

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Loading...",
                color = logoNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = CircleShape,
                color = logoBackdrop,
                border = BorderStroke(1.5.dp, logoNavy),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .width(176.dp)
                    .height(16.dp)
                    .testTag("startup_loading_indicator")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.5.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val fraction = progress.value.coerceIn(0.08f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(logoNavy, logoNavyHighlight)
                                )
                            )
                    )
                }
            }
        }
    }
}
