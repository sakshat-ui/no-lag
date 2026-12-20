
package com.nolag.gamebooster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Background = Color(0xFF07110C)
private val CardColor = Color(0xFF102019)
private val Green = Color(0xFF20D887)
private val Muted = Color(0xFF91A99A)
private val White = Color(0xFFEAF5EE)

data class InstalledGame(
    val name: String,
    val packageName: String
)

data class DeviceStats(
    val ramUsed: Long = 0,
    val ramTotal: Long = 0,
    val battery: Int = 0,
    val batteryTemp: Float = 0f,
    val thermal: String = "Checking",
    val refreshRate: Float = 0f,
    val download: Long = 0,
    val upload: Long = 0,
    val cpuCores: Int = 0
)

class MainActivity : ComponentActivity() {

    private var previousRx = -1L
    private var previousTx = -1L

    fun getInstalledGames(): List<InstalledGame> {

        val query = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return packageManager
            .queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val app = info.activityInfo.applicationInfo
                val packageName = app.packageName

                if (packageName == this.packageName) {
                    null
                } else {
                    InstalledGame(
                        name = info.loadLabel(packageManager).toString(),
                        packageName = packageName
                    )
                }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }

    fun launchGame(packageName: String) {

        val launchIntent =
            packageManager.getLaunchIntentForPackage(packageName)

        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launchIntent)
        } else {
            Toast.makeText(
                this,
                "Game could not be launched",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun readDeviceStats(): DeviceStats {

        val manager = getSystemService(
            Context.ACTIVITY_SERVICE
        ) as ActivityManager

        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)

        val batteryIntent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, 0
        ) ?: 0

        val scale = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val battery = if (scale > 0) {
            level * 100 / scale
        } else 0

        val temperature = (
            batteryIntent?.getIntExtra(
                BatteryManager.EXTRA_TEMPERATURE, 0
            ) ?: 0
        ) / 10f

        val power = getSystemService(
            Context.POWER_SERVICE
        ) as PowerManager

        val thermal = if (Build.VERSION.SDK_INT >= 29) {
            when (power.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown"
            }
        } else "Unavailable"

        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()

        val download = if (
            previousRx >= 0 && rx >= previousRx
        ) rx - previousRx else 0L

        val upload = if (
            previousTx >= 0 && tx >= previousTx
        ) tx - previousTx else 0L

        previousRx = rx
        previousTx = tx

        return DeviceStats(
            ramUsed = memory.totalMem - memory.availMem,
            ramTotal = memory.totalMem,
            battery = battery,
            batteryTemp = temperature,
            thermal = thermal,
            refreshRate = windowManager.defaultDisplay.refreshRate,
            download = download,
            upload = upload,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GameBoosterApp(this)
        }
    }
}

@Composable
fun GameBoosterApp(activity: MainActivity) {

    var stats by remember {
        mutableStateOf(DeviceStats())
    }

    val games = remember {
        activity.getInstalledGames()
    }

    var selectedGame by remember {
        mutableStateOf<InstalledGame?>(null)
    }

    var showPicker by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        while (true) {
            stats = activity.readDeviceStats()
            delay(1000)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Green,
            background = Background,
            surface = CardColor
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {

            Text(
                "GAME BOOSTER",
                color = Green,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "GAMING PERFORMANCE CENTER",
                color = Muted,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(24.dp))

            SectionTitle("GAME BOOST MODE")

            Spacer(Modifier.height(10.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = CardColor
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    Modifier.padding(16.dp)
                ) {

                    Text(
                        "SELECT YOUR GAME",
                        color = Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedGame?.name ?: "Choose installed game",
                            color = White
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            selectedGame?.let {
                                activity.launchGame(it.packageName)
                            } ?: run {
                                showPicker = true
                            }
                        },
                        enabled = selectedGame != null,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Green,
                            contentColor = Background
                        )
                    ) {
                        Text(
                            "LAUNCH GAME",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Launches your selected installed game. " +
                        "No root or Shizuku required.",
                        color = Muted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            SectionTitle("DEVICE PERFORMANCE")

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "CPU CORES",
                    "${stats.cpuCores}",
                    "Available processors",
                    Modifier.weight(1f)
                )
                StatCard(
                    "DISPLAY",
                    "${stats.refreshRate.toInt()} Hz",
                    "Refresh rate",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "RAM USED",
                    "${stats.ramUsed / 1048576} MB",
                    "Device memory",
                    Modifier.weight(1f)
                )
                StatCard(
                    "BATTERY",
                    "${stats.battery}%",
                    "Battery level",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))

            SectionTitle("NETWORK MONITOR")

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "DOWNLOAD",
                    formatSpeed(stats.download),
                    "Device-wide",
                    Modifier.weight(1f)
                )
                StatCard(
                    "UPLOAD",
                    formatSpeed(stats.upload),
                    "Device-wide",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                "Network readings are device-wide, not game-only. " +
                "Android does not allow this app to reserve bandwidth " +
                "for another game.",
                color = Muted,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(24.dp))

            SectionTitle("THERMAL MONITOR")

            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "BATTERY TEMP",
                    "${stats.batteryTemp} °C",
                    "Battery sensor",
                    Modifier.weight(1f)
                )
                StatCard(
                    "THERMAL STATUS",
                    stats.thermal,
                    "Android system",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))

            SectionTitle("ADVANCED MONITORING")

            Spacer(Modifier.height(10.dp))

            StatCard(
                "GPU / GAME FPS",
                "Device dependent",
                "Direct metrics for other games may be restricted.",
                Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            Text(
                "NO-LAG • GAMING PERFORMANCE",
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            containerColor = CardColor,
            title = {
                Text("SELECT GAME", color = Green)
            },
            text = {
                if (games.isEmpty()) {
                    Text(
                        "No launchable apps found.",
                        color = White
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 400.dp)
                    ) {
                        items(games) { game ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedGame = game
                                        showPicker = false
                                    }
                                    .padding(vertical = 13.dp)
                            ) {
                                Text(
                                    game.name,
                                    color = White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    game.packageName,
                                    color = Muted,
                                    fontSize = 10.sp
                                )
                            }
                            HorizontalDivider(
                                color = Color(0xFF263B30)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showPicker = false }
                ) {
                    Text("CLOSE", color = Green)
                }
            }
        )
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        title,
        color = Green,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
    )
}

@Composable
fun StatCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {
        Column(
            Modifier.padding(14.dp)
        ) {
            Text(
                title,
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(9.dp))

            Text(
                value,
                color = Green,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Text(
                description,
                color = Muted,
                fontSize = 10.sp
            )
        }
    }
}

fun formatSpeed(bytes: Long): String {
    val kb = bytes / 1024.0

    return if (kb >= 1024) {
        String.format("%.2f MB/s", kb / 1024)
    } else {
        String.format("%.1f KB/s", kb)
    }
}
