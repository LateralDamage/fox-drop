package com.foxdrop.app

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The Winterfest opening: the fox is Santa, in a sleigh pulled by a fox in antlers with a red nose. It
 * crosses the moon, flies in close and throws out loot, and then a sandworm in a Santa hat comes up
 * through the snow. The loot nods to the season's superhero and desert-planet crossovers, but every
 * piece is our own drawing: no names, logos or copied artwork, because the app is also on Google Play.
 */
private const val MOON_MS = 1050f
private const val ENTER_MS = 650f
private const val TOSS_AT = MOON_MS + 420f
private const val TOSS_GAP = 290f
private const val FALL_MS = 760f
private const val WORM_AT = 3950f
private const val LEAVE_AT = 3750f
internal const val SANTA_MS = 5800L

private val SkyTop = Color(0xFF0B1140)
private val SkyLow = Color(0xFF3A4FA0)
private val Moon = Color(0xFFFFF3CF)
private val Snow = Color(0xFFF3F8FF)
private val SnowBlue = Color(0xFFC3D8F5)
private val FarSnow = Color(0xFF7F9BD6)
private val Red = Color(0xFFD62839)
private val DarkRed = Color(0xFF9B1B2A)
private val Pine = Color(0xFF1C5B4A)
private val PineDark = Color(0xFF143F3C)
private val Wood = Color(0xFF7A4A28)
private val WoodDark = Color(0xFF5C3519)
private val Steel = Color(0xFFAFB9C9)
private val SteelDark = Color(0xFF6E7A90)
private val Navy = Color(0xFF1E2F66)
private val Bolt = Color(0xFF9BE8FF)
private val Sand = Color(0xFFD9A55B)
private val SandDark = Color(0xFFA87236)
private val Spice = Color(0xFFFF9A2E)
private val OldGold = Color(0xFFC99A1C)
private val Maw = Color(0xFF3A1216)

private enum class Loot { HAMMER, GIFT, SHIELD, FLYER, GLOVE, SPICE }

/** Where each piece comes down, as a fraction of the width. The middle is left clear for the worm. */
private val lootX = listOf(0.12f, 0.30f, 0.89f, 0.71f, 0.22f, 0.79f)

/** The last pieces land on the nearer bank, in front of everything. */
private fun near(i: Int) = i >= 4

/** [t] keeps running through the fade so nothing freezes; [ms] stops at the end. */
internal fun DrawScope.drawSantaOpening(ms: Float, t: Float, tm: TextMeasurer) {
    val w = size.width
    val h = size.height
    val s = minOf(w / 420f, h / 640f)   // a phone is limited by width, an unfolded Fold by height
    val ground = h * 0.76f
    val pi = PI.toFloat()

    drawRect(Brush.verticalGradient(listOf(SkyTop, SkyLow), endY = ground))
    for (i in 0 until 60) {
        val twinkle = 0.45f + 0.55f * abs(sin(t / 500f + i))
        drawCircle(Color.White.copy(alpha = twinkle * 0.9f), (0.6f + rnd(i) * 1.5f) * s, Offset(rnd(i * 3 + 1) * w, rnd(i * 7 + 2) * ground * 0.85f))
    }
    val moon = Offset(w * 0.64f, h * 0.27f)
    for (i in 3 downTo 1) drawCircle(Moon.copy(alpha = 0.07f), (74f + i * 16f) * s, moon)
    drawCircle(Moon, 74f * s, moon)
    for ((x, y, r) in listOf(Triple(-26f, -20f, 14f), Triple(22f, 18f, 18f), Triple(-14f, 34f, 9f), Triple(34f, -28f, 8f)))
        drawCircle(Color(0xFFEBDCAE), r * s, moon + Offset(x * s, y * s))

    hill(ground - 46f * s, 22f, 150f, 0.6f, s, FarSnow)
    for (i in 0 until 9) pine(Offset((i + 0.3f + rnd(i + 40) * 0.5f) / 9f * w, ground - (28f - rnd(i) * 10f) * s), (0.55f + rnd(i + 9) * 0.35f) * s)
    cabin(Offset(w * 0.5f, ground - 22f * s), s * 0.9f, t)
    hill(ground, 7f, 120f, 2f, s, Snow)

    // Far away at first: tiny, across the moon, leaving a sparkling trail.
    if (ms < MOON_MS) {
        val k = ms / MOON_MS
        fun at(k: Float) = Offset(-0.2f * w + k * 1.45f * w, moon.y + 30f * s - sin(k * pi) * 46f * s)
        trail(k, 0.018f, s * 0.6f) { at(it) }
        val c = at(k)
        translate(c.x, c.y) { rotate(-10f + k * 20f, pivot = Offset.Zero) { sleigh(s * 0.3f, t, 0f) } }
    }

    val m = ms - MOON_MS
    val fly = s * 0.72f
    fun sleighAt(at: Float): Offset {
        val enter = (at / ENTER_MS).coerceIn(0f, 1f)
        val ease = 1f - (1f - enter) * (1f - enter) * (1f - enter)
        val leave = ((at + MOON_MS - LEAVE_AT) / 900f).coerceIn(0f, 1.4f)
        val x = -330f * fly + ease * (w * 0.5f + 245f * fly) + sin(at / 700f) * 10f * s + leave * leave * (w * 0.75f + 260f * s)
        return Offset(x, h * 0.36f + sin(at / 330f) * 8f * s - leave * leave * 150f * s)
    }

    // The loot, thrown over the side one piece at a time; it spins down and sticks in the snow.
    fun tossed(front: Boolean) = Loot.entries.forEachIndexed { i, kind ->
        if (near(i) != front) return@forEachIndexed
        val since = ms - (TOSS_AT + i * TOSS_GAP)
        if (since < 0f) return@forEachIndexed
        val from = sleighAt(TOSS_AT + i * TOSS_GAP - MOON_MS) + Offset(-20f * fly, -30f * fly)
        val land = Offset(lootX[i] * w, ground + (if (front) 112f else 20f + (i % 2) * 14f) * s)
        val k = (since / FALL_MS).coerceIn(0f, 1f)
        if (k < 1f) {
            val x = from.x + (land.x - from.x) * k
            val y = from.y + (land.y - from.y) * (k * k * 1.35f - k * 0.35f)
            for (g in 1..4) drawCircle(
                Color.White.copy(alpha = 0.4f - g * 0.08f), (5f - g * 0.7f) * s,
                Offset(x - (land.x - from.x) * 0.035f * g, y - g * 17f * s),
            )
            translate(x, y) { rotate(if (kind == Loot.FLYER) sin(since / 90f) * 14f else k * 360f, pivot = Offset.Zero) { loot(kind, s, t) } }
        } else {
            val after = since - FALL_MS
            val squash = (1f - after / 160f).coerceAtLeast(0f)
            if (kind == Loot.HAMMER && after < 420f) lightning(land, s, (after / 60f).toInt(), 1f - after / 420f)
            translate(land.x, land.y - 14f * s) {
                rotate(restAngle(kind), pivot = Offset.Zero) {
                    scale(1f + squash * 0.2f, 1f - squash * 0.2f, pivot = Offset(0f, 18f * s)) { loot(kind, s, t) }
                }
            }
            // A little drift over its foot, and the puff it threw up.
            drawOval(if (front) SnowBlue else Snow, Offset(land.x - 26f * s, land.y + 4f * s), Size(52f * s, 16f * s))
            val p = after / 380f
            if (p < 1f) for (j in 0 until 8) {
                val a = pi * (j + 0.5f) / 8f
                drawCircle(Color.White.copy(alpha = 1f - p), (7f - p * 4f) * s, land + Offset(cos(a) * 44f * p * s, -sin(a) * 34f * p * s + p * p * 18f * s))
            }
        }
    }

    tossed(front = false)
    if (ms > WORM_AT - 350f) worm(Offset(w * 0.5f, ground + 26f * s), s, ms - WORM_AT, t)
    hill(ground + 62f * s, 8f, 160f, 4f, s, SnowBlue)
    tossed(front = true)

    if (m > 0f) {
        trail(m, 34f, s) { sleighAt(it) + Offset(-95f * fly, 40f * fly) }
        val c = sleighAt(m)
        val tossing = ms > TOSS_AT && ms < TOSS_AT + Loot.entries.size * TOSS_GAP
        val toss = if (tossing) sin((ms - TOSS_AT).mod(TOSS_GAP) / TOSS_GAP * pi) else 0f
        val climb = if (ms > LEAVE_AT) -14f * ((ms - LEAVE_AT) / 500f).coerceAtMost(1f) else 0f
        translate(c.x, c.y) { rotate(sin(m / 330f + 1.4f) * 3f + climb, pivot = Offset.Zero) { sleigh(fly, t, toss) } }
    }

    for (i in 0 until 70) {
        val near = 0.5f + rnd(i * 5)
        val y = (rnd(i * 11) * h + t * 0.055f * near * s) % h
        val x = (rnd(i * 13) * w + sin(t / 800f + i) * 14f * s).mod(w)
        drawCircle(Color.White.copy(alpha = 0.5f + 0.3f * near.coerceAtMost(1f)), 1.9f * near * s, Offset(x, y))
    }

    val ho = ms - MOON_MS - 500f
    if (ho > 0f && ho < 2100f) listOf("HO", "HO", "HO!").forEachIndexed { i, word ->
        val k = (ho - i * 260f) / 170f
        if (k > 0f) sfx(
            tm, word, Offset(w * (0.24f + i * 0.26f), h * (0.17f - (i % 2) * 0.035f)), 44f * s, -8f + i * 6f,
            pop(k.coerceAtMost(1f)), Red, Color.White, alpha = ((2100f - ho) / 250f).coerceIn(0f, 1f),
        )
    }
    val title = ms - WORM_AT - 350f
    if (title > 0f) {
        sfx(tm, "FOX DROP!", Offset(w * 0.5f, h * 0.15f), 58f * s, -5f, pop((title / 230f).coerceAtMost(1f)), Orange, Ink, halo = true)
        if (title > 260f) sfx(tm, "Happy Winterfest!", Offset(w * 0.5f, h * 0.15f + 60f * s), 27f * s, -5f, pop(((title - 260f) / 200f).coerceAtMost(1f)), Color.White, Red)
    }
}

private fun restAngle(kind: Loot) = when (kind) {
    Loot.HAMMER -> 162f   // head down, handle in the air
    Loot.SHIELD -> 12f
    Loot.FLYER -> -8f
    Loot.GLOVE -> 8f
    else -> -5f
}

private fun DrawScope.hill(y: Float, amp: Float, wave: Float, phase: Float, s: Float, color: Color) {
    val path = Path().apply {
        moveTo(0f, size.height)
        var x = 0f
        while (x <= size.width + 8f) { lineTo(x, y + sin(x / (wave * s) + phase) * amp * s); x += 8f }
        lineTo(size.width + 8f, size.height)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.pine(c: Offset, s: Float) = translate(c.x, c.y) {
    drawLine(Wood, Offset(0f, 0f), Offset(0f, 18f * s), 8f * s)
    for (i in 0..2) {
        val half = 34f - i * 8f
        val y = -i * 24f
        drawPath(shape(s, y, -half, 4f, 0f, -36f, half, 4f), if (i % 2 == 0) Pine else PineDark)
        drawPath(shape(s, y, -half * 0.42f, -17f, 0f, -36f, half * 0.42f, -17f, half * 0.12f, -11f, -half * 0.14f, -13f), Snow)
    }
}

/** A log cabin with lit windows and a string of lights. */
private fun DrawScope.cabin(c: Offset, s: Float, t: Float) = translate(c.x, c.y) {
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    drawRect(Wood, p(-48f, -44f), Size(96f * s, 54f * s))
    for (y in listOf(-30f, -16f, -2f)) drawLine(WoodDark, p(-48f, y), p(48f, y), 2f * s)
    drawRect(WoodDark, p(26f, -92f), Size(14f * s, 34f * s))
    drawPath(shape(s, 0f, -62f, -40f, 0f, -88f, 62f, -40f), Color(0xFF8E2F2A))
    drawPath(shape(s, 0f, -62f, -40f, 0f, -88f, 62f, -40f, 52f, -42f, 0f, -76f, -52f, -42f), Snow)
    for (x in listOf(-34f, 14f)) drawRect(Color(0xFFFFD873), p(x, -28f), Size(20f * s, 18f * s))
    drawRect(DarkRed, p(-9f, -26f), Size(18f * s, 36f * s))
    for (i in 0..8) {
        val on = ((t / 220f).toInt() + i) % 3 != 0
        drawCircle(listOf(Red, Gold, Bolt)[i % 3].copy(alpha = if (on) 1f else 0.35f), 3f * s, p(-48f + i * 12f, -37f + (i % 2) * 4f))
    }
    for (i in 0..3) {
        val k = ((t / 1800f) + i / 4f) % 1f
        drawCircle(Color.White.copy(alpha = 0.35f * (1f - k)), (5f + k * 9f) * s, p(33f + sin(k * 5f) * 7f, -96f - k * 46f))
    }
}

/** Stars left hanging where [at] has just been, stepping back by [gap] from [now]. */
private fun DrawScope.trail(now: Float, gap: Float, s: Float, at: (Float) -> Offset) {
    for (i in 1..14) {
        if (now - i * gap < 0f) break
        val c = at(now - i * gap) + Offset((rnd(i * 3) - 0.5f) * 10f * s, (rnd(i * 5) * 8f + i * 1.5f) * s)
        star(c, (7f - i * 0.4f) * s, if (i % 3 == 0) Color.White else Gold, 1f - i / 15f)
    }
}

private fun DrawScope.star(c: Offset, r: Float, color: Color, alpha: Float) {
    val q = r * 0.25f
    val path = Path().apply {
        moveTo(c.x, c.y - r); lineTo(c.x + q, c.y - q); lineTo(c.x + r, c.y); lineTo(c.x + q, c.y + q)
        lineTo(c.x, c.y + r); lineTo(c.x - q, c.y + q); lineTo(c.x - r, c.y); lineTo(c.x - q, c.y - q); close()
    }
    drawPath(path, color.copy(alpha = alpha))
}

/** Sleigh, Santa fox and the antlered fox out front, centred on the Santa fox. [toss] 0..1 swings his arm. */
private fun DrawScope.sleigh(s: Float, t: Float, toss: Float) {
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    // The fox in front, galloping on air.
    val leadY = -6f + sin(t / 140f) * 4f
    translate(235f * s, leadY * s) {
        for ((x, lean) in listOf(42f to -10f, 54f to 4f)) {
            drawLine(Wood, p(x, -42f), p(x + lean, -88f), 4.5f * s, StrokeCap.Round)
            drawLine(Wood, p(x + lean * 0.45f, -62f), p(x + lean * 0.45f + 14f, -76f), 4f * s, StrokeCap.Round)
            drawLine(Wood, p(x + lean * 0.7f, -74f), p(x + lean * 0.7f - 11f, -86f), 4f * s, StrokeCap.Round)
        }
        drawFox(s, t / 70f)
        drawLine(Red, p(33f, -24f), p(38f, 6f), 8f * s, StrokeCap.Round)
        drawCircle(Gold, 5f * s, p(39f, 9f))
        drawCircle(Color(0xFFFF3B3B).copy(alpha = 0.28f + 0.12f * sin(t / 120f)), 15f * s, p(88f, -14f))
        drawCircle(Color(0xFFFF3B3B), 6f * s, p(88f, -14f))
        drawCircle(Color.White, 1.7f * s, p(86.5f, -16f))
    }

    translate(0f, -20f * s) {
        drawFox(s, 0f, swingAmp = 0f)
        santaSuit(s, t)
    }

    // The sack behind him, with presents poking out.
    rotate(-14f, pivot = p(-74f, -66f)) { gift(p(-74f, -66f), s * 0.55f, Pine, Gold) }
    gift(p(-50f, -62f), s * 0.5f, Navy, Color.White)
    drawOval(Color(0xFF8A5A34), p(-100f, -58f), Size(66f * s, 74f * s))
    drawOval(Color(0xFF6E4425), p(-92f, -62f), Size(50f * s, 16f * s))

    val body = Path().apply {
        moveTo(-112f * s, -36f * s)
        cubicTo(-104f * s, 10f * s, -104f * s, 44f * s, -70f * s, 46f * s)
        lineTo(58f * s, 46f * s)
        cubicTo(104f * s, 44f * s, 112f * s, 6f * s, 94f * s, -18f * s)
        cubicTo(92f * s, 4f * s, 78f * s, 6f * s, 50f * s, 4f * s)
        lineTo(-40f * s, 4f * s)
        cubicTo(-76f * s, 2f * s, -84f * s, -20f * s, -86f * s, -38f * s)
        close()
    }
    drawPath(body, Red)
    drawPath(body, Gold, style = Stroke(4f * s, join = StrokeJoin.Round))
    val swirl = Path().apply {
        moveTo(-72f * s, 26f * s)
        cubicTo(-40f * s, 8f * s, -30f * s, 42f * s, 0f, 26f * s)
        cubicTo(26f * s, 10f * s, 40f * s, 40f * s, 72f * s, 22f * s)
    }
    drawPath(swirl, Gold, style = Stroke(3f * s, cap = StrokeCap.Round))
    for (x in listOf(-56f, 42f)) drawLine(Gold, p(x, 46f), p(x + 4f, 64f), 5f * s)
    val runner = Path().apply {
        moveTo(-98f * s, 62f * s)
        lineTo(82f * s, 64f * s)
        cubicTo(116f * s, 64f * s, 130f * s, 38f * s, 112f * s, 28f * s)
    }
    drawPath(runner, Gold, style = Stroke(6f * s, cap = StrokeCap.Round))

    // Reins, then the throwing arm over the top of everything.
    val reins = Path().apply { moveTo(44f * s, -21f * s); quadraticTo(150f * s, 26f * s, 270f * s, (leadY - 2f) * s) }
    drawPath(reins, WoodDark, style = Stroke(3f * s, cap = StrokeCap.Round))
    rotate(-150f * toss, pivot = p(14f, -42f)) {
        drawLine(Red, p(14f, -42f), p(34f, -28f), 12f * s, StrokeCap.Round)
        drawLine(Color.White, p(34f, -28f), p(38f, -25f), 13f * s, StrokeCap.Round)
        drawCircle(Sock, 6.5f * s, p(44f, -21f))
    }
}

/** Coat, belt, beard and hat over a fox drawn by drawFox (head centre 50,-20). */
private fun DrawScope.santaSuit(s: Float, t: Float) {
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    drawOval(Red, p(-40f, -24f), Size(82f * s, 46f * s))
    drawLine(Ink, p(2f, -23f), p(2f, 20f), 8f * s)
    drawRect(Gold, p(-4f, -6f), Size(12f * s, 11f * s), style = Stroke(3f * s))
    for ((x, y, r) in listOf(Triple(34f, -12f, 7f), Triple(36f, -2f, 8f), Triple(38f, 8f, 8f))) drawCircle(Color.White, r * s, p(x, y))
    for ((x, y, r) in listOf(Triple(48f, 2f, 10f), Triple(60f, 6f, 10f), Triple(70f, 0f, 8f), Triple(56f, 14f, 8f), Triple(66f, -5f, 7f))) drawCircle(Color.White, r * s, p(x, y))
    val flap = sin(t / 110f) * 5f
    val hat = Path().apply {
        moveTo(32f * s, -36f * s)
        cubicTo(34f * s, -66f * s, 22f * s, -78f * s, -8f * s, (-72f + flap) * s)
        cubicTo(24f * s, -92f * s, 62f * s, -84f * s, 68f * s, -40f * s)
        close()
    }
    drawPath(hat, Red)
    drawLine(Color.White, p(31f, -36f), p(69f, -39f), 12f * s, StrokeCap.Round)
    drawCircle(Color.White, 8f * s, p(-10f, -70f + flap))
}

private fun DrawScope.gift(c: Offset, s: Float, box: Color, ribbon: Color) = translate(c.x, c.y) {
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    drawRect(box, p(-22f, -16f), Size(44f * s, 36f * s))
    drawRect(ribbon, p(-4f, -16f), Size(8f * s, 36f * s))
    drawRect(box, p(-26f, -24f), Size(52f * s, 11f * s))
    drawRect(ribbon, p(-4f, -24f), Size(8f * s, 11f * s))
    for (x in listOf(-17f, 1f)) drawOval(ribbon, p(x, -35f), Size(16f * s, 12f * s), style = Stroke(4f * s))
}

/** One piece of loot, about 50 units across, centred on 0,0. */
private fun DrawScope.loot(kind: Loot, s: Float, t: Float) {
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    when (kind) {
        Loot.GIFT -> gift(p(0f, 0f), s, Red, Gold)

        Loot.HAMMER -> {
            drawLine(Wood, p(0f, -4f), p(0f, 38f), 8f * s, StrokeCap.Round)
            for (y in listOf(10f, 19f, 28f)) drawLine(Color(0xFF4A2712), p(-4f, y + 3f), p(4f, y), 2f * s)
            drawPath(shape(s, 0f, -30f, -24f, -25f, -29f, 25f, -29f, 30f, -24f, 30f, -5f, 25f, 0f, -25f, 0f, -30f, -5f), Steel)
            for (x in listOf(-20f, 15f)) drawRect(SteelDark, p(x, -29f), Size(5f * s, 29f * s))
            drawPath(shape(s, 0f, 3f, -25f, -8f, -12f, -1f, -12f, -3f, -3f, 8f, -17f, 1f, -17f), Bolt)
        }

        Loot.SHIELD -> {
            // The fox's own shield: orange and cream rings round a paw print.
            for ((r, c) in listOf(28f to Orange, 22f to Cream, 16f to Orange, 11.5f to Navy)) drawCircle(c, r * s, p(0f, 0f))
            drawOval(Color.White, p(-4.5f, -0.5f), Size(9f * s, 7.5f * s))
            for ((x, y) in listOf(-6f to -2.5f, -2.2f to -6f, 2.2f to -6f, 6f to -2.5f)) drawCircle(Color.White, 1.9f * s, p(x, y))
            drawArc(Color.White.copy(alpha = 0.5f), 200f, 60f, false, p(-25f, -25f), Size(50f * s, 50f * s), style = Stroke(3f * s, cap = StrokeCap.Round))
        }

        Loot.GLOVE -> {
            // A gold power glove with glowing gems.
            drawPath(shape(s, 0f, -15f, 6f, 15f, 6f, 20f, 28f, -20f, 28f), Gold)
            drawRoundRect(Gold, p(-18f, -14f), Size(36f * s, 24f * s), CornerRadius(7f * s))
            for (i in 0..3) drawRoundRect(OldGold, p(-18f + i * 9.2f, -28f), Size(8f * s, 18f * s), CornerRadius(4f * s))
            drawLine(OldGold, p(18f, 2f), p(27f, -9f), 9f * s, StrokeCap.Round)
            val glow = 0.35f + 0.25f * sin(t / 130f)
            listOf(Color(0xFF4FC3F7), Color(0xFFB57BFF), Color(0xFFFF5A5A), Color(0xFF4CD18A)).forEachIndexed { i, c ->
                drawCircle(c.copy(alpha = glow), 6f * s, p(-14f + i * 9.2f, -13f))
                drawCircle(c, 3.2f * s, p(-14f + i * 9.2f, -13f))
            }
            drawCircle(Spice.copy(alpha = glow), 10f * s, p(0f, 0f))
            drawCircle(Spice, 5.5f * s, p(0f, 0f))
            drawLine(OldGold, p(-18f, 18f), p(18f, 18f), 3f * s)
        }

        Loot.FLYER -> {
            // A dragonfly-winged desert flyer.
            val beat = sin(t / 28f) * 13f
            for ((x, lean) in listOf(-6f to -16f, 4f to 12f)) for (side in listOf(-1f, 1f))
                drawLine(Color(0xFFE9D9B5).copy(alpha = 0.85f), p(x, -6f), p(x + lean + side * 14f, -32f + side * beat), 5f * s, StrokeCap.Round)
            drawLine(SandDark, p(-12f, 0f), p(-42f, -6f), 5f * s, StrokeCap.Round)
            drawOval(Sand, p(-20f, -11f), Size(48f * s, 22f * s))
            drawArc(Color(0xFF7FD3F0), -80f, 100f, true, p(2f, -10f), Size(25f * s, 18f * s))
            for (x in listOf(-8f, 12f)) drawLine(SandDark, p(x, 9f), p(x - 4f, 19f), 3f * s, StrokeCap.Round)
        }

        Loot.SPICE -> {
            // A jar of glowing desert spice.
            drawCircle(Spice.copy(alpha = 0.2f + 0.1f * sin(t / 160f)), 32f * s, p(0f, 2f))
            drawRoundRect(Color(0xFFBFE6F2).copy(alpha = 0.55f), p(-17f, -16f), Size(34f * s, 38f * s), CornerRadius(8f * s))
            drawPath(shape(s, 0f, -14f, 4f, -4f, -5f, 5f, 1f, 14f, -4f, 14f, 19f, -14f, 19f), Spice)
            drawRect(SandDark, p(-14f, -24f), Size(28f * s, 9f * s))
            for (i in 0..5) {
                val k = (t / 900f + i / 6f) % 1f
                drawCircle(Spice.copy(alpha = 1f - k), 1.8f * s, p(-12f + i * 5f + sin(k * 6f + i) * 4f, -22f - k * 24f))
            }
        }
    }
}

private fun DrawScope.lightning(c: Offset, s: Float, seed: Int, alpha: Float) {
    val bolt = Path().apply {
        var x = c.x + (rnd(seed * 9) - 0.5f) * 60f * s
        moveTo(x, 0f)
        for (i in 1..7) {
            x += (c.x - x) * (i / 7f) + (if (i < 7) (rnd(seed * 17 + i) - 0.5f) * 56f * s else 0f)
            lineTo(x, c.y * i / 7f)
        }
    }
    drawPath(bolt, Bolt.copy(alpha = alpha * 0.45f), style = Stroke(12f * s, join = StrokeJoin.Round))
    drawPath(bolt, Color.White.copy(alpha = alpha), style = Stroke(4f * s, join = StrokeJoin.Round))
}

/** A sandworm bursting up from [c], [since] ms after it breaks the surface (the snow bulges first). */
private fun DrawScope.worm(c: Offset, s: Float, since: Float, t: Float) {
    val pi = PI.toFloat()
    if (since < 0f) {
        val k = 1f + since / 350f
        val j = jitter((t / 30f).toInt(), 3f * k * s)
        drawOval(Snow, Offset(c.x - 60f * s, c.y - 26f * k * s) + j, Size(120f * s, 60f * k * s))
        return
    }
    val k = (since / 420f).coerceAtMost(1f)
    val up = 1f - (1f - k) * (1f - k) * (1f - k) + sin(k * pi) * 0.12f
    // The body is a stack of rings from the snow to the head, each swaying a little more than the last.
    val rings = 13
    fun at(i: Float) = Offset(c.x + sin(i / rings * 2.4f + t / 300f) * (4f + i * 1.1f) * s, c.y + 14f * s - i / rings * 168f * up * s)
    for (i in 0..rings) {
        val o = at(i.toFloat())
        val half = (44f - i * 0.5f) * s
        drawOval(SandDark, Offset(o.x - half, o.y - 12f * s), Size(half * 2f, 30f * s))
        drawOval(Sand, Offset(o.x - half, o.y - 16f * s), Size(half * 2f, 28f * s))
    }
    val head = at(rings + 0.6f)
    translate(head.x, head.y) {
        rotate(sin(t / 260f) * 9f, pivot = Offset.Zero) {
            val open = 0.85f + 0.15f * sin(t / 110f)
            drawCircle(SandDark, 50f * s, Offset.Zero)
            drawCircle(Sand, 46f * s, Offset.Zero)
            drawCircle(Maw, 35f * open * s, Offset.Zero)
            drawCircle(Color(0xFF7A2430), 18f * open * s, Offset.Zero)
            drawCircle(Maw, 11f * open * s, Offset.Zero)
            val tooth = shape(s, 0f, -5f, -36f * open, 5f, -36f * open, 0f, -20f * open)
            for (i in 0 until 16) rotate(i * 22.5f, pivot = Offset.Zero) { drawPath(tooth, Color.White) }
            // Its own little Santa hat.
            val hat = Path().apply {
                moveTo(-27f * s, -42f * s)
                cubicTo(-22f * s, -78f * s, 8f * s, -96f * s, 46f * s, -76f * s)
                cubicTo(30f * s, -76f * s, 28f * s, -62f * s, 27f * s, -42f * s)
                close()
            }
            drawPath(hat, Red)
            drawLine(Color.White, Offset(-28f * s, -43f * s), Offset(28f * s, -43f * s), 13f * s, StrokeCap.Round)
            drawCircle(Color.White, 8.5f * s, Offset(47f * s, -74f * s))
        }
    }
    // Snow heaped round the hole, and the spray.
    for (i in 0..6) drawCircle(Snow, (17f + rnd(i) * 7f) * s, Offset(c.x + (i - 3) * 19f * s, c.y + 22f * s))
    val p = since / 750f
    if (p < 1f) for (i in 0 until 22) {
        val a = (30f + rnd(i * 5) * 120f) / 180f * pi
        val d = (80f + rnd(i * 7) * 170f) * s * p
        drawCircle(
            (if (i % 3 == 0) Sand else Color.White).copy(alpha = 1f - p), (4f + rnd(i) * 7f) * s,
            Offset(c.x + cos(a) * d, c.y - sin(a) * d * 1.3f + p * p * 170f * s),
        )
    }
}
