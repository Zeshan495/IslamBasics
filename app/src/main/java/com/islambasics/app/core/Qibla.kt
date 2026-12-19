package com.islambasics.app.core

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.view.Surface
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Great-circle maths to the Kaaba. */
object QiblaMath {
    const val KAABA_LAT = 21.4224779
    const val KAABA_LNG = 39.8251832

    /** Initial great-circle bearing from the point to the Kaaba, degrees from TRUE north (0..360). */
    fun bearing(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat)
        val p2 = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /** Distance to the Kaaba in km (haversine). */
    fun distanceKm(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat)
        val p2 = Math.toRadians(KAABA_LAT)
        val dp = p2 - p1
        val dl = Math.toRadians(KAABA_LNG - lng)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 6371.0 * 2 * asin(sqrt(a))
    }

    /** Signed smallest difference target - current in degrees, -180..180 (positive = turn right). */
    fun turn(target: Float, current: Float): Float {
        var d = (target - current) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }
}

data class Place(val nameUr: String, val nameEn: String, val lat: Double, val lng: Double)

/** Manual fallback when GPS is off or unavailable. */
val CITIES = listOf(
    Place("کراچی", "Karachi", 24.8607, 67.0011),
    Place("لاہور", "Lahore", 31.5204, 74.3587),
    Place("اسلام آباد", "Islamabad", 33.6844, 73.0479),
    Place("راولپنڈی", "Rawalpindi", 33.5651, 73.0169),
    Place("فیصل آباد", "Faisalabad", 31.4504, 73.1350),
    Place("ملتان", "Multan", 30.1575, 71.5249),
    Place("پشاور", "Peshawar", 34.0151, 71.5249),
    Place("کوئٹہ", "Quetta", 30.1798, 66.9750),
    Place("حیدرآباد", "Hyderabad", 25.3960, 68.3578),
    Place("گوجرانوالہ", "Gujranwala", 32.1877, 74.1945),
    Place("سیالکوٹ", "Sialkot", 32.4945, 74.5229),
    Place("سکھر", "Sukkur", 27.7052, 68.8574),
    Place("بہاولپور", "Bahawalpur", 29.3956, 71.6836),
    Place("مظفرآباد", "Muzaffarabad", 34.3700, 73.4711),
    Place("گلگت", "Gilgit", 35.9208, 74.3144),
    Place("مدینہ منورہ", "Madinah", 24.4672, 39.6111),
    Place("ریاض", "Riyadh", 24.7136, 46.6753),
    Place("جدہ", "Jeddah", 21.4858, 39.1925),
    Place("دبئی", "Dubai", 25.2048, 55.2708),
    Place("دوحہ", "Doha", 25.2854, 51.5310),
    Place("مسقط", "Muscat", 23.5880, 58.3829),
    Place("دہلی", "Delhi", 28.6139, 77.2090),
    Place("لندن", "London", 51.5074, -0.1278),
    Place("مانچسٹر", "Manchester", 53.4808, -2.2426),
    Place("نیویارک", "New York", 40.7128, -74.0060),
    Place("ٹورنٹو", "Toronto", 43.6532, -79.3832),
    Place("سڈنی", "Sydney", -33.8688, 151.2093),
)

/** Where the Qibla is computed from, remembered between launches so it works offline. */
data class QiblaLocation(val lat: Double, val lng: Double, val label: String, val fromGps: Boolean, val accuracyM: Float?)

class LocationStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("qibla", Context.MODE_PRIVATE)
    fun load(): QiblaLocation? {
        if (!prefs.contains("lat")) return null
        return QiblaLocation(
            lat = prefs.getFloat("lat", 0f).toDouble(),
            lng = prefs.getFloat("lng", 0f).toDouble(),
            label = prefs.getString("label", "") ?: "",
            fromGps = prefs.getBoolean("gps", false),
            accuracyM = null,
        )
    }
    fun save(l: QiblaLocation) {
        prefs.edit().putFloat("lat", l.lat.toFloat()).putFloat("lng", l.lng.toFloat())
            .putString("label", l.label).putBoolean("gps", l.fromGps).apply()
    }
}

/**
 * One-shot location: returns the best last-known fix at once, then the first fresh fix.
 * Uses only Android's LocationManager (no Google Play services needed).
 */
class LocationFinder(context: Context) {
    private val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val listeners = mutableListOf<LocationListener>()

    fun isEnabled(): Boolean = try {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    } catch (e: Exception) {
        false
    }

    /** Caller must hold a location permission. [onFix] may be called more than once (better fixes). */
    @SuppressLint("MissingPermission")
    fun start(onFix: (Location) -> Unit) {
        stop()
        try {
            val last = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
            if (last != null) onFix(last)
            for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
                if (!runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)) continue
                val l = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        onFix(location)
                        // GPS fix good enough -> stop listening to save battery
                        if (location.hasAccuracy() && location.accuracy < 100f) stop()
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                listeners += l
                lm.requestLocationUpdates(provider, 1000L, 0f, l, Looper.getMainLooper())
            }
        } catch (e: SecurityException) {
            // permission revoked: nothing to do
        }
    }

    fun stop() {
        listeners.forEach { runCatching { lm.removeUpdates(it) } }
        listeners.clear()
    }
}

/** Compass reading. [heading] is degrees from MAGNETIC north; add declination for true north. */
data class CompassReading(
    val heading: Float,
    /** SensorManager.SENSOR_STATUS_* of the magnetometer / rotation vector. */
    val accuracy: Int,
    /** True when the phone is not lying roughly flat. */
    val tilted: Boolean,
)

/**
 * Compass using the fused rotation-vector sensor (most accurate), or accelerometer +
 * magnetometer as a fallback. Smooths the heading on the unit circle so it doesn't jump at 0/360.
 */
class Compass(private val context: Context, private val onReading: (CompassReading) -> Unit) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accel: Sensor? = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val mag: Sensor? = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val available: Boolean get() = rotationSensor != null || (accel != null && mag != null)

    private val rot = FloatArray(9)
    private val remapped = FloatArray(9)
    private val orientation = FloatArray(3)
    private var gravity: FloatArray? = null
    private var geomag: FloatArray? = null
    private var smoothSin = 0.0
    private var smoothCos = 1.0
    private var hasValue = false
    private var accuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    fun start() {
        if (rotationSensor != null) {
            sm.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            accel?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        }
        // magnetometer is always registered: needed for the fallback and for calibration status
        mag?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() = sm.unregisterListener(this)

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            this.accuracy = accuracy
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rot, event.values)
                publish()
            }
            Sensor.TYPE_ACCELEROMETER -> gravity = event.values.clone()
            Sensor.TYPE_MAGNETIC_FIELD -> {
                if (event.accuracy != accuracy) accuracy = event.accuracy
                if (rotationSensor == null) {
                    geomag = event.values.clone()
                    val g = gravity ?: return
                    val m = geomag ?: return
                    if (SensorManager.getRotationMatrix(rot, null, g, m)) publish()
                }
            }
        }
    }

    private fun publish() {
        val (ax, ay) = when (displayRotation()) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rot, ax, ay, remapped)
        SensorManager.getOrientation(remapped, orientation)
        val az = orientation[0].toDouble()
        val pitch = Math.toDegrees(orientation[1].toDouble())
        val roll = Math.toDegrees(orientation[2].toDouble())
        // low-pass filter on the unit circle
        val alpha = if (hasValue) 0.12 else 1.0
        smoothSin += alpha * (sin(az) - smoothSin)
        smoothCos += alpha * (cos(az) - smoothCos)
        hasValue = true
        val heading = ((Math.toDegrees(atan2(smoothSin, smoothCos)) + 360.0) % 360.0).toFloat()
        onReading(CompassReading(heading, accuracy, abs(pitch) > 30 || abs(roll) > 30))
    }

    @Suppress("DEPRECATION")
    private fun displayRotation(): Int = try {
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    } catch (e: Exception) {
        Surface.ROTATION_0
    }

    companion object {
        /** Magnetic declination (degrees, east positive) at a place, from the World Magnetic Model. */
        fun declination(lat: Double, lng: Double): Float =
            GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
    }
}
