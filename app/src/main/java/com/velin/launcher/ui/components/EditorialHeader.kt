package com.velin.launcher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.velin.launcher.model.HomeAlignment
import com.velin.launcher.ui.theme.PaperTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Formatter24H = DateTimeFormatter.ofPattern("HH:mm", Locale.JAPAN)
private val Formatter12H = DateTimeFormatter.ofPattern("h:mm", Locale.JAPAN)
private val FormatterDateJa = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.JAPANESE)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EditorialHeader(
    use24HourClock: Boolean,
    showBattery: Boolean,
    homeAlignment: HomeAlignment,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = PaperTheme.colors
    val typography = PaperTheme.typography

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var batteryLevel by remember { mutableIntStateOf(-1) }
    var isCharging by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        fun updateBatteryFromIntent(intent: Intent?) {
            if (intent == null) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) {
                batteryLevel = (level * 100) / scale
            }
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }

        // 初期バッテリー状態を取得
        val initialBattery = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        updateBatteryFromIntent(initialBattery)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        now = LocalDateTime.now()
                    }
                    Intent.ACTION_BATTERY_CHANGED -> {
                        updateBatteryFromIntent(intent)
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        now = LocalDateTime.now()

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val horizontalAlign = when (homeAlignment) {
        HomeAlignment.START -> Alignment.Start
        HomeAlignment.CENTER -> Alignment.CenterHorizontally
        HomeAlignment.END -> Alignment.End
    }

    val timeText = remember(now, use24HourClock) {
        now.format(if (use24HourClock) Formatter24H else Formatter12H)
    }
    val dateText = remember(now) {
        now.format(FormatterDateJa)
    }
    val subtitleText = remember(dateText, showBattery, batteryLevel, isCharging) {
        if (showBattery && batteryLevel in 0..100) {
            val batteryLabel = if (isCharging) "充電 $batteryLevel%" else "$batteryLevel%"
            "$dateText  ·  $batteryLabel"
        } else {
            dateText
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = horizontalAlign
    ) {
        Text(
            text = timeText,
            style = typography.clock,
            color = colors.inkPrimary,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = subtitleText,
            style = typography.dateSubtitle,
            color = colors.inkSecondary,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDateClick
                )
                .padding(vertical = 2.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 書籍の章扉を思わせる極細の飾り罫
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(1.dp)
                .background(colors.bookmarkAccent.copy(alpha = 0.55f))
        )
    }
}
