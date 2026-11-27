package tech.sociallink.myphonelock.ui.screen

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.sociallink.myphonelock.ui.theme.StatusSuccess
import tech.sociallink.myphonelock.ui.theme.StatusWarning

@Composable
fun ProvisioningScreen(
    isDeviceOwner: Boolean,
    onRefreshStatus: () -> Unit,
    onProceedToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var selectedMethod by remember { mutableIntStateOf(0) }

    val rawDpmCommand = "dpm set-device-owner tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver"
    val macAdbCommand = "~/Library/Android/sdk/platform-tools/adb shell dpm set-device-owner tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver"
    val standardAdbCommand = "adb shell dpm set-device-owner tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver"

    val methods = listOf(
        Triple("1. Same Phone (No PC)", Icons.Default.Wifi, 0),
        Triple("2. Computer (Mac/PC)", Icons.Default.Cable, 1),
        Triple("3. 2nd Phone (OTG)", Icons.Default.PhoneAndroid, 2),
        Triple("4. QR Code (Setup)", Icons.Default.QrCode, 3)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Device Provisioning",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Android Focus Lock operates as a Device Policy Controller (DPC). To lock the device into hardware kiosk mode, it must be provisioned as Device Owner.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Status Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        width = 1.dp,
                        color = if (isDeviceOwner) StatusSuccess else StatusWarning,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isDeviceOwner) StatusSuccess else StatusWarning)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = if (isDeviceOwner) "Device Owner Active" else "Device Owner Not Active",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isDeviceOwner) StatusSuccess else StatusWarning
                    )
                    Text(
                        text = if (isDeviceOwner) {
                            "Hardware kiosk restriction privileges are fully granted."
                        } else {
                            "Select one of the 4 provisioning methods below to activate."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Method Selector Header
            Text(
                text = "Select Provisioning Method",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Method Selector Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((title, icon, index) in methods) {
                    val isSelected = selectedMethod == index
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedMethod = index },
                        label = { Text(title, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = {
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Active Method Content
            when (selectedMethod) {
                0 -> SamePhoneMethodContent(
                    context = context,
                    command = rawDpmCommand
                )
                1 -> ComputerMethodContent(
                    context = context,
                    macCommand = macAdbCommand,
                    standardCommand = standardAdbCommand
                )
                2 -> PhoneToPhoneMethodContent(
                    context = context,
                    command = rawDpmCommand
                )
                3 -> QrCodeMethodContent()
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Universal Safeguard Notice
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        text = "Android Security Rule: Existing Accounts",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "If Android returns 'Not allowed to set device owner because there are already several users/accounts', temporarily remove your Google or personal accounts in Settings -> Accounts before running the command, then re-add them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_SYNC_SETTINGS))
                                } catch (e: Exception) {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Open Accounts Settings",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Action Buttons
        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onRefreshStatus,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = "Re-check Device Owner Status",
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onProceedToDashboard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = if (isDeviceOwner) "Proceed to Dashboard" else "Continue (View Setup)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SamePhoneMethodContent(
    context: Context,
    command: String
) {
    Column {
        Text(
            text = "Method 1: Directly On This Phone (No Computer)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Android 11+ allows connecting to ADB directly on the same device using Wireless Debugging.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        StepItem(
            stepNumber = "1",
            text = "Connect this phone to Wi-Fi or turn on a portable hotspot."
        )
        StepItem(
            stepNumber = "2",
            text = "Install an on-device ADB terminal app like LADB or Shizuku:"
        )

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 30.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { openPlayStoreOrWeb(context, "com.draco.ladb", "https://play.google.com/store/apps/details?id=com.draco.ladb") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Get LADB", fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { openPlayStoreOrWeb(context, "moe.shizuku.privileged.api", "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Get Shizuku", fontSize = 12.sp)
            }
        }

        StepItem(
            stepNumber = "3",
            text = "Open Developer Options -> turn ON Wireless Debugging -> tap 'Pair device with pairing code'."
        )
        StepItem(
            stepNumber = "4",
            text = "Put screen in Split-Screen mode: enter the 6-digit code and pairing port into LADB."
        )
        StepItem(
            stepNumber = "5",
            text = "In the connected LADB terminal, paste and execute the command below:"
        )

        Spacer(modifier = Modifier.height(10.dp))

        CodeSnippetBox(
            context = context,
            label = "Command for LADB on-device terminal:",
            command = command
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                } catch (e: Exception) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Developer Options Directly")
        }
    }
}

@Composable
private fun ComputerMethodContent(
    context: Context,
    macCommand: String,
    standardCommand: String
) {
    Column {
        Text(
            text = "Method 2: Mac / PC via USB Cable",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Connect via USB cable and run ADB from your computer terminal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        StepItem(
            stepNumber = "1",
            text = "Turn ON USB Debugging in Developer Options on this phone."
        )
        StepItem(
            stepNumber = "2",
            text = "Connect phone to computer with USB cable. When prompted on phone, tap 'Always allow'."
        )
        StepItem(
            stepNumber = "3",
            text = "Open terminal on your computer and run one of the commands below:"
        )

        Spacer(modifier = Modifier.height(10.dp))

        CodeSnippetBox(
            context = context,
            label = "For Mac Terminal (using Android Studio SDK path):",
            command = macCommand
        )

        Spacer(modifier = Modifier.height(8.dp))

        CodeSnippetBox(
            context = context,
            label = "For Windows / Standard ADB in PATH:",
            command = standardCommand
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                } catch (e: Exception) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Developer Options Directly")
        }
    }
}

@Composable
private fun PhoneToPhoneMethodContent(
    context: Context,
    command: String
) {
    Column {
        Text(
            text = "Method 3: 2nd Android Phone (USB-C to USB-C)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Use another Android device as the controller using a USB-C to USB-C cable or OTG adapter.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        StepItem(
            stepNumber = "1",
            text = "On the 2nd phone, install 'Bugjaeger Mobile DPC - ADB' from Google Play:"
        )

        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.padding(start = 30.dp, bottom = 6.dp)) {
            OutlinedButton(
                onClick = { openPlayStoreOrWeb(context, "eu.sisik.hackendebug", "https://play.google.com/store/apps/details?id=eu.sisik.hackendebug") },
                shape = RoundedCornerShape(6.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Get Bugjaeger on Google Play", fontSize = 12.sp)
            }
        }

        StepItem(
            stepNumber = "2",
            text = "Connect both phones with a USB-C to USB-C cable (or USB-OTG adapter)."
        )
        StepItem(
            stepNumber = "3",
            text = "On this target phone, tap 'Allow USB Debugging' when prompted."
        )
        StepItem(
            stepNumber = "4",
            text = "Open Bugjaeger on the 2nd phone: go to the 'DPC' tab -> tap 'Make Device Owner' -> select Focus Lock (or use the Terminal tab and paste the command below):"
        )

        Spacer(modifier = Modifier.height(10.dp))

        CodeSnippetBox(
            context = context,
            label = "Command for Bugjaeger Terminal:",
            command = command
        )
    }
}

@Composable
private fun QrCodeMethodContent() {
    Column {
        Text(
            text = "Method 4: QR Code Provisioning (No ADB Required)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "The official Android Enterprise method for clean or factory-reset devices with zero computers or ADB.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        StepItem(
            stepNumber = "1",
            text = "Power on a factory-reset device to the initial 'Hi there / Welcome' setup screen."
        )
        StepItem(
            stepNumber = "2",
            text = "Tap 6 times rapidly on any blank white area of the setup screen."
        )
        StepItem(
            stepNumber = "3",
            text = "The camera opens automatically in Android Enterprise QR Enrollment mode."
        )
        StepItem(
            stepNumber = "4",
            text = "Scan the enterprise provisioning QR code. The phone connects to Wi-Fi, downloads the Focus Lock APK, and activates Device Owner automatically."
        )
    }
}

@Composable
private fun StepItem(stepNumber: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun CodeSnippetBox(
    context: Context,
    label: String,
    command: String
) {
    Column {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Command", command))
                    Toast.makeText(context, "Command copied to clipboard", Toast.LENGTH_SHORT).show()
                }
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = command,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun openPlayStoreOrWeb(context: Context, packageName: String, fallbackUrl: String) {
    try {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(marketIntent)
    } catch (e: Exception) {
        try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(webIntent)
        } catch (e2: Exception) {
            Toast.makeText(context, "Could not open browser or Play Store", Toast.LENGTH_SHORT).show()
        }
    }
}
