package com.example.feature.tree

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.Coil
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.core.i18n.LocalAppStrings
import com.example.core.preferences.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min

private const val MIN_ZOOM = 0.22f
private const val MAX_ZOOM = 3.0f
internal const val MIN_TREE_VISIBLE_FRACTION = 0.25f

internal data class SafeViewportInsets(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

internal data class ViewportOffset(
    val x: Float,
    val y: Float,
)

internal data class VisibleBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = left + width
    val bottom: Float get() = top + height
    val centerX: Float get() = left + width / 2f
    val centerY: Float get() = top + height / 2f
}

internal fun computeVisibleBounds(
    viewportWidth: Float,
    viewportHeight: Float,
    insets: SafeViewportInsets,
): VisibleBounds {
    val left = insets.left.coerceAtLeast(0f)
    val top = insets.top.coerceAtLeast(0f)
    val rightInset = insets.right.coerceAtLeast(0f)
    val bottomInset = insets.bottom.coerceAtLeast(0f)
    val usableWidth = (viewportWidth - left - rightInset).coerceAtLeast(0f)
    val usableHeight = (viewportHeight - top - bottomInset).coerceAtLeast(0f)
    return VisibleBounds(
        left = left,
        top = top,
        width = usableWidth,
        height = usableHeight,
    )
}

internal fun computeFitScaleForVisibleArea(
    viewportWidth: Float,
    viewportHeight: Float,
    insets: SafeViewportInsets,
    worldWidth: Float,
    worldHeight: Float,
    paddingPx: Float = 32f,
): Float {
    val visible = computeVisibleBounds(viewportWidth, viewportHeight, insets)
    if (visible.width <= 0f || visible.height <= 0f || worldWidth <= 0f || worldHeight <= 0f) {
        return 1f
    }
    val sx = (visible.width - paddingPx).coerceAtLeast(1f) / worldWidth
    val sy = (visible.height - paddingPx).coerceAtLeast(1f) / worldHeight
    return min(sx, sy).coerceIn(MIN_ZOOM, 1.15f)
}

internal fun computeCenteredOffset(
    viewportWidth: Float,
    viewportHeight: Float,
    insets: SafeViewportInsets,
    worldCenterX: Float,
    worldCenterY: Float,
    scale: Float,
): ViewportOffset {
    val visible = computeVisibleBounds(viewportWidth, viewportHeight, insets)
    return ViewportOffset(
        x = visible.centerX - worldCenterX * scale,
        y = visible.centerY - worldCenterY * scale,
    )
}

/**
 * Clamps pan offsets so at least [minVisibleFraction] of the tree's scaled bounding box
 * remains inside the visible area (canvas minus safe insets).
 */
internal fun clampPanOffset(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    worldWidth: Float,
    worldHeight: Float,
    viewportWidth: Float,
    viewportHeight: Float,
    insets: SafeViewportInsets,
    minVisibleFraction: Float = MIN_TREE_VISIBLE_FRACTION,
): ViewportOffset {
    if (viewportWidth <= 0f || viewportHeight <= 0f || worldWidth <= 0f || worldHeight <= 0f || scale <= 0f) {
        return ViewportOffset(offsetX, offsetY)
    }
    val visible = computeVisibleBounds(viewportWidth, viewportHeight, insets)
    if (visible.width <= 0f || visible.height <= 0f) {
        return ViewportOffset(offsetX, offsetY)
    }
    val scaledW = worldWidth * scale
    val scaledH = worldHeight * scale
    val keepW = min(scaledW * minVisibleFraction, visible.width)
    val keepH = min(scaledH * minVisibleFraction, visible.height)

    val minX = visible.left + keepW - scaledW
    val maxX = visible.right - keepW
    val clampedX = if (minX <= maxX) {
        offsetX.coerceIn(minX, maxX)
    } else {
        visible.centerX - scaledW / 2f
    }

    val minY = visible.top + keepH - scaledH
    val maxY = visible.bottom - keepH
    val clampedY = if (minY <= maxY) {
        offsetY.coerceIn(minY, maxY)
    } else {
        visible.centerY - scaledH / 2f
    }
    return ViewportOffset(clampedX, clampedY)
}

data class FocusRequest(
    val nodeId: String,
    val nonce: Long,
)

/**
 * Loads person avatar [Bitmap]s asynchronously via Coil (software-backed so they work on both
 * Compose Canvas and PDF export).
 */
@Composable
internal fun rememberTreeAvatarBitmaps(
    nodes: List<PlacedTreeNode>,
): Map<String, Bitmap> {
    val context = LocalContext.current
    var bitmaps by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    val urlSignature = remember(nodes) {
        nodes.mapNotNull { placed ->
            placed.node.safePhotoUrl?.let { placed.id to it }
        }
    }

    LaunchedEffect(urlSignature) {
        if (urlSignature.isEmpty()) {
            bitmaps = emptyMap()
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            val imageLoader = Coil.imageLoader(context)
            coroutineScope {
                urlSignature.map { (id, url) ->
                    async {
                        val req = ImageRequest.Builder(context)
                            .data(url)
                            .size(128, 128)
                            .allowHardware(false)
                            .build()
                        val result = runCatching { imageLoader.execute(req) }.getOrNull()
                        val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                        if (bmp != null) id to bmp else null
                    }
                }.awaitAll().filterNotNull().toMap()
            }
        }
        bitmaps = loaded
    }

    return bitmaps
}

@Composable
internal fun FamilyTreeCanvasView(
    layout: FamilyTreeLayout,
    currentLanguage: AppLanguage,
    myTreePersonId: String?,
    orientation: TreeOrientation,
    isFullScreen: Boolean,
    focusedNodeId: String?,
    focusRequest: FocusRequest?,
    avatarBitmaps: Map<String, Bitmap>,
    onToggleOrientation: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onGoToMe: () -> Unit,
    onTapNode: (FamilyTreeNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val palette = remember(colorScheme) { TreeCanvasPalette.fromColorScheme(colorScheme) }
    val coroutineScope = rememberCoroutineScope()

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeDrawingInsets = WindowInsets.safeDrawing
    val activeInsets = if (isFullScreen) {
        SafeViewportInsets(
            left = safeDrawingInsets.getLeft(density, layoutDirection).toFloat(),
            top = safeDrawingInsets.getTop(density).toFloat(),
            right = safeDrawingInsets.getRight(density, layoutDirection).toFloat(),
            bottom = safeDrawingInsets.getBottom(density).toFloat(),
        )
    } else {
        SafeViewportInsets()
    }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val animScale = remember { Animatable(1f) }
    val animOffsetX = remember { Animatable(0f) }
    val animOffsetY = remember { Animatable(0f) }

    val latestLayout by rememberUpdatedState(layout)
    val latestOnTapNode by rememberUpdatedState(onTapNode)
    val latestInsets by rememberUpdatedState(activeInsets)

    fun clampForViewport(
        targetScale: Float,
        targetX: Float,
        targetY: Float,
        l: FamilyTreeLayout = latestLayout,
        insets: SafeViewportInsets = latestInsets,
    ): ViewportOffset = clampPanOffset(
        offsetX = targetX,
        offsetY = targetY,
        scale = targetScale,
        worldWidth = l.worldWidth,
        worldHeight = l.worldHeight,
        viewportWidth = viewportSize.width.toFloat(),
        viewportHeight = viewportSize.height.toFloat(),
        insets = insets,
    )

    fun animateViewportTo(targetScale: Float, targetX: Float, targetY: Float, durationMs: Int = 240) {
        val clampedScale = targetScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val clampedOffset = clampForViewport(clampedScale, targetX, targetY)
        coroutineScope.launch {
            animScale.snapTo(scale)
            animOffsetX.snapTo(offsetX)
            animOffsetY.snapTo(offsetY)
            coroutineScope {
                launch {
                    animScale.animateTo(clampedScale, tween(durationMs)) {
                        scale = value
                    }
                }
                launch {
                    animOffsetX.animateTo(clampedOffset.x, tween(durationMs)) {
                        offsetX = value
                    }
                }
                launch {
                    animOffsetY.animateTo(clampedOffset.y, tween(durationMs)) {
                        offsetY = value
                    }
                }
            }
        }
    }

    fun fitToScreen(centerOnRoot: Boolean, animated: Boolean) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val insets = latestInsets
        val targetScale = computeFitScaleForVisibleArea(
            viewportWidth = vw,
            viewportHeight = vh,
            insets = insets,
            worldWidth = layout.worldWidth,
            worldHeight = layout.worldHeight,
        )
        val rootNode = if (centerOnRoot) layout.rootNodeId?.let { layout.nodeById[it] } else null
        val targetCenterX = rootNode?.rect?.centerX ?: (layout.worldWidth / 2f)
        val targetCenterY = rootNode?.rect?.centerY ?: (layout.worldHeight / 2f)
        val centered = computeCenteredOffset(
            viewportWidth = vw,
            viewportHeight = vh,
            insets = insets,
            worldCenterX = targetCenterX,
            worldCenterY = targetCenterY,
            scale = targetScale,
        )
        val clamped = clampForViewport(targetScale, centered.x, centered.y, layout, insets)
        if (animated) {
            animateViewportTo(targetScale, clamped.x, clamped.y)
        } else {
            scale = targetScale
            offsetX = clamped.x
            offsetY = clamped.y
        }
    }

    fun centerOnNode(nodeId: String?, minScale: Float = 0.9f) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f || nodeId.isNullOrBlank()) return
        val placed = layout.nodeById[nodeId] ?: return
        val targetScale = maxOf(scale, minScale).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val centered = computeCenteredOffset(
            viewportWidth = vw,
            viewportHeight = vh,
            insets = latestInsets,
            worldCenterX = placed.rect.centerX,
            worldCenterY = placed.rect.centerY,
            scale = targetScale,
        )
        animateViewportTo(targetScale, centered.x, centered.y)
    }

    fun zoomAroundViewportCenter(factor: Float) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val visible = computeVisibleBounds(vw, vh, latestInsets)
        val newScale = (scale * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newScale / scale
        val cx = visible.centerX
        val cy = visible.centerY
        val tx = cx - (cx - offsetX) * ratio
        val ty = cy - (cy - offsetY) * ratio
        animateViewportTo(newScale, tx, ty, durationMs = 180)
    }

    // After a (re)load, orientation change, or full-screen inset change, fit to the visible area.
    LaunchedEffect(layout, viewportSize, isFullScreen, activeInsets) {
        if (viewportSize.width > 0 && viewportSize.height > 0 && layout.nodes.isNotEmpty()) {
            fitToScreen(centerOnRoot = true, animated = false)
        }
    }

    // Focus request (e.g. tapping a relative in the bottom sheet, or "Go to me" when already in tree)
    LaunchedEffect(focusRequest?.nonce) {
        val req = focusRequest ?: return@LaunchedEffect
        if (viewportSize.width > 0 && viewportSize.height > 0 && req.nodeId in layout.nodeById) {
            centerOnNode(req.nodeId, minScale = 0.95f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .onSizeChanged { viewportSize = it }
            .testTag("family_tree_canvas_container"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("family_tree_canvas")
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val worldX = (tapOffset.x - offsetX) / scale
                            val worldY = (tapOffset.y - offsetY) / scale
                            val hit = latestLayout.nodes.lastOrNull { it.rect.contains(worldX, worldY) }
                            if (hit != null) {
                                latestOnTapNode(hit.node)
                            }
                        },
                        onDoubleTap = { tapOffset ->
                            val newScale = (scale * 1.65f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val ratio = newScale / scale
                            val tx = tapOffset.x - (tapOffset.x - offsetX) * ratio
                            val ty = tapOffset.y - (tapOffset.y - offsetY) * ratio
                            animateViewportTo(newScale, tx, ty, durationMs = 200)
                        },
                    )
                }
                .pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var pastTouchSlop = false
                        var totalPan = Offset.Zero
                        var totalZoom = 1f

                        do {
                            val event = awaitPointerEvent()
                            val canceled = event.changes.any { it.isConsumed }
                            if (canceled) break

                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)

                            if (!pastTouchSlop) {
                                totalZoom *= zoomChange
                                totalPan += panChange
                                val panMotion = totalPan.getDistance()
                                val zoomMotion = abs(1f - totalZoom) * 200f
                                if (panMotion > touchSlop || zoomMotion > touchSlop || event.changes.size > 1) {
                                    pastTouchSlop = true
                                }
                            }

                            if (pastTouchSlop) {
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val prevScale = scale
                                    val nextScale = (prevScale * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                                    val actualFactor = nextScale / prevScale
                                    val rawX = if (centroid != Offset.Unspecified) {
                                        centroid.x - (centroid.x - offsetX) * actualFactor + panChange.x
                                    } else {
                                        offsetX + panChange.x
                                    }
                                    val rawY = if (centroid != Offset.Unspecified) {
                                        centroid.y - (centroid.y - offsetY) * actualFactor + panChange.y
                                    } else {
                                        offsetY + panChange.y
                                    }
                                    val clamped = clampForViewport(nextScale, rawX, rawY)
                                    scale = nextScale
                                    offsetX = clamped.x
                                    offsetY = clamped.y
                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) change.consume()
                                    }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
        ) {
            drawIntoCanvas { composeCanvas ->
                val native = composeCanvas.nativeCanvas
                native.save()
                native.translate(offsetX, offsetY)
                native.scale(scale, scale)
                drawFamilyTreeOnNativeCanvas(
                    canvas = native,
                    layout = layout,
                    language = currentLanguage,
                    palette = palette,
                    meLabel = strings.treeBadgeMe,
                    myPersonId = myTreePersonId,
                    focusedNodeId = focusedNodeId,
                    avatarBitmaps = avatarBitmaps,
                )
                native.restore()
            }
        }

        // Safe-area overlay container for all floating controls (portrait & landscape)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isFullScreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    else Modifier,
                ),
        ) {
            // Top-end floating controls: Orientation toggle + Full Screen toggle
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onToggleOrientation,
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.surfaceContainerLowest,
                    contentColor = colorScheme.onSurface,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tree_orientation_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (orientation == TreeOrientation.HORIZONTAL) {
                                Icons.Outlined.SwapHoriz
                            } else {
                                Icons.Outlined.SwapVert
                            },
                            contentDescription = strings.treeOrientationToggleCd,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = orientation.label(strings),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceContainerLowest,
                    contentColor = colorScheme.onSurface,
                    border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    tonalElevation = 3.dp,
                ) {
                    IconButton(
                        onClick = onToggleFullScreen,
                        modifier = Modifier.testTag(
                            if (isFullScreen) "tree_exit_fullscreen_button" else "tree_fullscreen_button",
                        ),
                    ) {
                        Icon(
                            imageVector = if (isFullScreen) {
                                Icons.Outlined.FullscreenExit
                            } else {
                                Icons.Outlined.Fullscreen
                            },
                            contentDescription = if (isFullScreen) {
                                strings.treeControlExitFullScreenCd
                            } else {
                                strings.treeControlFullScreenCd
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Bottom-start "Go to me" pill (visible ONLY if get_my_tree_person_phase5 returned a person id)
            if (!myTreePersonId.isNullOrBlank()) {
                Surface(
                    onClick = {
                        if (myTreePersonId in layout.nodeById) {
                            centerOnNode(myTreePersonId, minScale = 0.95f)
                        }
                        onGoToMe()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, colorScheme.primary),
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp, end = 70.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("tree_go_to_me_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = strings.treeControlGoToMe,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom-end compact Zoom & Framing Controls (Zoom +, Zoom -, Fit to screen, Center on root)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colorScheme.surfaceContainerLowest,
                contentColor = colorScheme.onSurface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IconButton(
                        onClick = { zoomAroundViewportCenter(1.35f) },
                        modifier = Modifier.testTag("tree_zoom_in_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = strings.treeControlZoomInCd,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { zoomAroundViewportCenter(1f / 1.35f) },
                        modifier = Modifier.testTag("tree_zoom_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = strings.treeControlZoomOutCd,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { fitToScreen(centerOnRoot = false, animated = true) },
                        modifier = Modifier.testTag("tree_fit_screen_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FitScreen,
                            contentDescription = strings.treeControlFitCd,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { centerOnNode(layout.rootNodeId, minScale = 0.95f) },
                        modifier = Modifier.testTag("tree_center_root_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = strings.treeControlCenterRootCd,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
