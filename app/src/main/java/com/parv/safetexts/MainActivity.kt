// programmed by parv
package com.parv.safetexts

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.app.role.RoleManager
import android.app.AppOpsManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.parv.safetexts.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Initialize ScamAnalyzer & run TFLite active classifier startup self-test immediately
        ScamAnalyzer.getInstance(applicationContext)
        
        val sharedPref = getSharedPreferences("safetexts_prefs", MODE_PRIVATE)
        val hasAccepted = sharedPref.getBoolean("has_accepted_tc", false)

        setContent {
            EdgeGuardAITheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = if (hasAccepted) "home" else "welcome") {
                    composable("welcome") { WelcomeScreen(navController, sharedPref) }
                    composable("home") { HomeScreen(navController) }
                    composable("permissions") { PermissionsScreen(navController) }
                    composable("terms") { TermsScreen(navController) }
                    composable("privacy") { PrivacyScreen(navController) }
                }
            }
        }
    }
}

data class ProtectionStep(
    val id: String,
    val title: String,
    val explanation: String,
    val actionLabel: String,
    val isGranted: Boolean,
    val isOptional: Boolean = false,
    val isSkipped: Boolean = false,
    val onGrant: () -> Unit,
    val onSkip: (() -> Unit)? = null
)

data class ProtectionFeature(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val steps: List<ProtectionStep>,
    val isRecommended: Boolean = false
) {
    val completedCount: Int get() = steps.count { it.isGranted || (it.isOptional && it.isSkipped) }
    val isFullyEnabled: Boolean get() = steps.all { it.isGranted || (it.isOptional && it.isSkipped) }
}

@SuppressLint("BatteryLife")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsScreen(navController: NavController) {
    val context = LocalContext.current
    val sharedPref = remember { context.getSharedPreferences("safetexts_prefs", Context.MODE_PRIVATE) }

    var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var isNotificationListenerEnabled by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var isContactsPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isContactsSkipped by remember { mutableStateOf(sharedPref.getBoolean("contacts_skipped", false)) }
    var isOverlayPermissionGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    var isBatteryOptimized by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(context.packageName)) }
    var isPhoneStatePermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isUsageStatsEnabled by remember { mutableStateOf(hasUsageStatsPermission(context)) }
    var isDefaultBrowser by remember { mutableStateOf(SafeBrowserLauncher.isDefaultBrowser(context)) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    var selectedFeatureId by remember { mutableStateOf<String?>(null) }

    val defaultBrowserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultBrowser = SafeBrowserLauncher.isDefaultBrowser(context)
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isContactsPermissionGranted = isGranted
        if (isGranted) {
            isContactsSkipped = false
            sharedPref.edit { putBoolean("contacts_skipped", false) }
        }
    }

    val phoneStatePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        isPhoneStatePermissionGranted = isGranted
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                isNotificationListenerEnabled = isNotificationListenerEnabled(context)
                isContactsPermissionGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.READ_CONTACTS
                ) == PackageManager.PERMISSION_GRANTED
                isPhoneStatePermissionGranted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.READ_PHONE_STATE
                ) == PackageManager.PERMISSION_GRANTED
                isOverlayPermissionGranted = Settings.canDrawOverlays(context)
                isBatteryOptimized = pm.isIgnoringBatteryOptimizations(context.packageName)
                isUsageStatsEnabled = hasUsageStatsPermission(context)
                isDefaultBrowser = SafeBrowserLauncher.isDefaultBrowser(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (showAccessibilityDisclosure) {
        AccessibilityProminentDisclosureDialog(
            onDismissRequest = {
                sharedPref.edit { putBoolean("accessibility_consent_granted", false) }
                showAccessibilityDisclosure = false
            },
            onConfirm = {
                sharedPref.edit { putBoolean("accessibility_consent_granted", true) }
                showAccessibilityDisclosure = false
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )
    }

    val oemAutostartIntent: Intent? = remember {
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val candidates: List<Intent> = when {
            manufacturer.contains("xiaomi") || manufacturer.contains("redmi") || manufacturer.contains("poco") -> listOf(
                Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
                Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HideAppsContainerManagementActivity"))
            )
            manufacturer.contains("oppo") || manufacturer.contains("realme") || manufacturer.contains("oneplus") -> listOf(
                Intent().setComponent(ComponentName("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity")),
                Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.FakeActivity")),
                Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"))
            )
            manufacturer.contains("vivo") -> listOf(
                Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
                Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"))
            )
            manufacturer.contains("huawei") || manufacturer.contains("honor") -> listOf(
                Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
                Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"))
            )
            else -> emptyList()
        }
        candidates.firstOrNull { intent ->
            try { context.packageManager.resolveActivity(intent, 0) != null } catch (_: Exception) { false }
        }
    }

    val openAccessibilityFlow = {
        if (!isAccessibilityEnabled) {
            showAccessibilityDisclosure = true
        } else {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    val openOverlaySettings = {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
        context.startActivity(intent)
    }

    val openNotificationSettings = {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    val openContactsRequest = {
        if (!isContactsPermissionGranted) {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        } else {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            })
        }
    }

    val openPhoneStateRequest = {
        if (!isPhoneStatePermissionGranted) {
            phoneStatePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        } else {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            })
        }
    }

    val notificationStep = ProtectionStep(
        id = "notification_access",
        title = "Read Message Notifications",
        explanation = "Scans incoming SMS, WhatsApp, and Telegram notifications 100% offline. Nothing leaves your phone.",
        actionLabel = "Enable Notification Access",
        isGranted = isNotificationListenerEnabled,
        onGrant = openNotificationSettings
    )

    val accessibilityStep = ProtectionStep(
        id = "accessibility",
        title = "On-Screen Scam & Behavior Reader",
        explanation = "Reads scam messages inside open chats, blocks malicious APK installs, and detects social-ad scam funnels offline.",
        actionLabel = "Enable Accessibility Service",
        isGranted = isAccessibilityEnabled,
        onGrant = openAccessibilityFlow
    )

    val overlayStep = ProtectionStep(
        id = "overlay",
        title = "Show Floating Scam Alerts",
        explanation = "Displays instant warning cards over chats, calls, installers, or web pages before you tap.",
        actionLabel = "Allow Display Over Apps",
        isGranted = isOverlayPermissionGranted,
        onGrant = openOverlaySettings
    )

    val contactsStep = ProtectionStep(
        id = "contacts",
        title = "Skip Saved Friends & Family",
        explanation = "Checks locally if a sender is in your phonebook so EdgeGuard focuses only on unknown numbers.",
        actionLabel = "Allow Contacts",
        isGranted = isContactsPermissionGranted,
        isOptional = true,
        isSkipped = isContactsSkipped,
        onGrant = openContactsRequest,
        onSkip = {
            isContactsSkipped = true
            sharedPref.edit { putBoolean("contacts_skipped", true) }
        }
    )

    val callAndBehaviorSteps = buildList {
        add(
            ProtectionStep(
                id = "phone_state",
                title = "Detect Active Unknown Calls",
                explanation = "Checks call state when an OTP arrives to stop OTP-theft scams. Never records calls or audio.",
                actionLabel = "Allow Phone State",
                isGranted = isPhoneStatePermissionGranted,
                onGrant = openPhoneStateRequest
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(
                ProtectionStep(
                    id = "usage_access",
                    title = "Banking App Digital Arrest Guard",
                    explanation = "Detects if a banking or UPI app opens during a long unknown video call so EdgeGuard can warn you.",
                    actionLabel = "Allow Usage Access",
                    isGranted = isUsageStatsEnabled,
                    onGrant = {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                )
            )
        }
        add(accessibilityStep.copy(explanation = "Blocks fake APK installers and ad-to-WhatsApp/Telegram investment funnels."))
        add(overlayStep)
    }

    val backgroundSteps = buildList {
        add(
            ProtectionStep(
                id = "battery",
                title = "Battery Optimization Exemption",
                explanation = "Prevents Android from pausing background scam monitoring when your screen is off.",
                actionLabel = "Allow Unrestricted Battery",
                isGranted = isBatteryOptimized,
                onGrant = {
                    val intent = if (!isBatteryOptimized) {
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = "package:${context.packageName}".toUri()
                        }
                    } else {
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    }
                    context.startActivity(intent)
                }
            )
        )
        if (oemAutostartIntent != null) {
            add(
                ProtectionStep(
                    id = "autostart",
                    title = "OEM Autostart Permission",
                    explanation = "Lets EdgeGuard restart automatically after reboot on Xiaomi, Oppo, Vivo, or OnePlus devices.",
                    actionLabel = "Open Autostart Settings",
                    isGranted = false,
                    isOptional = true,
                    onGrant = {
                        try {
                            context.startActivity(oemAutostartIntent)
                        } catch (_: Exception) {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = "package:${context.packageName}".toUri()
                                }
                            )
                        }
                    }
                )
            )
        }
    }

    val features = listOf(
        ProtectionFeature(
            id = "messages",
            title = "Scam Message Protection",
            subtitle = "Scans SMS, WhatsApp & Telegram notifications and open chats offline for scams and phishing links.",
            icon = Icons.Default.NotificationsActive,
            steps = listOf(notificationStep, accessibilityStep, overlayStep, contactsStep),
            isRecommended = true
        ),
        ProtectionFeature(
            id = "calls",
            title = "Call, Digital Arrest & APK Shield",
            subtitle = "Stops OTP theft on calls, Digital Arrest video calls, social ad funnels, and malicious APK installs.",
            icon = Icons.Default.Phone,
            steps = callAndBehaviorSteps
        ),
        ProtectionFeature(
            id = "web",
            title = "Web & Link Shield",
            subtitle = "Scans tapped links before Chrome opens AND inspects live browser pages for fake portals or payment pages.",
            icon = Icons.Default.Public,
            steps = listOf(
                ProtectionStep(
                    id = "default_browser",
                    title = "Set Default Link Shield",
                    explanation = "Checks tapped links locally for phishing and unknown checkout pages, then opens safe sites in your browser.",
                    actionLabel = "Set Link Shield",
                    isGranted = isDefaultBrowser,
                    onGrant = {
                        val activity = context as? Activity
                        if (activity != null) {
                            SafeBrowserLauncher.requestDefaultBrowser(activity, defaultBrowserLauncher)
                        }
                    }
                ),
                accessibilityStep.copy(explanation = "Also inspects pages inside Chrome, Samsung Internet, Firefox, and Brave as you browse.")
            )
        ),
        ProtectionFeature(
            id = "background",
            title = "Background Reliability",
            subtitle = "Optional settings so battery savers don't interrupt 24/7 protection.",
            icon = Icons.Default.BatteryChargingFull,
            steps = backgroundSteps
        )
    )

    val activeFeature = features.firstOrNull { it.id == selectedFeatureId }
    if (activeFeature != null) {
        FeatureSetupBottomSheet(
            feature = activeFeature,
            onDismiss = { selectedFeatureId = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Protection & Settings") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "Tap any feature below to turn it on. EdgeGuard guides you step by step and processes 100% of data offline on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }

            features.forEach { feature ->
                ProtectionFeatureCard(
                    feature = feature,
                    onClick = { selectedFeatureId = feature.id }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            var trustedList by remember { mutableStateOf(ContactUtils.getTrustedDisplayList(context)) }

            Text(
                "Trusted Senders",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                trustedList = ContactUtils.getTrustedDisplayList(context)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Trusted Senders (${trustedList.size})")
                        }
                        if (trustedList.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    ContactUtils.clearTrustedSenders(context)
                                    trustedList = emptyList()
                                }
                            ) {
                                Text("Clear All", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Text(
                        "Messages from these contacts/numbers will never be scanned for scams:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (trustedList.isEmpty()) {
                        Text(
                            "No trusted senders yet. Tap 'Trust This Sender' on any scam alert to whitelist a number.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            trustedList.forEach { senderItem ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 2.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            senderItem,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                ContactUtils.removeTrustedSender(context, senderItem)
                                                trustedList = ContactUtils.getTrustedDisplayList(context)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Remove",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Developed by Parv Khandelwal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    "In collaboration with Indore cyber cell. AI model is trained over the scam patterns observed in the recent complaints in Indore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ProtectionFeatureCard(
    feature: ProtectionFeature,
    onClick: () -> Unit
) {
    val greenColor = if (isSystemInDarkTheme()) SuccessGreenDark else SuccessGreen
    val statusText = when {
        feature.isFullyEnabled -> "Active"
        feature.completedCount > 0 -> "${feature.completedCount}/${feature.steps.size} Ready"
        else -> "Turn On"
    }
    val statusBg = when {
        feature.isFullyEnabled -> greenColor.copy(alpha = 0.14f)
        feature.completedCount > 0 -> Color(0xFFF59E0B).copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    }
    val statusFg = when {
        feature.isFullyEnabled -> greenColor
        feature.completedCount > 0 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (feature.isFullyEnabled) greenColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = feature.icon,
                        contentDescription = null,
                        tint = if (feature.isFullyEnabled) greenColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (feature.isRecommended && !feature.isFullyEnabled) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "START HERE",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = feature.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open setup",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureSetupBottomSheet(
    feature: ProtectionFeature,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val greenColor = if (isSystemInDarkTheme()) SuccessGreenDark else SuccessGreen
    val nextIndex = feature.steps.indexOfFirst { !it.isGranted && !(it.isOptional && it.isSkipped) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = feature.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (nextIndex == -1) {
                            "All permissions ready • 100% offline"
                        } else {
                            "Step ${nextIndex + 1} of ${feature.steps.size} • 100% offline"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (nextIndex == -1) greenColor else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = feature.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            feature.steps.forEachIndexed { index, step ->
                val isDone = step.isGranted || (step.isOptional && step.isSkipped)
                val isCurrent = index == nextIndex

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    border = if (isCurrent) {
                        androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else null
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (step.isGranted) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Enabled",
                                    tint = greenColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = when {
                                    step.isGranted -> "Enabled"
                                    step.isSkipped -> "Skipped"
                                    step.isOptional -> "Optional"
                                    else -> "Needed"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    step.isGranted -> greenColor
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        if (isCurrent || !isDone) {
                            Text(
                                text = step.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }

                        if (isCurrent) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = step.onGrant,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(step.actionLabel, fontWeight = FontWeight.Bold)
                                }
                                if (step.isOptional && step.onSkip != null) {
                                    TextButton(onClick = step.onSkip) {
                                        Text("Skip")
                                    }
                                }
                            }
                        } else if (step.isSkipped || !step.isGranted) {
                            TextButton(
                                onClick = step.onGrant,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text(step.actionLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = if (nextIndex == -1) {
                    ButtonDefaults.buttonColors(containerColor = greenColor)
                } else {
                    ButtonDefaults.outlinedButtonColors()
                }
            ) {
                Text(
                    text = if (nextIndex == -1) "Done" else "Close for Now",
                    fontWeight = FontWeight.Bold,
                    color = if (nextIndex == -1) Color.White else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun PermissionRow(title: String, description: String, isGranted: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val greenColor = if (isSystemInDarkTheme()) SuccessGreenDark else SuccessGreen
        Switch(
            checked = isGranted,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = greenColor
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val db = remember { AppDatabase.getDatabase(context) }
    val messages by db.messageDao().getAllMessages().collectAsStateWithLifecycle(initialValue = emptyList())
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }

    var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var isNotificationListenerEnabled by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var isPhoneStatePermissionGranted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) }
    var isOverlayPermissionGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isUsageStatsEnabled by remember { mutableStateOf(hasUsageStatsPermission(context)) }
    var isDefaultBrowser by remember { mutableStateOf(SafeBrowserLauncher.isDefaultBrowser(context)) }

    val isCoreProtected = isNotificationListenerEnabled || isAccessibilityEnabled || isDefaultBrowser
    val enabledShieldCount = listOf(
        isNotificationListenerEnabled || isAccessibilityEnabled,
        isPhoneStatePermissionGranted && (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || isUsageStatsEnabled) && isAccessibilityEnabled && isOverlayPermissionGranted,
        isDefaultBrowser || isAccessibilityEnabled
    ).count { it }

    var searchQuery by remember { mutableStateOf("") }
    val filteredMessages = remember(searchQuery, messages) {
        if (searchQuery.isBlank()) {
            messages
        } else {
            messages.filter {
                it.sender.contains(searchQuery, ignoreCase = true) ||
                it.content.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            db.messageDao().deleteJunkUiMessages()
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                isNotificationListenerEnabled = isNotificationListenerEnabled(context)
                isPhoneStatePermissionGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
                isOverlayPermissionGranted = Settings.canDrawOverlays(context)
                isUsageStatsEnabled = hasUsageStatsPermission(context)
                isDefaultBrowser = SafeBrowserLauncher.isDefaultBrowser(context)
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    db.messageDao().deleteJunkUiMessages()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {}
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp)
        ) {
            // Header
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_edgeguard_logo),
                            contentDescription = "EdgeGuard Logo",
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Text("EdgeGuard", fontWeight = FontWeight.Bold, fontSize = 28.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCoreProtected && messages.isNotEmpty()) {
                            val scope = rememberCoroutineScope()
                            IconButton(onClick = {
                                scope.launch {
                                    db.messageDao().deleteAll()
                                    ScamAnalyzer.getInstance(context).clearCache()
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete All")
                            }
                        }
                        IconButton(onClick = { navController.navigate("permissions") }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                }
                Text(
                    "Your Personal Cyber Guard at edge", 
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                var selectedLanguage by remember {
                    mutableStateOf(AlertTranslationManager.getSelectedLanguage(context))
                }
                var isLanguageDropdownExpanded by remember { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isLanguageDropdownExpanded = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp, 
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Alert Language / चेतावनी भाषा",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${selectedLanguage.nativeName} (${selectedLanguage.displayName})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (isLanguageDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Alert Language",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = isLanguageDropdownExpanded,
                        onDismissRequest = { isLanguageDropdownExpanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        AlertLanguage.entries.forEach { lang ->
                            val isSelected = selectedLanguage == lang
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = lang.nativeName,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedLanguage = lang
                                    AlertTranslationManager.setSelectedLanguage(context, lang)
                                    isLanguageDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                
                if (isCoreProtected && (messages.isNotEmpty() || searchQuery.isNotEmpty())) {
                    Spacer(modifier = Modifier.height(16.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (searchQuery.isEmpty()) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        decorationBox = { innerTextField ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    innerTextField()
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            if (!isCoreProtected) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = "Set Up Protection",
                        modifier = Modifier.size(80.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "Turn On Protection",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Pick the protections you want — Message, Call, or Link Shield. EdgeGuard guides you step by step, 100% offline.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = { navController.navigate("permissions") },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Set Up Protection", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                val greenColor = if (isSystemInDarkTheme()) SuccessGreenDark else SuccessGreen
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clickable { navController.navigate("permissions") },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isOverlayPermissionGranted || enabledShieldCount < 3) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        greenColor.copy(alpha = 0.14f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                !isNotificationListenerEnabled && !isAccessibilityEnabled && isDefaultBrowser ->
                                    "Link Shield active • Tap to add Message Shield"
                                (isNotificationListenerEnabled || isAccessibilityEnabled) && !isOverlayPermissionGranted ->
                                    "Message Shield active • Tap to enable pop-up alerts"
                                else -> "$enabledShieldCount of 3 core shields active • Manage"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isOverlayPermissionGranted || enabledShieldCount < 3) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                greenColor
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Manage shields",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                // Messages List
                if (messages.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("No messages scanned yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Unknown messages will appear here.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else if (filteredMessages.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No messages match your search.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredMessages) { message ->
                            val scope = rememberCoroutineScope()
                            MessageCard(
                                message = message,
                                onDelete = {
                                    scope.launch {
                                        db.messageDao().deleteMessage(message)
                                        ScamAnalyzer.getInstance(context).removeMessageFromCache(message.sender, message.content)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessageCard(message: MessageEntity, onDelete: () -> Unit) {
    val statusColor = when {
        message.analysisResult.contains("Scam") || message.analysisResult.contains("Alert") -> ErrorRed
        message.analysisResult == "Safe" || message.analysisResult.contains("Trusted") || message.analysisResult.contains("FALSE_POSITIVE") -> SuccessGreen
        else -> MaterialTheme.colorScheme.outline
    }

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()) }
    val formattedDate = remember(message.timestamp) { dateFormat.format(Date(message.timestamp)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    message.sender,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        message.analysisResult.uppercase(),
                        color = statusColor,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.labelLarge
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp).padding(start = 8.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    message.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(message.content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsScreen(navController: NavController) {
    val scrollState = rememberScrollState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Terms & Conditions") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp)
        ) {
            Text("Terms and Conditions", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Welcome to EdgeGuard. By using our app, you agree to the following terms:\n\n" +
                "1. Acceptance of Terms\nBy accessing and using this application, you accept and agree to be bound by the terms and provision of this agreement.\n\n" +
                "2. Description of Service\nEdgeGuard provides local on-device scanning of incoming notifications to detect potential scams using artificial intelligence.\n\n" +
                "3. Privacy & Data\nAll message scanning is performed locally on your device. We do not transmit your private messages to any external servers.\n\n" +
                "4. Disclaimer of Warranties\nThe app is provided \"as is\". We do not guarantee that all scams will be detected, nor do we take responsibility for false positives.\n\n" +
                "5. Limitation of Liability\nEdgeGuard and its developers shall not be liable for any direct, indirect, incidental, or consequential damages resulting from the use or inability to use the service.",
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 24.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(navController: NavController) {
    val scrollState = rememberScrollState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Policy") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(24.dp)
        ) {
            Text("Privacy Policy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Your privacy is our primary concern.\n\n" +
                "On-Device Processing:\n" +
                "EdgeGuard was built with a strict privacy-first architecture. All machine learning inference and message analysis happens locally on your phone using TensorFlow Lite. We use our highly trained A0908i model for this purpose. Your messages never leave your device.\n\n" +
                "Permissions:\n" +
                "- Notification Access: Required strictly to read incoming messages for analysis.\n" +
                "- Contacts Access: Used locally to determine if a sender is known to you.\n" +
                "- Overlay Permission: Used to display the scam warning immediately over other apps.\n\n" +
                "Data Retention:\n" +
                "Scanned messages are stored in a local encrypted database on your device and are automatically deleted after 12 days to conserve space and maintain privacy.\n\n" +
                "Contact & Support:\n" +
                "For privacy inquiries, security reports, or technical support, please contact us at parv335@gmail.com.\n\n" +
                "Changes to Privacy Policy:\n" +
                "We reserve the right to modify this privacy policy at any time, so please review it frequently.",
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 24.sp
            )
        }
    }
}

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    var accessibilityEnabled = 0
    val service = context.packageName + "/" + MessageReaderAccessibilityService::class.java.canonicalName
    try {
        accessibilityEnabled = Settings.Secure.getInt(
            context.applicationContext.contentResolver,
            Settings.Secure.ACCESSIBILITY_ENABLED
        )
    } catch (e: Settings.SettingNotFoundException) {
    }
    val mStringColonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
    if (accessibilityEnabled == 1) {
        val settingValue = Settings.Secure.getString(
            context.applicationContext.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )
        if (settingValue != null) {
            mStringColonSplitter.setString(settingValue)
            while (mStringColonSplitter.hasNext()) {
                val accessibilityService = mStringColonSplitter.next()
                if (accessibilityService.equals(service, ignoreCase = true)) {
                    return true
                }
            }
        }
    }
    return false
}

fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabledListeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    val packageName = context.packageName
    return enabledListeners?.contains(packageName) == true
}

fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
    } else {
        appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

@Composable
fun WelcomeScreen(navController: NavController, sharedPref: SharedPreferences) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_edgeguard_logo), 
                contentDescription = "EdgeGuard Logo", 
                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(20.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text("EdgeGuard", fontWeight = FontWeight.Bold, fontSize = 36.sp)
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "Welcome to EdgeGuard! Our on-device AI scans incoming notifications to detect scams, protecting you entirely locally. Your messages never leave your phone.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Terms & Conditions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { navController.navigate("terms") }
                )
                Text(
                    text = "  |  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Privacy Policy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { navController.navigate("privacy") }
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Button(
                onClick = {
                    sharedPref.edit { putBoolean("has_accepted_tc", true) }
                    navController.navigate("home") {
                        popUpTo("welcome") { inclusive = true }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("I Accept T&C", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AccessibilityProminentDisclosureDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "Accessibility Disclosure",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Accessibility Permission Required for Scam Protection",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Bullet 1: API & Purpose
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = "This app uses the AccessibilityService API to read incoming message text displayed on your screen inside supported messaging apps to detect social engineering and cyber fraud in real time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                }

                // Bullet 2: 100% On-Device Privacy
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .size(8.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = "All AI and NLP analysis happens 100% offline on your device. Your private conversations and screen content are never transmitted to any server or shared with third parties.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Agree & Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Not Now", color = MaterialTheme.colorScheme.outline)
            }
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    )
}



