package com.droidbubble.app.droidbar

import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.droidbubble.app.R
import com.droidbubble.app.island.IslandStateManager
import com.droidbubble.app.island.M3CloverShape
import com.droidbubble.app.island.M3Cookie6Shape
import com.droidbubble.app.island.M3CookieShape
import com.droidbubble.app.island.M3FlowerShape
import com.droidbubble.app.island.M3SquircleShape
import com.droidbubble.app.model.IslandSettings
import com.droidbubble.app.service.IslandAccessibilityService
import com.droidbubble.app.tasks.TaskExecutor
import com.droidbubble.app.tasks.TaskIcons
import com.droidbubble.app.tasks.TaskShortcut
import com.droidbubble.app.tasks.TasksRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DROIDBAR_PROGRESSIVE_BLUR_AGSL = """
    uniform shader content;
    uniform float uTopEndY;
    uniform float uTopMaxRadius;
    uniform float uBottomStartY;
    uniform float uHeight;
    uniform float uBottomMaxRadius;

    half4 main(float2 coord) {
        float radius = 0.0;
        if (uTopMaxRadius > 0.5 && coord.y < uTopEndY) {
            float t = clamp((uTopEndY - coord.y) / max(1.0, uTopEndY), 0.0, 1.0);
            radius = t * t * uTopMaxRadius;
        } else if (uBottomMaxRadius > 0.5 && coord.y > uBottomStartY) {
            float t = clamp((coord.y - uBottomStartY) / max(1.0, uHeight - uBottomStartY), 0.0, 1.0);
            radius = t * t * uBottomMaxRadius;
        }
        if (radius < 0.5) {
            return content.eval(coord);
        }
        half4 sum = content.eval(coord) * 0.20;
        float r1 = radius * 0.45;
        float r2 = radius;
        sum += content.eval(coord + float2(r1, 0.0)) * 0.12;
        sum += content.eval(coord + float2(-r1, 0.0)) * 0.12;
        sum += content.eval(coord + float2(0.0, r1)) * 0.12;
        sum += content.eval(coord + float2(0.0, -r1)) * 0.12;
        sum += content.eval(coord + float2(r2 * 0.707, r2 * 0.707)) * 0.08;
        sum += content.eval(coord + float2(-r2 * 0.707, r2 * 0.707)) * 0.08;
        sum += content.eval(coord + float2(r2 * 0.707, -r2 * 0.707)) * 0.08;
        sum += content.eval(coord + float2(-r2 * 0.707, -r2 * 0.707)) * 0.08;
        return sum;
    }
"""

@Composable
fun DroidbarOverlay(
    context: Context,
    settings: IslandSettings,
    onExpandChanged: (Boolean) -> Unit
) {
    val view = LocalView.current
    fun performTapHaptic() {
        if (settings.droidbarHapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    val configuration = LocalConfiguration.current
    val coroutineScope = rememberCoroutineScope()
    val animProgress = remember { Animatable(0f) }
    var isExpanded by remember { mutableStateOf(false) }
    val externalCommand by DroidbarCommandBus.commands.collectAsState()
    LaunchedEffect(externalCommand?.id) {
        when (externalCommand?.action) {
            "toggle" -> isExpanded = !isExpanded
            "open" -> isExpanded = true
            "close" -> isExpanded = false
        }
    }
    var isWindowExpanded by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<BarAppInfo>>(emptyList()) }

    val tasksRepo = remember { TasksRepository.getInstance(context) }
    val allShortcuts by tasksRepo.shortcuts.collectAsState()
    val droidbarShortcuts = remember(allShortcuts, settings.droidbarShortcutIds) {
        allShortcuts.filter { it.showInDroidbar || settings.droidbarShortcutIds.contains(it.id) }
    }

    // Flashlight state from IslandStateManager
    val isFlashlightOn by IslandStateManager.isFlashlightOn.collectAsState()
    val activeMedia by IslandStateManager.activeMedia.collectAsState()
    val isMediaPlaying = activeMedia?.isPlaying == true

    // Auto-rotate, DND, Bluetooth states
    var isAutoRotateOn by remember {
        mutableStateOf(
            runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
            }.getOrDefault(false)
        )
    }
    var isDndOn by remember {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        mutableStateOf(
            nm != null && nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        )
    }
    var isBluetoothOn by remember {
        @Suppress("DEPRECATION")
        val bt = BluetoothAdapter.getDefaultAdapter()
        mutableStateOf(bt?.isEnabled == true)
    }

    // Ringer mode state
    var currentRingerMode by remember {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        mutableIntStateOf(am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL)
    }

    // Wi-Fi state
    var isWifiEnabled by remember {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        mutableStateOf(wm?.isWifiEnabled == true)
    }

    // Mobile data connectivity state
    var isMobileDataActive by remember {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        mutableStateOf(caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true)
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    AudioManager.RINGER_MODE_CHANGED_ACTION,
                    "android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION" -> {
                        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                        currentRingerMode = am?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
                    }
                    WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
                        isWifiEnabled = (state == WifiManager.WIFI_STATE_ENABLED)
                    }
                    ConnectivityManager.CONNECTIVITY_ACTION -> {
                        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
                        isMobileDataActive = (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true)
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION")
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            @Suppress("DEPRECATION")
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        context.registerReceiver(receiver, filter)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val loadApps: suspend () -> List<BarAppInfo> = {
        withContext(Dispatchers.IO) {
            if (settings.droidbarUseMostUsedApps) {
                MostUsedAppsHelper.getMostUsedApps(context, limit = 6)
            } else {
                val custom = MostUsedAppsHelper.getAppsByPackages(context, settings.droidbarCustomApps)
                if (custom.isNotEmpty()) custom else MostUsedAppsHelper.getMostUsedApps(context, limit = 6)
            }
        }
    }

    var recentApps by remember { mutableStateOf<List<BarAppInfo>>(emptyList()) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var folderAppsMap by remember { mutableStateOf<Map<String, List<BarAppInfo>>>(emptyMap()) }
    var headerClock by remember { mutableStateOf("") }
    var headerBatteryPct by remember { mutableIntStateOf(100) }

    LaunchedEffect(settings.droidbarUseMostUsedApps, settings.droidbarCustomApps) {
        apps = loadApps()
    }

    LaunchedEffect(settings.droidbarAppFolders) {
        if (settings.droidbarAppFolders.isEmpty()) {
            folderAppsMap = emptyMap()
        } else {
            folderAppsMap = withContext(Dispatchers.IO) {
                settings.droidbarAppFolders.associate { folder ->
                    folder.id to MostUsedAppsHelper.getAppsByPackages(context, folder.packages)
                }
            }
        }
    }

    // Animate expand and collapse smoothly with single Animatable
    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            isWindowExpanded = true
            onExpandChanged(true)
            if (settings.droidbarShowHeader) {
                headerClock = android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()).toString()
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? android.os.BatteryManager
                headerBatteryPct = bm?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
            }
            launch {
                val refreshed = loadApps()
                if (refreshed.isNotEmpty()) {
                    apps = refreshed
                }
                if (settings.droidbarShowRecentApps) {
                    val exclude = refreshed.map { it.packageName }.toSet()
                    recentApps = withContext(Dispatchers.IO) {
                        MostUsedAppsHelper.getRecentApps(context, limit = 4, excludePackages = exclude)
                    }
                } else {
                    recentApps = emptyList()
                }
            }
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 460f
                )
            )
        } else {
            openFolderId = null
            animProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 240,
                    easing = FastOutSlowInEasing
                )
            )
            isWindowExpanded = false
            onExpandChanged(false)
        }
    }

    val isLeftEdge = settings.droidbarEdgeSide == "LEFT"
    val resolvedLayoutMode = when {
        settings.droidbarLayoutMode == "GRID_3" && settings.droidbarThreeColumnGridEnabled -> "GRID_3"
        settings.droidbarLayoutMode == "GRID_2" -> "GRID_2"
        settings.droidbarLayoutMode == "HORIZONTAL" -> "HORIZONTAL"
        else -> "LIST"
    }

    val controlCount = (if (settings.droidbarShowFlashlight) 1 else 0) +
            (if (settings.droidbarShowRingMode) 1 else 0) +
            (if (settings.droidbarShowScreenshot) 1 else 0) +
            (if (settings.droidbarShowWifi) 1 else 0) +
            (if (settings.droidbarShowMobileData) 1 else 0) +
            (if (settings.droidbarShowAssistant) 1 else 0) +
            (if (settings.droidbarShowMediaControls) 2 else 0) +
            (if (settings.droidbarShowScreenLock) 1 else 0) +
            (if (settings.droidbarShowPowerMenu) 1 else 0) +
            (if (settings.droidbarShowAutoRotate) 1 else 0) +
            (if (settings.droidbarShowDnd) 1 else 0) +
            (if (settings.droidbarShowAirplaneMode) 1 else 0) +
            (if (settings.droidbarShowBluetooth) 1 else 0)

    val hasControls = controlCount > 0
    val shortcutCount = droidbarShortcuts.size
    val hasShortcuts = shortcutCount > 0
    val folderCount = settings.droidbarAppFolders.count { it.packages.isNotEmpty() }
    val appCount = apps.size + folderCount
    val recentCount = if (settings.droidbarShowRecentApps) recentApps.size else 0
    val hasApps = appCount > 0
    val hasRecent = recentCount > 0
    val dividerCount = (if (hasControls && (hasShortcuts || hasApps || hasRecent)) 1 else 0) +
            (if (hasShortcuts && (hasApps || hasRecent)) 1 else 0) +
            (if (hasApps && hasRecent) 1 else 0)

    val itemSpacing = if (settings.droidbarCustomSpacingEnabled) settings.droidbarItemSpacingDp.coerceIn(2, 16).dp else 6.dp
    val barPadding = if (settings.droidbarCustomSpacingEnabled) settings.droidbarPaddingDp.coerceIn(4, 20).dp else 10.dp
    val headerExtraHeight = if (settings.droidbarShowHeader && resolvedLayoutMode != "HORIZONTAL") 32.dp else 0.dp

    val handleW = if (settings.droidbarCustomHandleEnabled) settings.droidbarHandleThicknessDp.coerceIn(3, 12).dp else 5.dp
    val handleH = if (settings.droidbarCustomHandleEnabled) settings.droidbarHandleHeightDp.coerceIn(24, 96).dp else 44.dp
    val handleAlpha = if (settings.droidbarCustomHandleEnabled) settings.droidbarHandleOpacity.coerceIn(0.15f, 1.0f) else 0.70f

    val maxAvailableHeight = (configuration.screenHeightDp - 64).dp.coerceAtLeast(180.dp)
    val maxAvailableWidth = (configuration.screenWidthDp - 32).dp.coerceAtLeast(180.dp)
    val configuredMaxHeight = settings.droidbarMaxHeightDp.dp

    val cellStep = 44.dp + itemSpacing
    val targetExpandedWidth = when (resolvedLayoutMode) {
        "GRID_2" -> (barPadding * 2) + (44.dp * 2) + itemSpacing + 8.dp
        "GRID_3" -> (barPadding * 2) + (44.dp * 3) + (itemSpacing * 2) + 8.dp
        "HORIZONTAL" -> {
            val total = (controlCount + shortcutCount + appCount + recentCount).coerceAtLeast(1)
            ((barPadding * 2) + (cellStep * total) + (dividerCount * 10).dp + 4.dp).coerceIn(80.dp, maxAvailableWidth)
        }
        else -> (barPadding * 2) + 48.dp
    }

    val targetExpandedHeight = when (resolvedLayoutMode) {
        "GRID_2", "GRID_3" -> {
            val cols = if (resolvedLayoutMode == "GRID_3") 3 else 2
            val cRows = if (controlCount > 0) (controlCount + cols - 1) / cols else 0
            val sRows = if (shortcutCount > 0) (shortcutCount + cols - 1) / cols else 0
            val aRows = if (appCount > 0) (appCount + cols - 1) / cols else 0
            val rRows = if (recentCount > 0) (recentCount + cols - 1) / cols else 0
            val totalRows = (cRows + sRows + aRows + rRows).coerceAtLeast(1)
            ((barPadding * 2) + headerExtraHeight + (cellStep * totalRows) + (dividerCount * 14).dp + 4.dp).coerceAtLeast(80.dp)
        }
        "HORIZONTAL" -> (barPadding * 2) + 48.dp
        else -> {
            val total = controlCount + shortcutCount + appCount + recentCount
            ((barPadding * 2) + headerExtraHeight + (cellStep * total) + (dividerCount * 14).dp + 4.dp).coerceAtLeast(80.dp)
        }
    }
    val finalExpandedHeight = targetExpandedHeight.coerceAtMost(configuredMaxHeight).coerceAtMost(maxAvailableHeight)

    val progress = animProgress.value.coerceIn(0f, 1.25f)

    // When collapsed, remove the edge handle entirely; external shortcuts control the bar.
    val barWidth = if (progress <= 0.01f) 0.dp else (handleW + (targetExpandedWidth - handleW) * progress).coerceAtLeast(handleW)
    val barHeight = if (progress <= 0.01f) 0.dp else (handleH + (finalExpandedHeight - handleH) * progress).coerceAtLeast(handleH)
    val endMargin = (8.dp * progress).coerceAtLeast(0.dp)

    // Smooth corner radius interpolation to eliminate corners sharpening before collapse
    val targetCornerRadius = settings.droidbarCornerRadiusDp.coerceIn(0, 36).dp
    val startRadius = (3.dp + (targetCornerRadius - 3.dp) * progress).coerceAtLeast(0.dp)
    val endRadius = (targetCornerRadius * progress).coerceAtLeast(0.dp)

    // Quick content fade during collapse to avoid layout hitching
    val contentAlpha by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = if (isExpanded) tween(200, delayMillis = 60) else tween(90),
        label = "contentAlpha"
    )

    // Backdrop dim fade
    val backdropAlpha by animateFloatAsState(
        targetValue = if (isExpanded) 0.30f else 0f,
        animationSpec = tween(durationMillis = if (isExpanded) 220 else 180),
        label = "backdropAlpha"
    )

    // Bounce scales for controls
    val (flashlightBounceScale, triggerFlashlightBounce) = rememberBounceScale()
    val (ringerBounceScale, triggerRingerBounce) = rememberBounceScale()
    val (screenshotBounceScale, triggerScreenshotBounce) = rememberBounceScale()
    val (wifiBounceScale, triggerWifiBounce) = rememberBounceScale()
    val (mobileDataBounceScale, triggerMobileDataBounce) = rememberBounceScale()
    val (assistantBounceScale, triggerAssistantBounce) = rememberBounceScale()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isWindowExpanded && backdropAlpha > 0.01f) {
                    Modifier
                        .background(Color.Black.copy(alpha = backdropAlpha))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            performTapHaptic()
                            isExpanded = false
                        }
                } else Modifier
            ),
        contentAlignment = if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        val currentShape = RoundedCornerShape(
            topStart = if (isLeftEdge) endRadius else startRadius,
            bottomStart = if (isLeftEdge) endRadius else startRadius,
            topEnd = if (isLeftEdge) startRadius else endRadius,
            bottomEnd = if (isLeftEdge) startRadius else endRadius
        )

        val yOffsetDp = if (isWindowExpanded) settings.droidbarYOffsetDp.dp else 0.dp
        val customAccentColor = if (settings.droidbarCustomAccentEnabled) {
            Color(settings.droidbarAccentColorArgb.toInt())
        } else null

        // The Droidbar surface: customizable opacity, optional outline, smooth collapse and bounce expand
        Box(
            modifier = Modifier
                .offset(y = yOffsetDp)
                .padding(
                    start = if (isLeftEdge) endMargin else 0.dp,
                    end = if (isLeftEdge) 0.dp else endMargin
                )
                .width(barWidth)
                .height(barHeight)
                .graphicsLayer {
                    shape = currentShape
                    clip = true
                    shadowElevation = (if (isExpanded) 12.dp else 4.dp).toPx()
                }
                .background(Color.Black.copy(alpha = settings.droidbarBackgroundOpacity.coerceIn(0f, 1f)))
                .then(
                    if (settings.droidbarOutlineEnabled && isExpanded) {
                        Modifier.border(
                            width = settings.droidbarOutlineThicknessDp.coerceIn(0.5f, 3.5f).dp,
                            color = (customAccentColor ?: Color.White).copy(alpha = 0.45f),
                            shape = currentShape
                        )
                    } else Modifier
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {
                    if (!isExpanded) {
                        performTapHaptic()
                        isExpanded = true
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (isExpanded || contentAlpha > 0.02f) {
                val scrollState = rememberScrollState()
                val canScrollUp by remember {
                    derivedStateOf { scrollState.maxValue > 0 && scrollState.value > 2 }
                }
                val canScrollDown by remember {
                    derivedStateOf { scrollState.maxValue > 0 && scrollState.value < scrollState.maxValue - 2 }
                }
                val topBlurAlpha by animateFloatAsState(
                    targetValue = if (canScrollUp) 1f else 0f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "droidbarTopBlurAlpha"
                )
                val bottomBlurAlpha by animateFloatAsState(
                    targetValue = if (canScrollDown) 1f else 0f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "droidbarBottomBlurAlpha"
                )
                val density = LocalDensity.current
                var contentHeightPx by remember { mutableFloatStateOf(0f) }
                val blurRegionPx = with(density) { 32.dp.toPx() }
                val maxSigmaPx = with(density) { 10.dp.toPx() }
                val barBgAlpha = settings.droidbarBackgroundOpacity.coerceIn(0f, 1f)

                val edgeBlurModifier = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    contentHeightPx > 0f &&
                    (topBlurAlpha > 0.02f || bottomBlurAlpha > 0.02f)
                ) {
                    val topSigma = maxSigmaPx * topBlurAlpha
                    val bottomSigma = maxSigmaPx * bottomBlurAlpha
                    val topEndY = blurRegionPx.coerceAtMost(contentHeightPx * 0.45f)
                    val bottomStartY = (contentHeightPx - blurRegionPx).coerceAtLeast(contentHeightPx * 0.55f)
                    Modifier.graphicsLayer {
                        clip = true
                        val shader = android.graphics.RuntimeShader(DROIDBAR_PROGRESSIVE_BLUR_AGSL).apply {
                            setFloatUniform("uTopEndY", topEndY)
                            setFloatUniform("uTopMaxRadius", topSigma)
                            setFloatUniform("uBottomStartY", bottomStartY)
                            setFloatUniform("uHeight", contentHeightPx)
                            setFloatUniform("uBottomMaxRadius", bottomSigma)
                        }
                        renderEffect = android.graphics.RenderEffect
                            .createRuntimeShaderEffect(shader, "content")
                            .asComposeRenderEffect()
                    }
                } else {
                    Modifier
                }

                // Fixed container width avoids child reflow and constraint hitching during size animation
                Box(
                    modifier = Modifier
                        .width(targetExpandedWidth)
                        .height(barHeight)
                        .graphicsLayer {
                            alpha = contentAlpha
                            scaleX = 0.88f + (0.12f * contentAlpha)
                            scaleY = 0.88f + (0.12f * contentAlpha)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val elementShape: Shape = when (settings.droidbarElementShape) {
                        "CIRCLE" -> CircleShape
                        "SQUIRCLE" -> M3SquircleShape
                        "CLOVER" -> M3CloverShape
                        "COOKIE6" -> M3Cookie6Shape
                        "FLOWER" -> M3FlowerShape
                        else -> M3CookieShape
                    }

                    val controlTiles = mutableListOf<@Composable () -> Unit>()
                    val orderedControlKeys = (settings.droidbarControlOrder + com.droidbubble.app.model.DEFAULT_DROIDBAR_CONTROL_ORDER).distinct()
                    for (controlKey in orderedControlKeys) {
                        when (controlKey) {
                            "FLASHLIGHT" -> if (settings.droidbarShowFlashlight) {
                                controlTiles.add {
                                    DroidbarControlTile(
                                        icon = if (isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                        contentDescription = "Flashlight",
                                        isActive = isFlashlightOn,
                                        shape = elementShape,
                                        bounceScale = flashlightBounceScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerFlashlightBounce()
                                            performTapHaptic()
                                            toggleFlashlight(context)
                                        }
                                    )
                                }
                            }
                            "RING_MODE" -> if (settings.droidbarShowRingMode) {
                                val isVibrate = currentRingerMode == AudioManager.RINGER_MODE_VIBRATE
                                controlTiles.add {
                                    DroidbarControlTile(
                                        icon = if (isVibrate) Icons.Default.Vibration else Icons.Default.NotificationsActive,
                                        contentDescription = if (isVibrate) "Vibrate" else "Ring",
                                        isActive = isVibrate,
                                        shape = elementShape,
                                        bounceScale = ringerBounceScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerRingerBounce()
                                            performTapHaptic()
                                            toggleRingVibrateMode(context) { newMode -> currentRingerMode = newMode }
                                        }
                                    )
                                }
                            }
                            "SCREENSHOT" -> if (settings.droidbarShowScreenshot) {
                                controlTiles.add {
                                    DroidbarControlTile(
                                        icon = Icons.Default.Screenshot,
                                        contentDescription = "Screenshot",
                                        isActive = false,
                                        shape = elementShape,
                                        bounceScale = screenshotBounceScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerScreenshotBounce()
                                            performTapHaptic()
                                            isExpanded = false
                                            coroutineScope.launch {
                                                delay(180L)
                                                IslandAccessibilityService.instance?.performGlobalAction(
                                                    AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            "WIFI" -> if (settings.droidbarShowWifi) {
                                controlTiles.add {
                                    DroidbarControlTile(
                                        icon = Icons.Default.Wifi,
                                        contentDescription = "Wi-Fi",
                                        isActive = isWifiEnabled,
                                        shape = elementShape,
                                        bounceScale = wifiBounceScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerWifiBounce()
                                            performTapHaptic()
                                            isExpanded = false
                                            toggleOrOpenWifi(context)
                                        }
                                    )
                                }
                            }
                            "MOBILE_DATA" -> if (settings.droidbarShowMobileData) {
                                controlTiles.add {
                                    DroidbarControlTile(
                                        icon = Icons.Default.SignalCellularAlt,
                                        contentDescription = "Mobile Data",
                                        isActive = isMobileDataActive,
                                        shape = elementShape,
                                        bounceScale = mobileDataBounceScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerMobileDataBounce()
                                            performTapHaptic()
                                            isExpanded = false
                                            openMobileDataPanel(context)
                                        }
                                    )
                                }
                            }
                            "ASSISTANT" -> if (settings.droidbarShowAssistant) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    Surface(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .graphicsLayer {
                                                scaleX = bScale
                                                scaleY = bScale
                                            },
                                        shape = elementShape,
                                        color = Color(0xFF262628),
                                        contentColor = Color.White,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            isExpanded = false
                                            launchDefaultAssistant(context)
                                        }
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_assistant_mic),
                                                contentDescription = "Assistant",
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            "MEDIA" -> if (settings.droidbarShowMediaControls) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = if (isMediaPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        isActive = isMediaPlaying,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            if (IslandStateManager.onPlayPause != null) {
                                                IslandStateManager.onPlayPause?.invoke()
                                            } else {
                                                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                                am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
                                                am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
                                            }
                                        }
                                    )
                                }
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.SkipNext,
                                        contentDescription = "Next Track",
                                        isActive = false,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            if (IslandStateManager.onSkipNext != null) {
                                                IslandStateManager.onSkipNext?.invoke()
                                            } else {
                                                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                                am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_NEXT))
                                                am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_NEXT))
                                            }
                                        }
                                    )
                                }
                            }
                            "SCREEN_LOCK" -> if (settings.droidbarShowScreenLock) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.Lock,
                                        contentDescription = "Lock Screen",
                                        isActive = false,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            isExpanded = false
                                            coroutineScope.launch {
                                                delay(140L)
                                                IslandAccessibilityService.instance?.performGlobalAction(
                                                    AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            "POWER_MENU" -> if (settings.droidbarShowPowerMenu) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.PowerSettingsNew,
                                        contentDescription = "Power Menu",
                                        isActive = false,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            isExpanded = false
                                            coroutineScope.launch {
                                                delay(140L)
                                                IslandAccessibilityService.instance?.performGlobalAction(
                                                    AccessibilityService.GLOBAL_ACTION_POWER_DIALOG
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            "AUTO_ROTATE" -> if (settings.droidbarShowAutoRotate) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.ScreenRotation,
                                        contentDescription = "Auto-Rotate",
                                        isActive = isAutoRotateOn,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            if (Settings.System.canWrite(context)) {
                                                val next = !isAutoRotateOn
                                                runCatching {
                                                    Settings.System.putInt(
                                                        context.contentResolver,
                                                        Settings.System.ACCELEROMETER_ROTATION,
                                                        if (next) 1 else 0
                                                    )
                                                    isAutoRotateOn = next
                                                }
                                            } else {
                                                isExpanded = false
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                            data = Uri.parse("package:${context.packageName}")
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            "DND" -> if (settings.droidbarShowDnd) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.DoNotDisturbOn,
                                        contentDescription = "Do Not Disturb",
                                        isActive = isDndOn,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                                            if (nm != null && nm.isNotificationPolicyAccessGranted) {
                                                val next = !isDndOn
                                                runCatching {
                                                    nm.setInterruptionFilter(
                                                        if (next) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                                                        else NotificationManager.INTERRUPTION_FILTER_ALL
                                                    )
                                                    isDndOn = next
                                                }
                                            } else {
                                                isExpanded = false
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            "AIRPLANE_MODE" -> if (settings.droidbarShowAirplaneMode) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.AirplanemodeActive,
                                        contentDescription = "Aeroplane Mode",
                                        isActive = false,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            isExpanded = false
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                            "BLUETOOTH" -> if (settings.droidbarShowBluetooth) {
                                controlTiles.add {
                                    val (bScale, triggerB) = rememberBounceScale()
                                    DroidbarControlTile(
                                        icon = Icons.Default.Bluetooth,
                                        contentDescription = "Bluetooth",
                                        isActive = isBluetoothOn,
                                        shape = elementShape,
                                        bounceScale = bScale,
                                        customAccentColor = customAccentColor,
                                        onClick = {
                                            triggerB()
                                            performTapHaptic()
                                            @Suppress("DEPRECATION")
                                            val bt = BluetoothAdapter.getDefaultAdapter()
                                            val toggled = runCatching {
                                                if (bt != null) {
                                                    val next = !bt.isEnabled
                                                    @Suppress("DEPRECATION")
                                                    val ok = if (next) bt.enable() else bt.disable()
                                                    if (ok) isBluetoothOn = next
                                                    ok
                                                } else false
                                            }.getOrDefault(false)
                                            if (!toggled) {
                                                isExpanded = false
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val shortcutTiles: List<@Composable () -> Unit> = droidbarShortcuts.map { shortcut ->
                        {
                            DroidbarShortcutItem(
                                shortcut = shortcut,
                                shape = elementShape,
                                hapticsEnabled = settings.droidbarHapticsEnabled,
                                onTap = {
                                    isExpanded = false
                                    runCatching { TaskExecutor.execute(context, shortcut) }
                                }
                            )
                        }
                    }

                    val folderTiles: List<@Composable () -> Unit> = settings.droidbarAppFolders
                        .filter { it.packages.isNotEmpty() }
                        .map { folder ->
                            {
                                val fApps = folderAppsMap[folder.id] ?: emptyList()
                                DroidbarFolderTile(
                                    folderName = folder.name,
                                    folderApps = fApps,
                                    shape = elementShape,
                                    hapticsEnabled = settings.droidbarHapticsEnabled,
                                    onTap = { openFolderId = folder.id }
                                )
                            }
                        }

                    val pinnedAppTiles: List<@Composable () -> Unit> = apps.map { app ->
                        {
                            DroidbarAppItem(
                                app = app,
                                shape = elementShape,
                                hapticsEnabled = settings.droidbarHapticsEnabled,
                                onTap = {
                                    val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    if (launchIntent != null) {
                                        runCatching { context.startActivity(launchIntent) }
                                    }
                                    isExpanded = false
                                }
                            )
                        }
                    }

                    val appTiles: List<@Composable () -> Unit> = folderTiles + pinnedAppTiles

                    val recentAppTiles: List<@Composable () -> Unit> = if (settings.droidbarShowRecentApps) {
                        recentApps.map { app ->
                            {
                                DroidbarAppItem(
                                    app = app,
                                    shape = elementShape,
                                    hapticsEnabled = settings.droidbarHapticsEnabled,
                                    onTap = {
                                        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        if (launchIntent != null) {
                                            runCatching { context.startActivity(launchIntent) }
                                        }
                                        isExpanded = false
                                    }
                                )
                            }
                        }
                    } else emptyList()

                    val activeFolder = openFolderId?.let { fid ->
                        settings.droidbarAppFolders.firstOrNull { it.id == fid }
                    }

                    if (activeFolder != null) {
                        val fApps = folderAppsMap[activeFolder.id] ?: emptyList()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(barPadding),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = elementShape,
                                color = Color(0xFF262628),
                                contentColor = Color.White,
                                onClick = {
                                    performTapHaptic()
                                    openFolderId = null
                                }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            fApps.forEach { app ->
                                DroidbarAppItem(
                                    app = app,
                                    shape = elementShape,
                                    hapticsEnabled = settings.droidbarHapticsEnabled,
                                    onTap = {
                                        val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        if (launchIntent != null) {
                                            runCatching { context.startActivity(launchIntent) }
                                        }
                                        isExpanded = false
                                    }
                                )
                            }
                        }
                    } else if (resolvedLayoutMode == "HORIZONTAL") {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = barPadding, vertical = barPadding),
                            horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            controlTiles.forEach { it() }
                            if (controlTiles.isNotEmpty() && (shortcutTiles.isNotEmpty() || appTiles.isNotEmpty() || recentAppTiles.isNotEmpty())) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(Color(0xFF38383A))
                                )
                            }
                            shortcutTiles.forEach { it() }
                            if (shortcutTiles.isNotEmpty() && (appTiles.isNotEmpty() || recentAppTiles.isNotEmpty())) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(Color(0xFF38383A))
                                )
                            }
                            appTiles.forEach { it() }
                            if (appTiles.isNotEmpty() && recentAppTiles.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(32.dp)
                                        .background(Color(0xFF38383A))
                                )
                            }
                            recentAppTiles.forEach { it() }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { coords ->
                                    contentHeightPx = coords.size.height.toFloat()
                                }
                                .then(edgeBlurModifier)
                        ) {
                            val cols = when (resolvedLayoutMode) {
                                "GRID_3" -> 3
                                "GRID_2" -> 2
                                else -> 1
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(vertical = barPadding, horizontal = barPadding),
                                verticalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (settings.droidbarShowHeader) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = headerClock.ifBlank { "12:00" },
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${headerBatteryPct}%",
                                            color = customAccentColor ?: Color(0xFF30D158),
                                            fontSize = 10.sp,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (cols == 1) {
                                    controlTiles.forEach { it() }
                                } else {
                                    controlTiles.chunked(cols).forEach { rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowItems.forEach { it() }
                                        }
                                    }
                                }
                                if (controlTiles.isNotEmpty() && (shortcutTiles.isNotEmpty() || appTiles.isNotEmpty() || recentAppTiles.isNotEmpty())) {
                                    Box(
                                        modifier = Modifier
                                            .width(if (cols > 1) 64.dp else 32.dp)
                                            .height(1.dp)
                                            .background(Color(0xFF38383A))
                                    )
                                }
                                if (cols == 1) {
                                    shortcutTiles.forEach { it() }
                                } else {
                                    shortcutTiles.chunked(cols).forEach { rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowItems.forEach { it() }
                                        }
                                    }
                                }
                                if (shortcutTiles.isNotEmpty() && (appTiles.isNotEmpty() || recentAppTiles.isNotEmpty())) {
                                    Box(
                                        modifier = Modifier
                                            .width(if (cols > 1) 64.dp else 32.dp)
                                            .height(1.dp)
                                            .background(Color(0xFF38383A))
                                    )
                                }
                                if (cols == 1) {
                                    appTiles.forEach { it() }
                                } else {
                                    appTiles.chunked(cols).forEach { rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowItems.forEach { it() }
                                        }
                                    }
                                }
                                if (appTiles.isNotEmpty() && recentAppTiles.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .width(if (cols > 1) 64.dp else 32.dp)
                                            .height(1.dp)
                                            .background(Color(0xFF38383A))
                                    )
                                }
                                if (cols == 1) {
                                    recentAppTiles.forEach { it() }
                                } else {
                                    recentAppTiles.chunked(cols).forEach { rowItems ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            rowItems.forEach { it() }
                                        }
                                    }
                                }
                            }
                        }
                        if (topBlurAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Black.copy(alpha = 0.78f * barBgAlpha * topBlurAlpha),
                                                Color.Black.copy(alpha = 0.32f * barBgAlpha * topBlurAlpha),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        if (bottomBlurAlpha > 0.01f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.32f * barBgAlpha * bottomBlurAlpha),
                                                Color.Black.copy(alpha = 0.78f * barBgAlpha * bottomBlurAlpha)
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DroidbarControlTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isActive: Boolean,
    shape: Shape,
    bounceScale: Float,
    customAccentColor: Color? = null,
    onClick: () -> Unit
) {
    val activeBg = customAccentColor?.copy(alpha = 0.24f) ?: MaterialTheme.colorScheme.primaryContainer
    val activeFg = customAccentColor ?: MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
            },
        shape = shape,
        color = if (isActive) activeBg else Color(0xFF262628),
        contentColor = if (isActive) activeFg else Color.White,
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DroidbarFolderTile(
    folderName: String,
    folderApps: List<BarAppInfo>,
    shape: Shape,
    hapticsEnabled: Boolean,
    onTap: () -> Unit
) {
    val view = LocalView.current
    val (bounceScale, triggerBounce) = rememberBounceScale()
    Surface(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
            },
        shape = shape,
        color = Color(0xFF262628),
        onClick = {
            triggerBounce()
            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onTap()
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(7.dp),
            contentAlignment = Alignment.Center
        ) {
            val preview = folderApps.take(4)
            if (preview.isEmpty()) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = folderName,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    preview.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            row.forEach { app ->
                                if (app.iconBitmap != null) {
                                    Image(
                                        bitmap = app.iconBitmap.asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DroidbarShortcutItem(
    shortcut: TaskShortcut,
    shape: Shape,
    hapticsEnabled: Boolean,
    onTap: () -> Unit
) {
    val (bounceScale, triggerBounce) = rememberBounceScale()
    val view = LocalView.current

    Surface(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
            },
        shape = shape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
        onClick = {
            triggerBounce()
            if (hapticsEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            onTap()
        }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = TaskIcons.getIcon(shortcut.iconName),
                contentDescription = shortcut.name,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DroidbarAppItem(
    app: BarAppInfo,
    shape: Shape,
    hapticsEnabled: Boolean,
    onTap: () -> Unit
) {
    val (bounceScale, triggerBounce) = rememberBounceScale()
    val view = LocalView.current

    Surface(
        modifier = Modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
            },
        shape = shape,
        color = Color(0xFF262628),
        contentColor = Color.White,
        onClick = {
            triggerBounce()
            if (hapticsEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            onTap()
        }
    ) {
        val iconImage = remember(app.iconBitmap) { app.iconBitmap?.asImageBitmap() }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (iconImage != null) {
                Image(
                    bitmap = iconImage,
                    contentDescription = app.label,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = app.label,
                    modifier = Modifier.size(24.dp),
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun rememberBounceScale(): Pair<Float, () -> Unit> {
    val scale = remember { Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()
    val trigger: () -> Unit = {
        coroutineScope.launch {
            scale.animateTo(0.85f, tween(70))
            scale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 500f))
        }
    }
    return Pair(scale.value, trigger)
}

private fun toggleFlashlight(context: Context) {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
    try {
        val id = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        val currentOn = IslandStateManager.isFlashlightOn.value
        cm.setTorchMode(id, !currentOn)
    } catch (_: Exception) {}
}

/**
 * Toggles ONLY between Normal (Ring) and Vibrate modes. Never enters Silent mode.
 */
private fun toggleRingVibrateMode(context: Context, onModeChanged: (Int) -> Unit) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val current = am.ringerMode
    val next = if (current == AudioManager.RINGER_MODE_VIBRATE) {
        AudioManager.RINGER_MODE_NORMAL
    } else {
        AudioManager.RINGER_MODE_VIBRATE
    }
    runCatching {
        am.ringerMode = next
    }
    onModeChanged(am.ringerMode)
}

/**
 * Toggles or opens Wi-Fi settings/panel.
 */
private fun toggleOrOpenWifi(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val panelIntent = Intent(Settings.Panel.ACTION_WIFI).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(panelIntent)
            return
        }
    }
    runCatching {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wm != null) {
            @Suppress("DEPRECATION")
            wm.isWifiEnabled = !wm.isWifiEnabled
        }
    }.onFailure {
        runCatching {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}

/**
 * Opens Mobile data / Internet settings panel.
 */
private fun openMobileDataPanel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(panelIntent)
            return
        }
    }
    runCatching {
        val intent = Intent(Settings.ACTION_DATA_ROAMING_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val intent = Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}

/**
 * Launches the phone's default digital assistant.
 */
private fun launchDefaultAssistant(context: Context) {
    val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(assistIntent)
    }.onFailure {
        runCatching {
            val voiceIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(voiceIntent)
        }
    }
}
