package com.nolag.gamebooster

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
private val SecondaryGreen = Color(0xFF83CDA9)
private val White = Color(0xFFEAF5EE)
private val Muted = Color(0xFF91A99A)

data class DeviceStats(
    val ramUsed: Long = 0,
    val ramTotal: Long = 0,
    val battery: Int = 0,
    val batteryTemp: Float = 0f,
    val thermal: String = "Checking...",
    val refreshRate: Float = 0f,
    val downloadSpeed: Long = 0,
    val uploadSpeed: Long = 0,
    val cpuCores: Int = 0
)

class MainActivity : ComponentActivity() {

    private var previousRx = 0L
    private var previousTx = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GameBoosterApp(this)
        }
    }

    fun readDeviceStats(): DeviceStats {

        val activityManager =
            getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val totalRam = memoryInfo.totalMem
        val availableRam = memoryInfo.availMem
        val usedRam = totalRam - availableRam

        val batteryIntent = registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val batteryLevel = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_LEVEL, 0
        ) ?: 0

        val batteryScale = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_SCALE, 100
        ) ?: 100

        val batteryPercent =
            if (batteryScale > 0) {
                batteryLevel * 100 / batteryScale
            } else {
                0
            }

        val temperature = (
            batteryIntent?.getIntExtra(
                BatteryManager.EXTRA_TEMPERATURE, 0
            ) ?: 0
        ) / 10f

        val powerManager =
            getSystemService(Context.POWER_SERVICE) as PowerManager

        val thermalStatus = if (Build.VERSION.SDK_INT >= 29) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Normal"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown"
            }
        } else {
            "Unavailable"
        }

        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()

        var download = 0L
        var upload = 0L

        if (
            previousRx > 0L &&
            previousTx > 0L &&
            rx >= previousRx &&
            tx >= previousTx
        ) {
            download = rx - previousRx
            upload = tx - previousTx
        }

        previousRx = rx
        previousTx = tx

        val refresh = windowManager.defaultDisplay.refreshRate

        return DeviceStats(
            ramUsed = usedRam,
            ramTotal = totalRam,
            battery = batteryPercent,
            batteryTemp = temperature,
            thermal = thermalStatus,
            refreshRate = refresh,
            downloadSpeed = download,
            uploadSpeed = upload,
            cpuCores = Runtime.getRuntime().availableProcessors()
        )
    }
}

@Composable
fun GameBoosterApp(activity: MainActivity) {

    var stats by remember {
        mutableStateOf(DeviceStats())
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
            surface = CardColor,
            onBackground = White,
            onSurface = White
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
                text = "GAME BOOSTER",
                color = Green,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = "PERFORMANCE MONITOR",
                color = Muted,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(24.dp))

            Text(
                text = "DEVICE STATUS",
                color = SecondaryGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "BATTERY",
                    "${stats.battery}%",
                    "Current level",
                    Modifier.weight(1f)
                )

                StatCard(
                    "REFRESH RATE",
                    "${stats.refreshRate.toInt()} Hz",
                    "Display mode",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "CPU CORES",
                    "${stats.cpuCores}",
                    "Available processors",
                    Modifier.weight(1f)
                )

                StatCard(
                    "THERMAL",
                    stats.thermal,
                    "Android thermal status",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "MEMORY MONITOR",
                color = SecondaryGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            StatCard(
                "RAM USED",
                "${stats.ramUsed / (1024 * 1024)} MB",
                "Total: ${stats.ramTotal / (1024 * 1024)} MB",
                Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            Text(
                "NETWORK MONITOR",
                color = SecondaryGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    "DOWNLOAD",
                    formatSpeed(stats.downloadSpeed),
                    "Device-wide traffic",
                    Modifier.weight(1f)
                )

                StatCard(
                    "UPLOAD",
                    formatSpeed(stats.uploadSpeed),
                    "Device-wide traffic",
                    Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "TEMPERATURE MONITOR",
                color = SecondaryGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            StatCard(
                "BATTERY TEMPERATURE",
                "${stats.batteryTemp} °C",
                "Battery sensor reading",
                Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            Text(
                "ADVANCED MONITORING",
                color = SecondaryGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            StatCard(
                "GPU MONITOR",
                "Device-dependent",
                "Direct GPU metrics may be restricted",
                Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            StatCard(
                "GAME FPS",
                "Not exposed",
                "Actual FPS of other games requires supported access",
                Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(30.dp))

            Text(
                "NO-LAG  •  VERSION 1.0",
                color = Muted,
                fontSize = 10.sp,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(20.dp))
        }
    }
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
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardColor
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                title,
                color = Muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            Text(
                value,
                color = Green,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(5.dp))

            Text(
                description,
                color = SecondaryGreen,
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
