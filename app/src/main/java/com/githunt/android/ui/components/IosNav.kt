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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 *  - Liquid glass: clear glass that blurs the page behind it, with a glossy rim. The active tab is
 *    a liquid lens that magnifies what is under it, stretches and squashes as it slides, swells
 *    while it is held, and can be dragged across the tabs.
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
) {
    val haptics = LocalHapticFeedback.current
    val tabs = AppTab.entries
    val glass = theme != NavTheme.Plain
    val liquid = theme == NavTheme.LiquidGlass
    val scheme = MaterialTheme.colorScheme
    val backdrop = LocalGlassBackdrop.current

    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    // The active tab's position as a fraction of a tab (0f = first tab). A bouncy spring for
    // liquid glass, so the lens overshoots and settles; a calmer one for the others.
    val pos = remember { Animatable(selected.ordinal.toFloat()) }
    LaunchedEffect(selected, liquid) {
        pos.animateTo(
            targetValue = selected.ordinal.toFloat(),
            animationSpec = spring(
                dampingRatio = if (liquid) 0.55f else 0.8f,
                stiffness = if (liquid) 360f else 500f,
            ),
        )
    }

    var touching by remember { mutableStateOf(false) }
    val lensScale = animateFloatAsState(
        targetValue = if (touching && liquid) 1.16f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "iosLensScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            // Plain keeps a soft fade behind it. The glass themes skip it, so the page is there
            // to be seen through the glass.
            .then(
                if (!glass) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to scheme.background.copy(alpha = 0.55f),
                            1f to scheme.background.copy(alpha = 0.95f),
                        ),
                    )
                } else {
                    Modifier
                },
            )
            .padding(top = 20.dp)
            .navigationBarsPadding()
            .padding(vertical = IosBarMargin),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(IosTabWidth * tabs.size + IosHighlightInset * 2)
                .height(IosBarHeight)
                .then(
                    if (glass) {
                        Modifier.shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.18f),
                            spotColor = Color.Black.copy(alpha = 0.28f),
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape)
                .iosBarSurface(theme, backdrop, pos, lensScale)
                // Watches the finger without taking it from the tabs: it grows the lens while the
                // bar is held, and lets you drag across the bar to switch tabs.
                .pointerInput(Unit) {
                    val tabW = IosTabWidth.toPx()
                    val inset = IosHighlightInset.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        touching = true
                        var dragged = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed) {
                                if (!dragged && abs(change.position.x - down.position.x) > viewConfiguration.touchSlop) {
                                    dragged = true
                                }
                                if (dragged) {
                                    val index = ((change.position.x - inset) / tabW).toInt().coerceIn(0, tabs.lastIndex)
                                    val target = tabs[index]
                                    if (target != currentSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSelect(target)
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                        touching = false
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
    }
}

/**
 * Draws the bar's material and the active-tab highlight behind the tabs. Everything is drawn in
 * the draw phase straight from the animated values, so moving the lens never recomposes the bar.
 */
@Composable
private fun Modifier.iosBarSurface(
    theme: NavTheme,
    backdrop: GlassBackdrop?,
    pos: Animatable<Float, *>,
    lensScale: State<Float>,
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
                        blurBackdrop(backdrop, blurLayer, origin, 26.dp.toPx(), barPath)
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
                        blurBackdrop(backdrop, blurLayer, origin, 10.dp.toPx(), barPath)
                        drawPath(barPath, Color.White.copy(alpha = if (dark) 0.06f else 0.26f))
                    } else {
                        drawPath(barPath, surface.copy(alpha = 0.8f))
                    }
                    // Light pooling along the top and a faint glow along the bottom, like glass
                    // catching the light.
                    drawPath(
                        barPath,
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.16f else 0.45f),
                            0.5f to Color.Transparent,
                            1f to Color.White.copy(alpha = if (dark) 0.05f else 0.14f),
                        ),
                    )
                    // A thin dark edge keeps the glass readable on a light page, then the bright
                    // specular rim on top of it.
                    drawPath(barPath, outline.copy(alpha = if (dark) 0.25f else 0.45f), style = Stroke(hairline))
                    drawPath(barPath, rimBrush(Rect(Offset.Zero, size), dark), style = Stroke(hairline * 0.75f))
                }
            }

            // ----- The active-tab highlight -----
            val liquid = theme == NavTheme.LiquidGlass
            // Speed in tabs per second. The lens stretches along its direction of travel and
            // squashes a little, so it reads as a drop of liquid being pulled across.
            val stretch = if (liquid) min(abs(pos.velocity) * 0.05f, 0.4f) else 0f
            val scale = if (liquid) lensScale.value else 1f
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
                    // The lens bends the page: it shows the blurred page slightly magnified.
                    if (origin != null && backdrop != null) {
                        blurBackdrop(
                            backdrop = backdrop,
                            layer = lensLayer,
                            origin = origin,
                            radiusPx = 3.dp.toPx(),
                            clip = lensPath,
                            magnify = 1.25f,
                            pivot = rect.center,
                        )
                    }
                    drawPath(lensPath, Color.White.copy(alpha = if (dark) 0.12f else 0.30f))
                    drawPath(
                        lensPath,
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (dark) 0.22f else 0.50f),
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = if (dark) 0.14f else 0.08f),
                            startY = rect.top,
                            endY = rect.bottom,
                        ),
                    )
                    drawPath(lensPath, rimBrush(rect, dark), style = Stroke(hairline))
                }
            }
        }
}

/**
 * Draws the page content that sits under this bar (or lens), blurred, clipped to [clip].
 * [origin] is where the bar's top-left corner is inside the captured content.
 */
private fun DrawScope.blurBackdrop(
    backdrop: GlassBackdrop,
    layer: GraphicsLayer,
    origin: Offset,
    radiusPx: Float,
    clip: Path,
    magnify: Float = 1f,
    pivot: Offset = center,
) {
    layer.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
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

/** A bright specular edge: strong at the top-left and bottom-right, faint in between. */
private fun rimBrush(rect: Rect, dark: Boolean): Brush {
    val strong = if (dark) 0.55f else 0.95f
    return Brush.linearGradient(
        0f to Color.White.copy(alpha = strong),
        0.35f to Color.White.copy(alpha = 0.08f),
        0.65f to Color.White.copy(alpha = 0.08f),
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
