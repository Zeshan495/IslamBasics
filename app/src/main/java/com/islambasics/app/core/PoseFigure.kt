package com.islambasics.app.core

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** All pose names that content may use. */
object Poses {
    const val STAND = "stand"
    const val TAKBEER = "takbeer"
    const val QIYAM = "qiyam"
    const val RUKU = "ruku"
    const val QAUMA = "qauma"
    const val SAJDAH = "sajdah"
    const val JALSA = "jalsa"
    const val TASHAHHUD = "tashahhud"
    const val SALAM_RIGHT = "salam_right"
    const val SALAM_LEFT = "salam_left"
    const val SALAM_RIGHT_STAND = "salam_right_stand"
    const val SALAM_LEFT_STAND = "salam_left_stand"
    const val DUA = "dua"
    const val NIYYAH = "niyyah"
    const val WASH_HANDS = "wash_hands"
    const val RINSE_MOUTH = "rinse_mouth"
    const val RINSE_NOSE = "rinse_nose"
    const val WASH_FACE = "wash_face"
    const val WASH_ARMS = "wash_arms"
    const val MASAH_HEAD = "masah_head"
    const val WASH_FEET = "wash_feet"
    const val POUR_WATER = "pour_water"
    const val MAYYIT = "mayyit"
    const val MAYYIT_WASH = "mayyit_wash"
    const val IHRAM = "ihram"
    const val ARAFAT_DUA = "arafat_dua"
    const val RAMI = "rami"
    const val TAWAF = "tawaf"
    const val SAI = "sai"
    const val SEHRI = "sehri"
    const val IFTAR = "iftar"
    const val NONE = "none"

    val ALL = listOf(
        STAND, TAKBEER, QIYAM, RUKU, QAUMA, SAJDAH, JALSA, TASHAHHUD, SALAM_RIGHT, SALAM_LEFT,
        SALAM_RIGHT_STAND, SALAM_LEFT_STAND, DUA, NIYYAH, WASH_HANDS, RINSE_MOUTH, RINSE_NOSE, WASH_FACE, WASH_ARMS, MASAH_HEAD,
        WASH_FEET, POUR_WATER, MAYYIT, MAYYIT_WASH, IHRAM, ARAFAT_DUA, RAMI, TAWAF, SAI, SEHRI, IFTAR, NONE,
    )

    /** The deceased lying on the washing plank (ghusl-e-mayyit). */
    val LYING = setOf(MAYYIT, MAYYIT_WASH)

    /** Whole-scene animations (no figure skeleton). */
    val SCENES = setOf(TAWAF, SAI, SEHRI, IFTAR)

    /** Pilgrim in ihram: white sheets, head uncovered. */
    val PILGRIM = setOf(IHRAM, ARAFAT_DUA, RAMI)

    /** Prayer postures are drawn on a prayer mat facing the Qibla. */
    val PRAYER = setOf(STAND, TAKBEER, QIYAM, RUKU, QAUMA, SAJDAH, JALSA, TASHAHHUD, SALAM_RIGHT, SALAM_LEFT, SALAM_RIGHT_STAND, SALAM_LEFT_STAND, DUA, NIYYAH)

    fun labelUr(pose: String): String = when (pose) {
        STAND -> "کھڑے ہونا"
        TAKBEER -> "تکبیر"
        QIYAM -> "قیام"
        RUKU -> "رکوع"
        QAUMA -> "قومہ"
        SAJDAH -> "سجدہ"
        JALSA -> "جلسہ"
        TASHAHHUD -> "تشہد"
        SALAM_RIGHT, SALAM_RIGHT_STAND -> "دائیں سلام"
        SALAM_LEFT, SALAM_LEFT_STAND -> "بائیں سلام"
        DUA -> "دعا"
        NIYYAH -> "نیت"
        WASH_HANDS -> "ہاتھ دھونا"
        RINSE_MOUTH -> "کلی"
        RINSE_NOSE -> "ناک میں پانی"
        WASH_FACE -> "چہرہ دھونا"
        WASH_ARMS -> "بازو دھونا"
        MASAH_HEAD -> "مسح"
        WASH_FEET -> "پاؤں دھونا"
        POUR_WATER -> "پورے جسم پر پانی"
        MAYYIT -> "میت"
        MAYYIT_WASH -> "میت کو غسل"
        IHRAM -> "احرام"
        ARAFAT_DUA -> "دعا"
        RAMI -> "رمی"
        TAWAF -> "طواف"
        SAI -> "سعی"
        SEHRI -> "سحری"
        IFTAR -> "افطار"
        else -> ""
    }
}

/**
 * Side-view skeleton, figure faces RIGHT (towards the Qibla).
 * Coordinates are normalised 0..1 inside a square; ground is y = 0.92.
 * "n" = near limb (drawn in front), "f" = far limb (drawn behind, lighter).
 */
private data class Skeleton(
    val head: Offset,
    val neck: Offset,
    val hip: Offset,
    val elbowN: Offset, val handN: Offset,
    val elbowF: Offset, val handF: Offset,
    val kneeN: Offset, val footN: Offset, val toeN: Offset,
    val kneeF: Offset, val footF: Offset, val toeF: Offset,
)

private fun o(x: Float, y: Float) = Offset(x, y)
private val FAR = Offset(-0.025f, 0f)

private fun sk(
    head: Offset, neck: Offset, hip: Offset,
    elbow: Offset, hand: Offset,
    knee: Offset, foot: Offset, toe: Offset,
    elbowF: Offset = elbow + FAR, handF: Offset = hand + FAR,
    kneeF: Offset = knee + FAR, footF: Offset = foot + FAR, toeF: Offset = toe + FAR,
) = Skeleton(head, neck, hip, elbow, hand, elbowF, handF, knee, foot, toe, kneeF, footF, toeF)

// Standing legs
private val S_HEAD = o(0.50f, 0.14f)
private val S_NECK = o(0.50f, 0.23f)
private val S_HIP = o(0.50f, 0.53f)
private val S_KNEE = o(0.505f, 0.725f)
private val S_FOOT = o(0.50f, 0.915f)
private val S_TOE = o(0.565f, 0.92f)

// Sitting (jalsa / tashahhud), sitting on left foot, right foot upright
private val J_HEAD = o(0.44f, 0.38f)
private val J_NECK = o(0.44f, 0.47f)
private val J_HIP = o(0.42f, 0.80f)
private val J_KNEE = o(0.64f, 0.885f)
private val J_FOOT = o(0.40f, 0.905f)
private val J_TOE = o(0.33f, 0.92f)

private fun skeletonFor(pose: String): Skeleton = when (pose) {
    Poses.TAKBEER -> sk(S_HEAD, S_NECK, S_HIP, o(0.565f, 0.30f), o(0.56f, 0.135f), S_KNEE, S_FOOT, S_TOE)
    Poses.QIYAM, Poses.NIYYAH -> sk(S_HEAD, S_NECK, S_HIP, o(0.515f, 0.405f), o(0.59f, 0.425f), S_KNEE, S_FOOT, S_TOE)
    Poses.RUKU -> sk(
        head = o(0.765f, 0.495f), neck = o(0.69f, 0.505f), hip = o(0.43f, 0.52f),
        elbow = o(0.62f, 0.62f), hand = o(0.505f, 0.70f),
        knee = o(0.45f, 0.72f), foot = o(0.44f, 0.915f), toe = o(0.505f, 0.92f),
    )
    Poses.SAJDAH -> sk(
        head = o(0.70f, 0.862f), neck = o(0.625f, 0.80f), hip = o(0.40f, 0.66f),
        elbow = o(0.575f, 0.835f), hand = o(0.665f, 0.915f),
        knee = o(0.43f, 0.895f), foot = o(0.25f, 0.87f), toe = o(0.29f, 0.92f),
    )
    Poses.JALSA, Poses.SALAM_RIGHT, Poses.SALAM_LEFT ->
        sk(J_HEAD, J_NECK, J_HIP, o(0.49f, 0.67f), o(0.59f, 0.835f), J_KNEE, J_FOOT, J_TOE)
    Poses.TASHAHHUD ->
        sk(J_HEAD, J_NECK, J_HIP, o(0.49f, 0.665f), o(0.585f, 0.81f), J_KNEE, J_FOOT, J_TOE,
            handF = o(0.565f, 0.835f))
    Poses.DUA -> sk(J_HEAD, J_NECK, J_HIP, o(0.53f, 0.66f), o(0.62f, 0.555f), J_KNEE, J_FOOT, J_TOE)
    Poses.WASH_HANDS -> sk(S_HEAD, S_NECK, S_HIP, o(0.56f, 0.40f), o(0.65f, 0.45f), S_KNEE, S_FOOT, S_TOE)
    Poses.RINSE_MOUTH -> sk(S_HEAD, S_NECK, S_HIP, o(0.60f, 0.33f), o(0.56f, 0.17f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.49f, 0.38f), handF = o(0.49f, 0.53f))
    Poses.RINSE_NOSE -> sk(S_HEAD, S_NECK, S_HIP, o(0.60f, 0.31f), o(0.565f, 0.14f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.49f, 0.38f), handF = o(0.49f, 0.53f))
    Poses.WASH_FACE -> sk(S_HEAD, S_NECK, S_HIP, o(0.61f, 0.30f), o(0.57f, 0.13f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.585f, 0.31f), handF = o(0.555f, 0.15f))
    Poses.WASH_ARMS -> sk(S_HEAD, S_NECK, S_HIP, o(0.60f, 0.30f), o(0.62f, 0.30f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.60f, 0.35f), handF = o(0.74f, 0.33f)).let {
        // near hand pours water over the extended far forearm
        it.copy(elbowN = o(0.58f, 0.30f), handN = o(0.66f, 0.27f))
    }
    Poses.MASAH_HEAD -> sk(S_HEAD, S_NECK, S_HIP, o(0.60f, 0.20f), o(0.52f, 0.065f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.58f, 0.21f), handF = o(0.50f, 0.07f))
    Poses.WASH_FEET -> sk(
        head = o(0.60f, 0.33f), neck = o(0.55f, 0.41f), hip = o(0.36f, 0.64f),
        elbow = o(0.60f, 0.60f), hand = o(0.64f, 0.85f),
        knee = o(0.56f, 0.62f), foot = o(0.60f, 0.89f), toe = o(0.67f, 0.90f),
        elbowF = o(0.57f, 0.62f), handF = o(0.58f, 0.86f),
        kneeF = o(0.52f, 0.64f), footF = o(0.50f, 0.915f), toeF = o(0.565f, 0.92f),
    )
    Poses.MAYYIT, Poses.MAYYIT_WASH -> sk(
        head = o(0.20f, 0.655f), neck = o(0.28f, 0.665f), hip = o(0.56f, 0.67f),
        elbow = o(0.40f, 0.675f), hand = o(0.54f, 0.68f),
        knee = o(0.72f, 0.67f), foot = o(0.86f, 0.665f), toe = o(0.87f, 0.62f),
        elbowF = o(0.41f, 0.66f), handF = o(0.55f, 0.66f),
        kneeF = o(0.72f, 0.655f), footF = o(0.855f, 0.65f), toeF = o(0.865f, 0.605f),
    )
    Poses.ARAFAT_DUA -> sk(S_HEAD, S_NECK, S_HIP, o(0.555f, 0.37f), o(0.625f, 0.28f), S_KNEE, S_FOOT, S_TOE)
    Poses.RAMI -> sk(S_HEAD, S_NECK, S_HIP, o(0.585f, 0.25f), o(0.66f, 0.19f), S_KNEE, S_FOOT, S_TOE,
        elbowF = o(0.49f, 0.38f), handF = o(0.49f, 0.53f))
    // stand, qauma, pour_water, ihram, none
    else -> sk(S_HEAD, S_NECK, S_HIP, o(0.505f, 0.38f), o(0.51f, 0.53f), S_KNEE, S_FOOT, S_TOE)
}

/** 0 = standing/sitting figure, 1 = lying deceased, 2 = full scene. Different kinds snap instead of morphing. */
private fun sceneKind(pose: String): Int = when (pose) {
    in Poses.LYING -> 1
    in Poses.SCENES -> 2
    else -> 0
}

private fun lerpSk(a: Skeleton, b: Skeleton, t: Float) = Skeleton(
    lerp(a.head, b.head, t), lerp(a.neck, b.neck, t), lerp(a.hip, b.hip, t),
    lerp(a.elbowN, b.elbowN, t), lerp(a.handN, b.handN, t),
    lerp(a.elbowF, b.elbowF, t), lerp(a.handF, b.handF, t),
    lerp(a.kneeN, b.kneeN, t), lerp(a.footN, b.footN, t), lerp(a.toeN, b.toeN, t),
    lerp(a.kneeF, b.kneeF, t), lerp(a.footF, b.footF, t), lerp(a.toeF, b.toeF, t),
)

/**
 * Animated figure showing a prayer / wudu / ghusl posture.
 * Moves smoothly from the previous pose to the new one, and loops a small
 * motion (water drops, heartbeat for niyyah, hands for masah, etc).
 */
@Composable
fun PoseFigure(
    pose: String,
    modifier: Modifier = Modifier,
    bodyColor: Color = Color(0xFF0F4C3A),
    accentColor: Color = Color(0xFFE9C46A),
    matColor: Color = Color(0xFF2A7A5E),
    waterColor: Color = Color(0xFF4AA3DF),
    backgroundColor: Color = Color(0xFFFBF7EE),
) {
    var from by remember { mutableStateOf(skeletonFor(pose)) }
    var to by remember { mutableStateOf(skeletonFor(pose)) }
    var shownPose by remember { mutableStateOf(pose) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(pose) {
        if (pose != shownPose) {
            if (sceneKind(pose) != sceneKind(shownPose)) {
                // never animate a standing person into the lying deceased
                from = skeletonFor(pose)
                to = from
                shownPose = pose
                progress.snapTo(1f)
            } else {
                from = lerpSk(from, to, progress.value)
                to = skeletonFor(pose)
                shownPose = pose
                progress.snapTo(0f)
                progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            }
        }
    }

    val loop = rememberInfiniteTransition(label = "loop")
    val t by loop.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val slow by loop.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart),
        label = "slow",
    )

    Canvas(modifier) {
        val side = minOf(size.width, size.height)
        val ox = (size.width - side) / 2f
        val oy = (size.height - side) / 2f
        fun p(n: Offset) = Offset(ox + n.x * side, oy + n.y * side)

        if (shownPose == Poses.NONE) {
            drawStar(Offset(size.width / 2, size.height / 2), side * 0.28f, accentColor, t * 360f / 8f)
            return@Canvas
        }
        when (shownPose) {
            Poses.TAWAF -> { drawTawaf(ox, oy, side, slow, bodyColor, accentColor); return@Canvas }
            Poses.SAI -> { drawSai(ox, oy, side, slow, bodyColor, accentColor); return@Canvas }
            Poses.SEHRI -> { drawMealScene(ox, oy, side, t, night = true, gold = accentColor); return@Canvas }
            Poses.IFTAR -> { drawMealScene(ox, oy, side, t, night = false, gold = accentColor); return@Canvas }
        }

        val settled = progress.value >= 0.999f
        var s = lerpSk(from, to, progress.value)

        // ---- small looping motions once the pose has settled ----
        if (settled) {
            val wave = sin(t * 2 * PI).toFloat()
            s = when (shownPose) {
                Poses.TAKBEER -> s.copy(handN = s.handN + Offset(0f, 0.008f * wave), handF = s.handF + Offset(0f, 0.008f * wave))
                Poses.MASAH_HEAD -> {
                    val dx = 0.05f * wave
                    s.copy(handN = s.handN + Offset(-dx, 0f), handF = s.handF + Offset(-dx, 0f),
                        elbowN = s.elbowN + Offset(-dx * 0.5f, 0f), elbowF = s.elbowF + Offset(-dx * 0.5f, 0f))
                }
                Poses.WASH_FACE, Poses.WASH_HANDS -> s.copy(handN = s.handN + Offset(0f, 0.012f * wave))
                Poses.DUA, Poses.QIYAM, Poses.NIYYAH -> s.copy(head = s.head + Offset(0f, 0.003f * wave))
                else -> s
            }
        }

        // ---- scene ----
        val ground = p(o(0f, 0.92f)).y
        if (shownPose in Poses.PRAYER) {
            // prayer mat
            val matL = p(o(0.16f, 0f)).x
            val matR = p(o(0.86f, 0f)).x
            drawRoundRect(matColor, Offset(matL, ground - side * 0.006f), Size(matR - matL, side * 0.03f), CornerRadius(side * 0.01f))
            drawRoundRect(accentColor, Offset(matL + side * 0.01f, ground + side * 0.004f), Size(matR - matL - side * 0.02f, side * 0.01f), CornerRadius(side * 0.005f))
            // Qibla (Ka'bah) marker on the right
            val kb = p(o(0.90f, 0.86f))
            val k = side * 0.06f
            drawRect(Color(0xFF1B1B1B), Offset(kb.x, kb.y - k * 0.2f), Size(k, k))
            drawRect(accentColor, Offset(kb.x, kb.y), Size(k, k * 0.14f))
        } else if (shownPose in Poses.LYING) {
            // washing plank (takhta) on short legs
            val wood = Color(0xFF8D6E63)
            drawLine(bodyColor.copy(alpha = 0.15f), Offset(ox + side * 0.1f, ground), Offset(ox + side * 0.9f, ground), side * 0.01f, StrokeCap.Round)
            drawLine(wood, p(o(0.18f, 0.72f)), p(o(0.18f, 0.92f)), side * 0.022f)
            drawLine(wood, p(o(0.86f, 0.72f)), p(o(0.86f, 0.92f)), side * 0.022f)
            drawRoundRect(wood, p(o(0.12f, 0.705f)), Size(side * 0.80f, side * 0.032f), CornerRadius(side * 0.01f))
        } else {
            drawLine(bodyColor.copy(alpha = 0.15f), Offset(ox + side * 0.1f, ground), Offset(ox + side * 0.9f, ground), side * 0.01f, StrokeCap.Round)
            if (shownPose == Poses.WASH_FEET) {
                // low stool
                val st = p(o(0.28f, 0.66f))
                drawRoundRect(Color(0xFF8D6E63), st, Size(side * 0.18f, side * 0.035f), CornerRadius(side * 0.01f))
                drawLine(Color(0xFF8D6E63), p(o(0.30f, 0.69f)), p(o(0.30f, 0.92f)), side * 0.02f)
                drawLine(Color(0xFF8D6E63), p(o(0.44f, 0.69f)), p(o(0.44f, 0.92f)), side * 0.02f)
            }
        }

        val limb = side * 0.045f
        val far = bodyColor.copy(alpha = 0.45f)

        // far limbs
        drawPolyline(listOf(p(s.hip), p(s.kneeF), p(s.footF), p(s.toeF)), far, limb)
        drawPolyline(listOf(p(s.neck + o(0f, 0.03f)), p(s.elbowF), p(s.handF)), far, limb)
        // torso + head
        drawLine(bodyColor, p(s.neck), p(s.hip), side * 0.075f, StrokeCap.Round)
        drawLine(bodyColor, p(s.neck), p(s.head), side * 0.04f, StrokeCap.Round)
        val headC = p(s.head)
        val headR = side * 0.058f
        drawCircle(bodyColor, headR, headC)
        val up = normalize(s.head - s.neck)
        if (shownPose !in Poses.LYING && shownPose !in Poses.PILGRIM) {
            // cap (topi)
            val capC = headC + up * (headR * 0.35f)
            drawArcCap(capC, headR * 0.98f, up, Color.White.copy(alpha = 0.92f))
            // face direction
            drawFace(shownPose, headC, headR, up, backgroundColor)
        } else if (shownPose in Poses.PILGRIM) {
            drawFace(shownPose, headC, headR, up, backgroundColor)
        }
        if (shownPose in Poses.PILGRIM) {
            // ihram: lower sheet (izar) and upper sheet (rida)
            val white = Color.White
            val edge = bodyColor.copy(alpha = 0.25f)
            val izarTl = p(o(0.445f, 0.50f))
            val izarSz = Size(side * 0.12f, side * 0.27f)
            drawRoundRect(white, izarTl, izarSz, CornerRadius(side * 0.02f))
            drawRoundRect(edge, izarTl, izarSz, CornerRadius(side * 0.02f), style = Stroke(width = side * 0.004f))
            val rida = Path().apply {
                moveTo(p(o(0.47f, 0.24f)).x, p(o(0.47f, 0.24f)).y)
                lineTo(p(o(0.545f, 0.27f)).x, p(o(0.545f, 0.27f)).y)
                lineTo(p(o(0.55f, 0.52f)).x, p(o(0.55f, 0.52f)).y)
                lineTo(p(o(0.455f, 0.52f)).x, p(o(0.455f, 0.52f)).y)
                close()
            }
            drawPath(rida, white)
            drawPath(rida, edge, style = Stroke(width = side * 0.004f))
        }

        // near limbs
        drawPolyline(listOf(p(s.hip), p(s.kneeN), p(s.footN), p(s.toeN)), bodyColor, limb)
        drawPolyline(listOf(p(s.neck + o(0f, 0.03f)), p(s.elbowN), p(s.handN)), bodyColor, limb)

        if (shownPose == Poses.RAMI) {
            // the jamarah wall and a pebble flying towards it
            val wallTl = p(o(0.80f, 0.22f))
            drawRoundRect(Color(0xFF9E9E9E), wallTl, Size(side * 0.08f, side * 0.70f), CornerRadius(side * 0.01f))
            drawRoundRect(Color(0xFFBDBDBD), p(o(0.74f, 0.86f)), Size(side * 0.20f, side * 0.06f), CornerRadius(side * 0.015f))
            if (settled) {
                val h = s.handN
                val k = t
                val x = h.x + (0.79f - h.x) * k
                val y = h.y + (0.45f - h.y) * k - 0.12f * 4f * k * (1f - k)
                drawCircle(Color(0xFF6D4C41), side * 0.012f, p(o(x, y)))
            }
        }

        if (shownPose in Poses.LYING) {
            // satr cover: navel to below the knees
            val tl = p(o(0.47f, 0.622f))
            val sz = Size(side * 0.31f, side * 0.088f)
            drawRoundRect(Color.White, tl, sz, CornerRadius(side * 0.02f))
            drawRoundRect(bodyColor.copy(alpha = 0.25f), tl, sz, CornerRadius(side * 0.02f), style = Stroke(width = side * 0.005f))
        }

        if (settled && shownPose == Poses.TASHAHHUD) {
            // raised index finger
            val h = p(s.handN)
            drawLine(accentColor, h, h + Offset(side * 0.045f, -side * 0.04f), side * 0.014f, StrokeCap.Round)
        }

        if (!settled) return@Canvas

        // ---- effects ----
        when (shownPose) {
            Poses.NIYYAH -> {
                val c = p(o(0.535f, 0.32f))
                val scale = 1f + 0.18f * sin(t * 2 * PI).toFloat()
                drawHeart(c, side * 0.05f * scale, Color(0xFFE76F51))
            }
            Poses.SALAM_RIGHT, Poses.SALAM_LEFT, Poses.SALAM_RIGHT_STAND, Poses.SALAM_LEFT_STAND -> {
                val c = headC + Offset(0f, -headR * 2.2f)
                val right = shownPose == Poses.SALAM_RIGHT || shownPose == Poses.SALAM_RIGHT_STAND
                drawTurnArrow(c, side * 0.07f, accentColor, right = right, t = t)
            }
            Poses.WASH_HANDS -> drawDrops(p(s.handN) + Offset(0f, -side * 0.16f), side, t, waterColor, 3, side * 0.15f)
            Poses.RINSE_MOUTH, Poses.RINSE_NOSE -> drawDrops(p(s.handN) + Offset(side * 0.01f, side * 0.02f), side, t, waterColor, 2, side * 0.08f)
            Poses.WASH_FACE -> drawDrops(headC + Offset(headR, 0f), side, t, waterColor, 3, side * 0.12f)
            Poses.WASH_ARMS -> drawDrops(p(s.handN) + Offset(side * 0.02f, 0f), side, t, waterColor, 3, side * 0.06f)
            Poses.MASAH_HEAD -> drawSparkle(headC + Offset(0f, -headR * 1.4f), side * 0.03f, waterColor, t)
            Poses.WASH_FEET -> drawDrops(p(s.toeN) + Offset(0f, -side * 0.12f), side, t, waterColor, 3, side * 0.1f)
            Poses.MAYYIT_WASH -> {
                for (i in 0 until 8) {
                    val x = ox + side * (0.20f + i * 0.085f)
                    drawDrops(Offset(x, oy + side * 0.28f), side, (t + i * 0.173f) % 1f, waterColor, 1, side * 0.34f)
                }
            }
            Poses.POUR_WATER -> {
                for (i in 0 until 7) {
                    val x = ox + side * (0.34f + i * 0.05f)
                    drawDrops(Offset(x, oy + side * 0.02f), side, (t + i * 0.137f) % 1f, waterColor, 1, side * 0.85f)
                }
            }
        }
    }
}

// ---------- drawing helpers ----------

private fun normalize(v: Offset): Offset {
    val len = sqrt(v.x * v.x + v.y * v.y)
    return if (len < 1e-5f) Offset(0f, -1f) else Offset(v.x / len, v.y / len)
}

private fun DrawScope.drawPolyline(points: List<Offset>, color: Color, width: Float) {
    for (i in 0 until points.size - 1) drawLine(color, points[i], points[i + 1], width, StrokeCap.Round)
}

private fun DrawScope.drawArcCap(center: Offset, r: Float, up: Offset, color: Color) {
    // half-disc on top of the head, oriented along "up"
    val angle = (kotlin.math.atan2(up.y, up.x) * 180 / PI).toFloat()
    rotate(angle + 90f, center) {
        drawArc(color, 180f, 180f, true, Offset(center.x - r, center.y - r * 0.7f), Size(2 * r, 1.4f * r))
    }
}

private fun DrawScope.drawFace(pose: String, c: Offset, r: Float, up: Offset, eyeColor: Color) {
    // forward = up rotated 90° clockwise on screen (figure faces right)
    val fwd = Offset(-up.y, up.x)
    when (pose) {
        Poses.SALAM_RIGHT, Poses.SALAM_RIGHT_STAND -> {
            // turned towards the viewer: both eyes visible
            drawCircle(eyeColor, r * 0.13f, c + Offset(-r * 0.3f, r * 0.12f))
            drawCircle(eyeColor, r * 0.13f, c + Offset(r * 0.3f, r * 0.12f))
        }
        Poses.SALAM_LEFT, Poses.SALAM_LEFT_STAND -> Unit // turned away: back of the head
        else -> drawCircle(eyeColor, r * 0.14f, c + fwd * (r * 0.55f) + up * (r * -0.05f))
    }
}

private fun DrawScope.drawDrops(start: Offset, side: Float, t: Float, color: Color, count: Int, fall: Float) {
    for (i in 0 until count) {
        val phase = (t + i.toFloat() / count) % 1f
        val pos = start + Offset((i - (count - 1) / 2f) * side * 0.022f, phase * fall)
        val alpha = (1f - phase).coerceIn(0f, 1f)
        val r = side * 0.012f
        val path = Path().apply {
            moveTo(pos.x, pos.y - r * 2.2f)
            lineTo(pos.x + r, pos.y)
            lineTo(pos.x - r, pos.y)
            close()
        }
        drawPath(path, color.copy(alpha = alpha))
        drawCircle(color.copy(alpha = alpha), r, pos)
    }
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color, t: Float) {
    val a = (sin(t * 2 * PI).toFloat() + 1f) / 2f
    for (k in 0 until 4) {
        val ang = k * PI / 2 + t * PI
        val d = Offset(cos(ang).toFloat(), sin(ang).toFloat()) * r
        drawLine(color.copy(alpha = 0.3f + 0.7f * a), c, c + d, r * 0.25f, StrokeCap.Round)
    }
}

private fun DrawScope.drawHeart(c: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y + r * 0.9f)
        cubicTo(c.x - r * 1.6f, c.y - r * 0.2f, c.x - r * 0.7f, c.y - r * 1.3f, c.x, c.y - r * 0.45f)
        cubicTo(c.x + r * 0.7f, c.y - r * 1.3f, c.x + r * 1.6f, c.y - r * 0.2f, c.x, c.y + r * 0.9f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawTurnArrow(c: Offset, r: Float, color: Color, right: Boolean, t: Float) {
    val sweep = 120f * (0.4f + 0.6f * t)
    val start = if (right) 200f else 340f
    val sign = if (right) -1f else 1f
    drawArc(color, start, sign * sweep, false, Offset(c.x - r, c.y - r * 0.6f), Size(2 * r, 1.2f * r),
        style = Stroke(width = r * 0.14f, cap = StrokeCap.Round))
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color, rotation: Float) {
    rotate(rotation, c) {
        for (k in 0 until 2) {
            rotate(k * 45f, c) {
                drawRect(color.copy(alpha = 0.85f), Offset(c.x - r * 0.7f, c.y - r * 0.7f), Size(r * 1.4f, r * 1.4f),
                    style = Stroke(width = r * 0.12f))
            }
        }
        drawCircle(color, r * 0.25f, c)
    }
}

// ---------- scenes ----------

/** Top view of the Kaaba with pilgrims walking anticlockwise (Kaaba on their left). */
private fun DrawScope.drawTawaf(ox: Float, oy: Float, side: Float, slow: Float, green: Color, gold: Color) {
    val c = Offset(ox + side / 2, oy + side / 2)
    drawCircle(Color(0xFFF1ECE2), side * 0.46f, c)
    drawCircle(Color(0xFFE6DFCF), side * 0.46f, c, style = Stroke(width = side * 0.006f))
    // path ring
    drawCircle(gold.copy(alpha = 0.35f), side * 0.30f, c, style = Stroke(width = side * 0.004f))
    // Kaaba (slightly rotated cube seen from above)
    rotate(18f, c) {
        val k = side * 0.18f
        drawRect(Color(0xFF1B1B1B), Offset(c.x - k / 2, c.y - k / 2), Size(k, k))
        drawRect(gold, Offset(c.x - k / 2, c.y - k / 2), Size(k, k), style = Stroke(width = side * 0.01f))
        // Black Stone corner
        drawCircle(Color(0xFFE76F51), side * 0.014f, Offset(c.x - k / 2, c.y + k / 2))
    }
    // start line from the Black Stone corner outwards
    val ang0 = (18.0 + 135.0) * PI / 180.0
    val dir = Offset(cos(ang0).toFloat(), sin(ang0).toFloat())
    drawLine(Color(0xFF2E8B57), c + dir * (side * 0.14f), c + dir * (side * 0.45f), side * 0.008f)
    // pilgrims: anticlockwise on screen = angle decreasing
    for (i in 0 until 10) {
        val r = side * (0.24f + (i % 3) * 0.06f)
        val a = ang0 - (slow + i / 10f) * 2 * PI
        val pos = c + Offset(cos(a).toFloat(), sin(a).toFloat()) * r
        drawCircle(if (i == 0) green else Color(0xFF9DB8AD), side * (if (i == 0) 0.026f else 0.018f), pos)
        if (i == 0) drawCircle(Color.White, side * 0.012f, pos)
    }
    // direction arrow
    val arcR = side * 0.39f
    drawArc(green, 200f, -60f, false, Offset(c.x - arcR, c.y - arcR), Size(arcR * 2, arcR * 2),
        style = Stroke(width = side * 0.012f, cap = StrokeCap.Round))
    val tipA = 140.0 * PI / 180.0
    val tip = c + Offset(cos(tipA).toFloat(), sin(tipA).toFloat()) * arcR
    drawCircle(green, side * 0.018f, tip)
}

/** Safa (left) and Marwa (right) with a pilgrim walking between; green lights in the middle. */
private fun DrawScope.drawSai(ox: Float, oy: Float, side: Float, slow: Float, green: Color, gold: Color) {
    fun p(x: Float, y: Float) = Offset(ox + x * side, oy + y * side)
    val floor = 0.80f
    drawRect(Color(0xFFF1ECE2), p(0f, 0.25f), Size(side, side * (floor - 0.25f)))
    drawRect(Color(0xFFE6DFCF), p(0f, floor), Size(side, side * 0.03f))
    // hills
    val rock = Color(0xFFA1887F)
    drawArc(rock, 180f, 180f, true, p(-0.06f, floor - 0.14f), Size(side * 0.26f, side * 0.28f))
    drawArc(rock, 180f, 180f, true, p(0.80f, floor - 0.12f), Size(side * 0.26f, side * 0.24f))
    // green-light zone (men jog here)
    for (x in listOf(0.40f, 0.60f)) {
        drawRect(Color(0xFF43A047), p(x - 0.01f, 0.27f), Size(side * 0.02f, side * 0.08f))
        drawCircle(Color(0xFF66BB6A).copy(alpha = 0.5f), side * 0.03f, p(x, 0.36f))
    }
    drawRect(Color(0xFF43A047).copy(alpha = 0.08f), p(0.40f, 0.36f), Size(side * 0.20f, side * (floor - 0.36f)))
    // walker: Safa -> Marwa -> Safa (one loop = two laps)
    val tri = if (slow < 0.5f) slow * 2f else 2f - slow * 2f
    val x = 0.17f + tri * 0.66f
    val goingRight = slow < 0.5f
    val bob = if (x in 0.40f..0.60f) 0.012f * sin(slow * 80f) else 0f
    val feet = p(x, floor)
    val hip = p(x, floor - 0.14f + bob)
    val neck = p(x + (if (goingRight) 0.01f else -0.01f), floor - 0.30f + bob)
    drawLine(green, feet + Offset(-side * 0.025f, 0f), hip, side * 0.025f, StrokeCap.Round)
    drawLine(green, feet + Offset(side * 0.025f, 0f), hip, side * 0.025f, StrokeCap.Round)
    drawLine(green, hip, neck, side * 0.04f, StrokeCap.Round)
    drawCircle(green, side * 0.035f, neck + Offset(0f, -side * 0.05f))
    // lap counter dots: 7 laps
    val lap = ((slow * 2).toInt() % 2)
    for (i in 0 until 7) {
        drawCircle(if (i <= lap) gold else gold.copy(alpha = 0.3f), side * 0.014f, p(0.29f + i * 0.07f, 0.88f))
    }
}

/** Sehri at night (moon and stars) or iftar at sunset (dates and water). */
private fun DrawScope.drawMealScene(ox: Float, oy: Float, side: Float, t: Float, night: Boolean, gold: Color) {
    fun p(x: Float, y: Float) = Offset(ox + x * side, oy + y * side)
    val sky = if (night) listOf(Color(0xFF0B1E3A), Color(0xFF1C3D6B)) else listOf(Color(0xFFF4A261), Color(0xFFFFE8C2))
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(sky, startY = oy, endY = oy + side * 0.62f), p(0f, 0f), Size(side, side * 0.62f))
    if (night) {
        // crescent
        drawCircle(gold, side * 0.08f, p(0.74f, 0.18f))
        drawCircle(sky[0], side * 0.07f, p(0.77f, 0.16f))
        for (i in 0 until 7) {
            val tw = 0.4f + 0.6f * ((sin((t * 2 * PI) + i).toFloat() + 1f) / 2f)
            drawCircle(Color.White.copy(alpha = tw), side * 0.008f, p(0.1f + i * 0.11f, 0.08f + (i % 3) * 0.09f))
        }
    } else {
        // setting sun
        val sunY = 0.50f + 0.06f * t
        drawCircle(Color(0xFFE76F51), side * 0.10f, p(0.72f, sunY))
        drawRect(Color(0xFFD8B48A), p(0f, 0.55f), Size(side, side * 0.07f))
    }
    // table
    drawRect(Color(0xFF8D6E63), p(0f, 0.62f), Size(side, side * 0.38f))
    drawRect(Color(0xFFA1887F), p(0f, 0.62f), Size(side, side * 0.03f))
    // plate
    drawOval(Color.White, p(0.18f, 0.70f), Size(side * 0.40f, side * 0.13f))
    drawOval(Color(0xFFE0E0E0), p(0.24f, 0.72f), Size(side * 0.28f, side * 0.08f), style = Stroke(width = side * 0.004f))
    if (night) {
        // bread and bowl
        drawOval(Color(0xFFE9C46A), p(0.23f, 0.705f), Size(side * 0.16f, side * 0.07f))
        drawArc(Color(0xFFF1ECE2), 0f, 180f, true, p(0.40f, 0.70f), Size(side * 0.14f, side * 0.10f))
    } else {
        // dates
        for (i in 0 until 4) {
            drawOval(Color(0xFF5D3A1A), p(0.25f + i * 0.07f, 0.735f - (i % 2) * 0.012f), Size(side * 0.06f, side * 0.035f))
        }
    }
    // glass of water
    drawRect(Color(0xFFBBDEFB).copy(alpha = 0.8f), p(0.68f, 0.64f), Size(side * 0.10f, side * 0.17f))
    drawRect(Color(0xFF64B5F6), p(0.68f, 0.70f), Size(side * 0.10f, side * 0.11f))
}
