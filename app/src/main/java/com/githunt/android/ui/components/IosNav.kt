package com.githunt.android.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.githunt.android.data.settings.NavTheme
import com.githunt.android.ui.theme.GhMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private val IosBarHeight = 60.dp

// Each tab is a fixed, compact width so the three tabs sit close together instead of being
// stretched across the whole screen.
private val IosTabWidth = 78.dp

// Gap between the bar's edge and the highlight behind the active tab.
private val IosHighlightInset = 4.dp

// Space above and below the bar.
private val IosBarMargin = 8.dp

// How far above the bar the blurred "scroll edge" starts to fade in.
private val IosEdgeLead = 32.dp

/** Height the floating bar covers (bar + margins), without the system navigation bar inset. */
val IosNavOverlayHeight = IosBarHeight + IosBarMargin * 2

/**
 * How much of the bottom of the page the floating iOS bar covers. The iOS bar floats over the
 * content, so each tab's scrolling list adds this to its bottom padding to let the last item
 * scroll clear of the bar. It is 0.dp for the classic bar, which sits below the content.
 */
val LocalNavOverlayInset = compositionLocalOf { 0.dp }

/**
 * The iOS-style bottom bar: one compact, fully rounded bar floating at the bottom of the screen,
 * icon over label, with a rounded highlight behind the active tab that slides between tabs.
 *
 * [theme] is its material:
 *  - Plain: a solid colour with a thin outline, and a soft fade behind it.
 *  - Liquid glass: thick glass. The page behind is blurred and saturated, and the rim of the bar
 *    and of the active-tab lens really refract it (an AGSL shader on Android 13+, a magnifier
 *    on 12). The lens follows your finger, stretches with speed, swells while held and settles
 *    with a spring. Under the whole bar the page fades into a progressive blur, like iOS 26's
 *    scroll edge.
 *  - Frosted glass: milky, heavily blurred glass with a calm sliding highlight.
 *
 * The blur needs Android 12 or newer. On older versions the glass themes fall back to a more
 * opaque tint with the same shape, rim and motion.
 */
@Composable
fun IosBottomNav(
    selected: AppTab,
    avatarUrl: String?,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    theme: NavTheme = NavTheme.Plain,
    /** When set, a small round AI search button sits at the end of the bar's row. */
    onSearch: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val glass = theme != NavTheme.Plain
    val liquid = theme == NavTheme.LiquidGlass
    val scheme = MaterialTheme.colorScheme
    val backdrop = LocalGlassBackdrop.current
    val scope = rememberCoroutineScope()

    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // The active tab's position as a fraction of a tab (0f = first tab). While a finger drags
    // across the bar the lens sticks to the finger; on release it springs to the chosen tab,
    // carrying the finger's speed so it overshoots a little like a drop of liquid.
    val pos = remember { Animatable(selected.ordinal.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    var dragSpeed by remember { mutableFloatStateOf(0f) } // tabs per second, smoothed
    LaunchedEffect(selected, liquid, dragging) {
        if (!dragging) {
            val v = dragSpeed
            dragSpeed = 0f
            pos.animateTo(
                targetValue = selected.ordinal.toFloat(),
                animationSpec = spring(
                    dampingRatio = if (liquid) 0.55f else 0.8f,
                    stiffness = if (liquid) 360f else 500f,
                ),
                initialVelocity = v,
            )
        }
    }

    var touching by remember { mutableStateOf(false) }
    // 0 = resting, 1 = held. Drives the lens swelling, the rim glow and the bar's small grow.
    val press = animateFloatAsState(
        targetValue = if (touching && liquid) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "iosPress",
    )

    val plainFade = Brush.verticalGradient(
        0f to Color.Transparent,
        0.45f to scheme.background.copy(alpha = 0.55f),
        1f to scheme.background.copy(alpha = 0.95f),
    )

    Box(modifier = modifier.fillMaxWidth()) {
        // What sits behind the bar. Plain keeps its soft fade. The glass themes blur the page
        // progressively into the bottom edge, so the bar floats on a real pool of blur.
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (glass) Modifier.iosScrollEdge(backdrop, liquid) else Modifier.background(plainFade),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = IosEdgeLead)
                .navigationBarsPadding()
                .padding(vertical = IosBarMargin),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(IosTabWidth * tabs.size + IosHighlightInset * 2)
                    .height(IosBarHeight)
                    // The whole bar grows a touch while it is held.
                    .graphicsLayer {
                        val s = 1f + 0.025f * press.value
                        scaleX = s
                        scaleY = s
                    }
                    .then(
                        if (glass) {
                            Modifier.shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.22f),
                                spotColor = Color.Black.copy(alpha = 0.38f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(CircleShape)
                    .iosBarSurface(theme, backdrop, pos, press, dragSpeedState = { dragSpeed })
                    // Watches the finger without taking it from the tabs: it grows the lens while
                    // the bar is held, and lets you drag the lens across the tabs.
                    .pointerInput(Unit) {
                        val tabW = IosTabWidth.toPx()
                        val inset = IosHighlightInset.toPx()
                        val maxIndex = tabs.lastIndex.toFloat()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            touching = true
                            var dragged = false
                            var lastX = down.position.x
                            var lastT = down.uptimeMillis
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change != null && change.pressed) {
                                    if (!dragged && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                                        dragged = true
                                        dragging = true
                                    }
                                    if (dragged) {
                                        val frac = ((change.position.x - inset) / tabW - 0.5f).coerceIn(0f, maxIndex)
                                        val dt = (change.uptimeMillis - lastT).coerceAtLeast(1L)
                                        val instant = (change.position.x - lastX) / tabW / dt * 1000f
                                        dragSpeed = dragSpeed * 0.6f + instant * 0.4f
                                        lastX = change.position.x
                                        lastT = change.uptimeMillis
                                        scope.launch { pos.snapTo(frac) }
                                        val target = tabs[frac.roundToInt().coerceIn(0, tabs.lastIndex)]
                                        if (target != currentSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            currentOnSelect(target)
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            touching = false
                            dragging = false
                        }
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = IosHighlightInset),
                ) {
                    tabs.forEach { tab ->
                        IosNavTab(
                            tab = tab,
                            active = tab == selected,
                            avatarUrl = avatarUrl,
                            onClick = {
                                if (tab != selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(tab)
                            },
                        )
                    }
                }
            }
            // The small AI search button, at the end of the row beside the bar.
            if (onSearch != null) {
                AiSearchOrb(
                    onClick = onSearch,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp),
                )
            }
        }
    }
}

/**
 * The soft pool of blur under and around the bar. The page behind it is blurred more and more
 * towards the bottom edge (two blur strengths, each faded in with its own mask), then a gentle
 * wash of the page colour sits on top so the bar and the home indicator stay readable.
 */
@Composable
private fun Modifier.iosScrollEdge(backdrop: GlassBackdrop?, liquid: Boolean): Modifier {
    val bg = MaterialTheme.colorScheme.background
    val dark = bg.luminance() < 0.5f
    val softLayer = rememberGraphicsLayer()
    val strongLayer = rememberGraphicsLayer()
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null

    return this
        .onGloballyPositioned { coords = it }
        .drawBehind {
            val source = backdrop?.sourceCoords
            val self = coords
            val origin: Offset? =
                if (canBlur && source != null && self != null && source.isAttached && self.isAttached) {
                    source.localPositionOf(self, Offset.Zero)
                } else {
                    null
                }
            if (origin != null && backdrop != null) {
                maskedBlur(backdrop, softLayer, origin, 5.dp.toPx(), fadeFrom = 0.05f, fadeTo = 0.55f)
                maskedBlur(backdrop, strongLayer, origin, 22.dp.toPx(), fadeFrom = 0.25f, fadeTo = 0.85f)
            }
            val washTop = if (origin != null) 0.0f else 0.35f
            val washBottom = if (origin != null) (if (dark) 0.62f else 0.70f) else 0.92f
            drawRect(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 0f),
                    0.35f to bg.copy(alpha = washTop),
                    1f to bg.copy(alpha = washBottom),
                ),
            )
        }
}

/** Blurs the page content behind this area; [fadeFrom]..[fadeTo] is where it fades in (0 = top, 1 = bottom). */
private fun DrawScope.maskedBlur(
    backdrop: GlassBackdrop,
    layer: GraphicsLayer,
    origin: Offset,
    radiusPx: Float,
    fadeFrom: Float,
    fadeTo: Float,
) {
    layer.compositingStrategy = CompositingStrategy.Offscreen
    layer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
    layer.record(
        this,
        layoutDirection,
        IntSize(size.width.roundToInt(), size.height.roundToInt()),
    ) {
        withTransform({ translate(-origin.x, -origin.y) }) {
            drawLayer(backdrop.layer)
        }
        // Keep the blurred page only where the mask is opaque.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                fadeFrom to Color.Transparent,
                fadeTo to Color.Black,
                1f to Color.Black,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
    drawLayer(layer)
}

/**
 * Draws the bar's material and the active-tab lens behind the tabs. Everything is drawn in the
 * draw phase straight from the animated values, so moving the lens never recomposes the bar.
 */
@Composable
private fun Modifier.iosBarSurface(
    theme: NavTheme,
    backdrop: GlassBackdrop?,
    pos: Animatable<Float, *>,
    press: State<Float>,
    dragSpeedState: () -> Float,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val surface = scheme.surface
    val outline = scheme.outline
    val onSurface = scheme.onSurface
    val blurLayer = rememberGraphicsLayer()
    val lensLayer = rememberGraphicsLayer()
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null
    val barEngine = remember { RefractionEngine() }
    val lensEngine = remember { RefractionEngine() }
    // Glass makes colours richer and a little brighter than the page under it.
    val barFilter = remember { glassFilter(saturation = 1.7f, gain = 1.06f) }
    val lensFilter = remember { glassFilter(saturation = 2.0f, gain = 1.12f) }

    return this
        .onGloballyPositioned { coords = it }
        .drawBehind {
            val barPath = Path().apply {
                addOutline(CircleShape.createOutline(size, layoutDirection, this@drawBehind))
            }
            val inset = IosHighlightInset.toPx()
            val tabW = IosTabWidth.toPx()
            // The bar is clipped to its shape, so half of a stroke falls outside and is cut off:
            // these are doubled to get the width we want.
            val hairline = 2.dp.toPx()
            val held = press.value

            // Where the bar sits inside the captured page content. Null when blur is not possible.
            val source = backdrop?.sourceCoords
            val self = coords
            val origin: Offset? =
                if (canBlur && source != null && self != null && source.isAttached && self.isAttached) {
                    source.localPositionOf(self, Offset.Zero)
                } else {
                    null
                }

            // ----- The bar's material -----
            when (theme) {
                NavTheme.Plain -> {
                    drawPath(barPath, surface)
                    drawPath(barPath, outline.copy(alpha = 0.7f), style = Stroke(hairline))
                }

                NavTheme.FrostedGlass -> {
                    if (origin != null && backdrop != null) {
                        glassBackdrop(
                            backdrop = backdrop,
                            layer = blurLayer,
                            origin = origin,
                            blurPx = 26.dp.toPx(),
                            clip = barPath,
                            filter = barFilter,
                        )
                    }
                    drawPath(barPath, surface.copy(alpha = if (origin != null) 0.52f else 0.92f))
                    drawPath(
                        barPath,
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.07f else 0.35f),
                            0.6f to Color.Transparent,
                        ),
                    )
                    drawPath(barPath, outline.copy(alpha = 0.4f), style = Stroke(hairline))
                }

                NavTheme.LiquidGlass -> {
                    if (origin != null && backdrop != null) {
                        // Blurred, saturated page, bent at the rim by the refraction shader.
                        glassBackdrop(
                            backdrop = backdrop,
                            layer = blurLayer,
                            origin = origin,
                            blurPx = 12.dp.toPx(),
                            clip = barPath,
                            filter = barFilter,
                            refraction = Refraction(
                                box = Rect(Offset.Zero, size),
                                cornerRadius = size.height / 2f,
                                depth = 16.dp.toPx(),
                                amount = 14.dp.toPx() * (1f + 0.4f * held),
                                chroma = 0.03f,
                            ),
                            engine = barEngine,
                        )
                        // A body tint, strong enough that the bar clearly reads as a surface.
                        drawPath(barPath, Color.White.copy(alpha = if (dark) 0.13f else 0.30f))
                    } else {
                        drawPath(barPath, surface.copy(alpha = 0.8f))
                    }
                    // Light pooling along the top and a faint glow along the bottom, like glass
                    // catching the light.
                    drawPath(
                        barPath,
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.20f else 0.50f),
                            0.5f to Color.Transparent,
                            1f to Color.White.copy(alpha = if (dark) 0.07f else 0.16f),
                        ),
                    )
                    // A soft inner glow hugging the rim gives the glass its thickness.
                    drawPath(
                        barPath,
                        Color.White.copy(alpha = (if (dark) 0.10f else 0.22f) + 0.08f * held),
                        style = Stroke(hairline * 3.5f),
                    )
                    // A thin dark edge keeps the glass readable on a light page, then the bright
                    // specular rim on top of it.
                    drawPath(barPath, outline.copy(alpha = if (dark) 0.25f else 0.45f), style = Stroke(hairline))
                    drawPath(
                        barPath,
                        rimBrush(Rect(Offset.Zero, size), dark, 1f + 0.35f * held),
                        style = Stroke(hairline * 0.85f),
                    )
                }
            }

            // ----- The active-tab highlight -----
            val liquid = theme == NavTheme.LiquidGlass
            // The lens stretches along its direction of travel and squashes a little, so it
            // reads as a drop of liquid being pulled across. Speed is in tabs per second, from
            // the spring when settling or from the finger when dragging.
            val speed = abs(pos.velocity) + abs(dragSpeedState())
            val stretch = if (liquid) min(speed * 0.05f, 0.4f) else 0f
            val scale = if (liquid) 1f + 0.16f * held else 1f
            val baseH = size.height - inset * 2f
            val w = tabW * (1f + stretch) * scale
            val h = baseH * (1f - stretch * 0.3f) * scale
            val cx = inset + pos.value * tabW + tabW / 2f
            val cy = size.height / 2f
            val rect = Rect(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f)
            val lensPath = Path().apply {
                addRoundRect(RoundRect(rect, CornerRadius(h / 2f, h / 2f)))
            }

            when (theme) {
                NavTheme.Plain -> drawPath(lensPath, onSurface.copy(alpha = 0.10f))

                NavTheme.FrostedGlass -> {
                    drawPath(lensPath, onSurface.copy(alpha = 0.12f))
                    drawPath(lensPath, Color.White.copy(alpha = if (dark) 0.05f else 0.25f))
                }

                NavTheme.LiquidGlass -> {
                    // The lens bends the page: barely blurred, magnified, with a strongly
                    // refracting rim.
                    if (origin != null && backdrop != null) {
                        glassBackdrop(
                            backdrop = backdrop,
                            layer = lensLayer,
                            origin = origin,
                            blurPx = 2.dp.toPx(),
                            clip = lensPath,
                            magnify = if (lensEngine.supported) 1.12f else 1.25f,
                            pivot = rect.center,
                            filter = lensFilter,
                            refraction = Refraction(
                                box = rect,
                                cornerRadius = h / 2f,
                                depth = min(18.dp.toPx(), h / 2f - 1f),
                                amount = 20.dp.toPx() * (1f + 0.6f * held),
                                chroma = 0.04f,
                            ),
                            engine = lensEngine,
                        )
                    }
                    drawPath(lensPath, Color.White.copy(alpha = (if (dark) 0.12f else 0.30f) + 0.08f * held))
                    drawPath(
                        lensPath,
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.24f else 0.52f),
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = if (dark) 0.14f else 0.08f),
                            startY = rect.top,
                            endY = rect.bottom,
                        ),
                    )
                    // A specular glint near the top-left, where the rim light comes from.
                    drawPath(
                        lensPath,
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = (if (dark) 0.30f else 0.55f) + 0.15f * held),
                            1f to Color.Transparent,
                            center = Offset(rect.left + rect.width * 0.28f, rect.top + rect.height * 0.2f),
                            radius = rect.height * 0.8f,
                        ),
                    )
                    drawPath(
                        lensPath,
                        Color.White.copy(alpha = (if (dark) 0.10f else 0.20f) + 0.10f * held),
                        style = Stroke(hairline * 3f),
                    )
                    drawPath(lensPath, rimBrush(rect, dark, 1f + 0.4f * held), style = Stroke(hairline))
                }
            }
        }
}

/**
 * Draws the page content that sits under this bar (or lens), blurred, saturated and, where a
 * [refraction] is given and supported, bent at the rim. Clipped to [clip]. [origin] is where the
 * bar's top-left corner is inside the captured content.
 */
private fun DrawScope.glassBackdrop(
    backdrop: GlassBackdrop,
    layer: GraphicsLayer,
    origin: Offset,
    blurPx: Float,
    clip: Path,
    magnify: Float = 1f,
    pivot: Offset = center,
    filter: ColorFilter? = null,
    refraction: Refraction? = null,
    engine: RefractionEngine? = null,
) {
    val bent = if (refraction != null && engine != null) engine.effect(blurPx, size, refraction) else null
    layer.renderEffect = bent ?: BlurEffect(blurPx, blurPx, TileMode.Clamp)
    layer.colorFilter = filter
    layer.record(
        this,
        layoutDirection,
        IntSize(size.width.roundToInt(), size.height.roundToInt()),
    ) {
        // Declared scale first, translate second: the content is moved into the bar's own
        // coordinates first, then magnified about the pivot.
        withTransform({
            scale(magnify, magnify, pivot)
            translate(-origin.x, -origin.y)
        }) {
            drawLayer(backdrop.layer)
        }
    }
    clipPath(clip) { drawLayer(layer) }
}

/** Makes colours richer ([saturation] above 1) and brighter ([gain] above 1). */
private fun glassFilter(saturation: Float, gain: Float): ColorFilter {
    val lr = 0.2126f
    val lg = 0.7152f
    val lb = 0.0722f
    val a = 1f - saturation
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                gain * (lr * a + saturation), gain * lg * a, gain * lb * a, 0f, 0f,
                gain * lr * a, gain * (lg * a + saturation), gain * lb * a, 0f, 0f,
                gain * lr * a, gain * lg * a, gain * (lb * a + saturation), 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

/** A bright specular edge: strong at the top-left and bottom-right, faint in between. */
private fun rimBrush(rect: Rect, dark: Boolean, boost: Float = 1f): Brush {
    val strong = ((if (dark) 0.70f else 0.95f) * boost).coerceAtMost(1f)
    return Brush.linearGradient(
        0f to Color.White.copy(alpha = strong),
        0.35f to Color.White.copy(alpha = 0.10f),
        0.65f to Color.White.copy(alpha = 0.10f),
        1f to Color.White.copy(alpha = strong * 0.7f),
        start = rect.topLeft,
        end = rect.bottomRight,
    )
}

@Composable
private fun RowScope.IosNavTab(
    tab: AppTab,
    active: Boolean,
    avatarUrl: String?,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val tint by animateColorAsState(
        targetValue = if (active) scheme.onSurface else scheme.onSurfaceVariant,
        animationSpec = GhMotion.defaultEffects(),
        label = "iosNavTint",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = GhMotion.fastSpatial(),
        label = "iosNavScale",
    )
    val ringColor by animateColorAsState(
        targetValue = if (active) scheme.onSurface else Color.Transparent,
        animationSpec = GhMotion.defaultEffects(),
        label = "iosNavAvatarRing",
    )

    Column(
        modifier = Modifier
            .width(IosTabWidth)
            .fillMaxHeight()
            .selectable(
                selected = active,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            contentAlignment = Alignment.Center,
        ) {
            if (tab == AppTab.Profile && !avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, ringColor, CircleShape),
                )
            } else {
                val iconPath = when (tab) {
                    AppTab.Home -> if (active) NavIcons.Home else NavIcons.HomeOutline
                    AppTab.Discover -> NavIcons.Search
                    AppTab.Profile -> tab.icon
                }
                PathIcon(pathData = iconPath, tint = tint, iconSize = 24.dp)
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            color = tint,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
