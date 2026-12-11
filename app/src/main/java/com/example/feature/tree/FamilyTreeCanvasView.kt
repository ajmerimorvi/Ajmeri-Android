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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.platform.testTag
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

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val animScale = remember { Animatable(1f) }
    val animOffsetX = remember { Animatable(0f) }
    val animOffsetY = remember { Animatable(0f) }

    val latestLayout by rememberUpdatedState(layout)
    val latestOnTapNode by rememberUpdatedState(onTapNode)

    fun computeFitScale(vw: Float, vh: Float, l: FamilyTreeLayout): Float {
        if (vw <= 0f || vh <= 0f || l.worldWidth <= 0f || l.worldHeight <= 0f) return 1f
        val pad = 32f
        val sx = (vw - pad) / l.worldWidth
        val sy = (vh - pad) / l.worldHeight
        return min(sx, sy).coerceIn(MIN_ZOOM, 1.15f)
    }

    fun animateViewportTo(targetScale: Float, targetX: Float, targetY: Float, durationMs: Int = 240) {
        val clampedScale = targetScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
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
                    animOffsetX.animateTo(targetX, tween(durationMs)) {
                        offsetX = value
                    }
                }
                launch {
                    animOffsetY.animateTo(targetY, tween(durationMs)) {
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
        val targetScale = computeFitScale(vw, vh, layout)
        val rootNode = if (centerOnRoot) layout.rootNodeId?.let { layout.nodeById[it] } else null
        val targetCenterX = rootNode?.rect?.centerX ?: (layout.worldWidth / 2f)
        val targetCenterY = rootNode?.rect?.centerY ?: (layout.worldHeight / 2f)
        val tx = vw / 2f - targetCenterX * targetScale
        val ty = vh / 2f - targetCenterY * targetScale
        if (animated) {
            animateViewportTo(targetScale, tx, ty)
        } else {
            scale = targetScale
            offsetX = tx
            offsetY = ty
        }
    }

    fun centerOnNode(nodeId: String?, minScale: Float = 0.9f) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f || nodeId.isNullOrBlank()) return
        val placed = layout.nodeById[nodeId] ?: return
        val targetScale = maxOf(scale, minScale).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val tx = vw / 2f - placed.rect.centerX * targetScale
        val ty = vh / 2f - placed.rect.centerY * targetScale
        animateViewportTo(targetScale, tx, ty)
    }

    fun zoomAroundViewportCenter(factor: Float) {
        val vw = viewportSize.width.toFloat()
        val vh = viewportSize.height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val newScale = (scale * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newScale / scale
        val cx = vw / 2f
        val cy = vh / 2f
        val tx = cx - (cx - offsetX) * ratio
        val ty = cy - (cy - offsetY) * ratio
        animateViewportTo(newScale, tx, ty, durationMs = 180)
    }

    // After a (re)load or orientation change, fit the tree to the screen and centre on the root.
    LaunchedEffect(layout, viewportSize) {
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
                                    scale = nextScale
                                    if (centroid != Offset.Unspecified) {
                                        offsetX = centroid.x - (centroid.x - offsetX) * actualFactor + panChange.x
                                        offsetY = centroid.y - (centroid.y - offsetY) * actualFactor + panChange.y
                                    } else {
                                        offsetX += panChange.x
                                        offsetY += panChange.y
                                    }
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

        // Top-end floating controls: Orientation toggle + Full Screen toggle
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .then(if (isFullScreen) Modifier.statusBarsPadding() else Modifier)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onToggleOrientation,
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                contentColor = colorScheme.onSurface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                contentColor = colorScheme.onSurface,
                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                color = colorScheme.primaryContainer.copy(alpha = 0.96f),
                contentColor = colorScheme.onPrimaryContainer,
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(if (isFullScreen) Modifier.navigationBarsPadding() else Modifier)
                    .padding(14.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("tree_go_to_me_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                    )
                }
            }
        }

        // Bottom-end Zoom & Framing Controls (Zoom +, Zoom -, Fit to screen, Center on root)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            contentColor = colorScheme.onSurface,
            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.55f)),
            tonalElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (isFullScreen) Modifier.navigationBarsPadding() else Modifier)
                .padding(14.dp),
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
                    )
                }
                IconButton(
                    onClick = { zoomAroundViewportCenter(1f / 1.35f) },
                    modifier = Modifier.testTag("tree_zoom_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = strings.treeControlZoomOutCd,
                    )
                }
                IconButton(
                    onClick = { fitToScreen(centerOnRoot = false, animated = true) },
                    modifier = Modifier.testTag("tree_fit_screen_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FitScreen,
                        contentDescription = strings.treeControlFitCd,
                    )
                }
                IconButton(
                    onClick = { centerOnNode(layout.rootNodeId, minScale = 0.95f) },
                    modifier = Modifier.testTag("tree_center_root_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusStrong,
                        contentDescription = strings.treeControlCenterRootCd,
                    )
                }
            }
        }
    }
}
