package com.islambasics.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.SensorManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.islambasics.app.core.CITIES
import com.islambasics.app.core.Compass
import com.islambasics.app.core.CompassReading
import com.islambasics.app.core.LocationFinder
import com.islambasics.app.core.LocationStore
import com.islambasics.app.core.QiblaLocation
import com.islambasics.app.core.QiblaMath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val ALIGN_TOLERANCE = 3f

@Composable
fun QiblaScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val store = remember { LocationStore(context) }
    val finder = remember { LocationFinder(context) }

    var location by remember { mutableStateOf(store.load()) }
    var reading by remember { mutableStateOf<CompassReading?>(null) }
    var searching by remember { mutableStateOf(false) }
    var showCities by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    fun hasPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun startGps() {
        searching = true
        finder.start { fix ->
            val acc = if (fix.hasAccuracy()) fix.accuracy else null
            val current = location
            // keep the more accurate fix
            if (current == null || !current.fromGps || acc == null || (current.accuracyM ?: Float.MAX_VALUE) >= acc) {
                val l = QiblaLocation(fix.latitude, fix.longitude, "آپ کی موجودہ جگہ", true, acc)
                location = l
                store.save(l)
            }
            if (acc != null && acc < 100f) searching = false
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) {
            permissionDenied = false
            startGps()
        } else {
            permissionDenied = true
        }
    }

    val compass = remember { Compass(context) { reading = it } }
    DisposableEffect(Unit) {
        compass.start()
        if (hasPermission()) startGps()
        onDispose {
            compass.stop()
            finder.stop()
        }
    }
    // stop the spinner after a while even without a precise fix
    LaunchedEffect(searching) {
        if (searching) {
            kotlinx.coroutines.delay(20_000)
            searching = false
        }
    }

    val loc = location
    val qibla = loc?.let { QiblaMath.bearing(it.lat, it.lng).toFloat() }
    val declination = loc?.let { Compass.declination(it.lat, it.lng) } ?: 0f
    val r = reading
    val headingTrue = r?.let { (it.heading + declination + 360f) % 360f }
    val turn = if (qibla != null && headingTrue != null) QiblaMath.turn(qibla, headingTrue) else null
    val aligned = turn != null && abs(turn) <= ALIGN_TOLERANCE

    LaunchedEffect(aligned) {
        if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val ringColor by animateColorAsState(if (aligned) AppColors.Done else AppColors.Green, label = "ring")

    Scaffold(
        containerColor = AppColors.Cream,
        topBar = { AppHeader("قبلہ رخ", "Qibla direction", onBack) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---------------- dial
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                QiblaDial(
                    heading = headingTrue ?: 0f,
                    qibla = qibla,
                    ringColor = ringColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // ---------------- main instruction
            when {
                loc == null -> UrduText("قبلہ معلوم کرنے کے لیے پہلے اپنی جگہ معلوم کریں یا شہر چنیں", size = 17.sp, textAlign = TextAlign.Center)
                !compass.available -> UrduText(
                    "اس فون میں کمپاس سینسر نہیں ہے۔ قبلہ شمال سے ${qibla?.roundToInt()}° پر ہے — کسی اور کمپاس یا سورج کی سمت سے اندازہ کریں۔",
                    size = 16.sp, textAlign = TextAlign.Center,
                )
                r == null -> UrduText("کمپاس شروع ہو رہا ہے…", size = 16.sp)
                aligned -> UrduText("✓ آپ قبلہ رخ ہیں", size = 24.sp, bold = true, color = AppColors.Done)
                turn != null && turn > 0 -> UrduText("دائیں مڑیں ${abs(turn).roundToInt()}°", size = 22.sp, bold = true, color = AppColors.Green)
                turn != null -> UrduText("بائیں مڑیں ${abs(turn).roundToInt()}°", size = 22.sp, bold = true, color = AppColors.Green)
            }

            // ---------------- warnings
            if (r != null && r.tilted) {
                Hint("📱 فون کو زمین کے متوازی (بالکل سیدھا) رکھیں تاکہ سمت درست آئے۔")
            }
            if (r != null && (r.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE || r.accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW)) {
                Hint("🔄 کمپاس کیلیبریٹ کریں: فون کو ہوا میں انگریزی کے 8 کی شکل میں تین چار بار گھمائیں۔")
            }

            // ---------------- location buttons
            if (permissionDenied) {
                Hint("لوکیشن کی اجازت نہیں ملی۔ آپ نیچے سے اپنا شہر چن سکتے ہیں۔")
            } else if (hasPermission() && !finder.isEnabled()) {
                Hint("فون کی لوکیشن (GPS) بند ہے۔")
                OutlinedButton(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                }) { Text("لوکیشن آن کریں", color = AppColors.Green) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (hasPermission()) startGps()
                        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    if (searching) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = null)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("میری جگہ")
                }
                OutlinedButton(onClick = { showCities = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.LocationCity, contentDescription = null, tint = AppColors.Green)
                    Spacer(Modifier.width(6.dp))
                    Text("شہر چنیں", color = AppColors.Green)
                }
            }

            // ---------------- details
            if (loc != null && qibla != null) {
                AppCard {
                    InfoRow("قبلہ کی سمت", "${"%.1f".format(qibla)}° شمال سے (گھڑی کی سمت)")
                    InfoRow("مکہ مکرمہ تک فاصلہ", "${"%,d".format(QiblaMath.distanceKm(loc.lat, loc.lng).roundToInt())} کلومیٹر")
                    InfoRow(
                        "مقام",
                        loc.label + (loc.accuracyM?.let { " (±${it.roundToInt()} میٹر)" } ?: ""),
                    )
                    InfoRow("مقناطیسی انحراف", "${"%+.1f".format(declination)}° (خود بخود درست کیا گیا)")
                }
            }
            AppCard(container = AppColors.GoldSoft) {
                UrduText("درست سمت کے لیے", size = 15.sp, bold = true, color = AppColors.GoldDark)
                UrduText(
                    "• فون کو ہتھیلی پر سیدھا رکھیں۔\n• لوہے، مقناطیس، اسپیکر اور بجلی کے آلات سے دور رہیں — گاڑی کے اندر کمپاس غلط ہو سکتا ہے۔\n• سبز رنگ اور ہلکی تھرتھراہٹ کا مطلب ہے کہ آپ قبلہ رخ ہیں۔\n• شک ہو تو مقامی مسجد کی سمت سے تصدیق کر لیں۔",
                    size = 14.sp,
                )
            }
            LatinText("Bearing uses the great-circle direction to the Kaaba and corrects the compass to true north using the World Magnetic Model.", size = 11.sp, textAlign = TextAlign.Center)
        }
    }

    if (showCities) {
        AlertDialog(
            onDismissRequest = { showCities = false },
            title = { Text("شہر چنیں") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(CITIES) { c ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                                finder.stop()
                                searching = false
                                val l = QiblaLocation(c.lat, c.lng, c.nameUr, false, null)
                                location = l
                                store.save(l)
                                showCities = false
                            }.padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            UrduText(c.nameUr, Modifier.weight(1f), size = 16.sp)
                            LatinText(c.nameEn, size = 12.sp, ltr = true)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCities = false }) { Text("بند کریں") } },
        )
    }
}

@Composable
private fun Hint(text: String) {
    UrduText(
        text,
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AppColors.GoldSoft).padding(10.dp),
        size = 14.sp,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        UrduText(label, Modifier.weight(1f), size = 14.sp, color = AppColors.Muted)
        UrduText(value, size = 14.sp, bold = true)
    }
}

/**
 * Compass dial. The card rotates so N points to true north; the Kaaba sits on the ring at the
 * Qibla bearing; the fixed pointer at the top is where the phone is facing.
 */
@Composable
private fun QiblaDial(heading: Float, qibla: Float?, ringColor: Color, modifier: Modifier) {
    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    Canvas(modifier) {
        val c = center
        val radius = size.minDimension / 2f * 0.86f
        drawCircle(Color.White, radius, c)
        drawCircle(ringColor, radius, c, style = Stroke(width = radius * 0.06f))

        rotate(-heading, c) {
            // ticks every 10°, longer every 30°
            for (deg in 0 until 360 step 10) {
                val long = deg % 30 == 0
                val a = Math.toRadians(deg.toDouble() - 90.0)
                val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(
                    if (long) AppColors.Ink else AppColors.Line,
                    c + dir * (radius * (if (long) 0.80f else 0.86f)),
                    c + dir * (radius * 0.94f),
                    strokeWidth = radius * (if (long) 0.018f else 0.01f),
                )
            }
            // N E S W
            labelPaint.textSize = radius * 0.13f
            listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W").forEach { (deg, txt) ->
                val a = Math.toRadians(deg.toDouble() - 90.0)
                val pos = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * (radius * 0.66f)
                labelPaint.color = if (deg == 0) android.graphics.Color.rgb(0xC6, 0x28, 0x28) else android.graphics.Color.rgb(0x1F, 0x2A, 0x26)
                drawContext.canvas.nativeCanvas.drawText(txt, pos.x, pos.y + labelPaint.textSize * 0.35f, labelPaint)
            }
            if (qibla != null) {
                val a = Math.toRadians(qibla.toDouble() - 90.0)
                val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(AppColors.Gold, c, c + dir * (radius * 0.70f), strokeWidth = radius * 0.035f, cap = StrokeCap.Round)
                drawKaaba(c + dir * (radius * 0.80f), radius * 0.13f, heading)
            }
            drawCircle(AppColors.Green, radius * 0.05f, c)
        }

        // fixed pointer: where the phone points
        val tip = Offset(c.x, c.y - radius * 1.12f)
        val path = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - radius * 0.07f, tip.y - radius * 0.0f + radius * 0.12f)
            lineTo(tip.x + radius * 0.07f, tip.y + radius * 0.12f)
            close()
        }
        drawPath(path, ringColor)
    }
}

/** Small Kaaba icon, kept upright on screen. */
private fun DrawScope.drawKaaba(center: Offset, s: Float, uprightRotation: Float) {
    rotate(uprightRotation, center) {
        drawRect(Color(0xFF1B1B1B), Offset(center.x - s / 2, center.y - s / 2), Size(s, s))
        drawRect(AppColors.Gold, Offset(center.x - s / 2, center.y - s * 0.22f), Size(s, s * 0.14f))
    }
}
