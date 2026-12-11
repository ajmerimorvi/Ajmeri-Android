package com.example.feature.tree

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class TreePoint(
    val x: Float,
    val y: Float,
)

data class TreeRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun contains(px: Float, py: Float): Boolean =
        px in left..right && py in top..bottom

    fun overlaps(other: TreeRect, epsilon: Float = 0.5f): Boolean =
        left < other.right - epsilon &&
            right > other.left + epsilon &&
            top < other.bottom - epsilon &&
            bottom > other.top + epsilon
}

data class PlacedTreeNode(
    val id: String,
    val node: FamilyTreeNode,
    val generation: Int,
    val rect: TreeRect,
    val isRoot: Boolean,
    val isSpouse: Boolean,
)

data class SpouseConnector(
    val firstId: String,
    val secondId: String,
    val start: TreePoint,
    val end: TreePoint,
    val mid: TreePoint,
    val isHorizontalLink: Boolean,
)

data class ParentChildConnector(
    val parentAnchor: TreePoint,
    val childAnchor: TreePoint,
    val busCoord: Float,
    val isHorizontalFlow: Boolean,
)

data class FamilyTreeLayout(
    val orientation: TreeOrientation,
    val nodes: List<PlacedTreeNode>,
    val nodeById: Map<String, PlacedTreeNode>,
    val spouseConnectors: List<SpouseConnector>,
    val parentChildConnectors: List<ParentChildConnector>,
    val worldWidth: Float,
    val worldHeight: Float,
    val rootNodeId: String?,
)

object TreeLayoutMetrics {
    const val CARD_WIDTH = 196f
    const val CARD_HEIGHT = 82f
    const val COUPLE_GAP_HORIZONTAL_LINK = 24f // Vertical orientation: spouses sit side-by-side
    const val COUPLE_GAP_VERTICAL_LINK = 20f   // Horizontal orientation: spouses sit stacked
    const val SIBLING_GAP = 28f
    const val GENERATION_GAP_HORIZONTAL = 92f
    const val GENERATION_GAP_VERTICAL = 84f
    const val CANVAS_PADDING = 56f
}

private data class LayoutUnit(
    val nodes: List<FamilyTreeNode>,
    val ids: List<String>,
    val primarySpan: Float,
    var desiredCenter: Float,
    var startPos: Float = 0f,
)

/**
 * Computes a deterministic, overlap-free 2D layout for an [OrganizedFamilyTree].
 *
 * - In [TreeOrientation.HORIZONTAL]: generations are columns from left (oldest) to right;
 *   siblings and couples stack vertically within each column.
 * - In [TreeOrientation.VERTICAL]: generations are rows from top (oldest) to bottom;
 *   siblings and couples flow horizontally within each row.
 *
 * Couples sit adjacent to each other with a double-line [SpouseConnector].
 * Parent-to-child connections form orthogonal elbow lines anchored at the midpoint of a
 * couple (or the single parent's outgoing edge) to each child's incoming edge.
 */
fun computeFamilyTreeLayout(
    tree: OrganizedFamilyTree,
    rootPersonId: String,
    orientation: TreeOrientation,
): FamilyTreeLayout {
    if (tree.sections.isEmpty()) {
        return FamilyTreeLayout(
            orientation = orientation,
            nodes = emptyList(),
            nodeById = emptyMap(),
            spouseConnectors = emptyList(),
            parentChildConnectors = emptyList(),
            worldWidth = TreeLayoutMetrics.CANVAS_PADDING * 2f,
            worldHeight = TreeLayoutMetrics.CANVAS_PADDING * 2f,
            rootNodeId = null,
        )
    }

    val cleanRootId = rootPersonId.trim()
    val cardW = TreeLayoutMetrics.CARD_WIDTH
    val cardH = TreeLayoutMetrics.CARD_HEIGHT
    val isHorizontalFlow = orientation == TreeOrientation.HORIZONTAL

    // Primary axis = stacking axis inside a generation (Y in Horizontal, X in Vertical)
    // Secondary axis = generation progression axis (X in Horizontal, Y in Vertical)
    val cardPrimarySize = if (isHorizontalFlow) cardH else cardW
    val coupleGap = if (isHorizontalFlow) {
        TreeLayoutMetrics.COUPLE_GAP_VERTICAL_LINK
    } else {
        TreeLayoutMetrics.COUPLE_GAP_HORIZONTAL_LINK
    }
    val siblingGap = TreeLayoutMetrics.SIBLING_GAP
    val genStride = if (isHorizontalFlow) {
        cardW + TreeLayoutMetrics.GENERATION_GAP_HORIZONTAL
    } else {
        cardH + TreeLayoutMetrics.GENERATION_GAP_VERTICAL
    }

    val placedCenterById = mutableMapOf<String, Float>()
    val placedRectById = linkedMapOf<String, TreeRect>()
    val placedGenById = mutableMapOf<String, Int>()
    val placedNodeOrder = mutableListOf<Pair<String, FamilyTreeNode>>()
    val adjacentSpousePairs = mutableListOf<Pair<String, String>>()

    // Keep track of units per generation so we can center bands cleanly
    val unitsBySectionIndex = mutableListOf<List<LayoutUnit>>()

    tree.sections.forEachIndexed { sectionIdx, section ->
        val sectionIdSet = section.nodes.mapNotNull { it.id?.trim()?.takeIf { id -> id.isNotEmpty() } }.toSet()
        val consumed = mutableSetOf<String>()
        val units = mutableListOf<LayoutUnit>()

        // 1. Group nodes in this generation into couple units or single units
        for ((idx, node) in section.nodes.withIndex()) {
            val id = node.id?.trim()?.takeIf { it.isNotEmpty() } ?: "anon_${section.normalizedDepth}_$idx"
            if (!consumed.add(id)) continue

            val memberNodes = mutableListOf(node)
            val memberIds = mutableListOf(id)

            // Attach spouses that live in the same generation right next to this node
            val spousesInGen = tree.spousesOf[id]
                .orEmpty()
                .filter { it in sectionIdSet && it !in consumed }
            for (spouseId in spousesInGen) {
                val spouseNode = tree.nodesById[spouseId] ?: continue
                if (consumed.add(spouseId)) {
                    memberNodes.add(spouseNode)
                    memberIds.add(spouseId)
                    adjacentSpousePairs.add(id to spouseId)
                }
            }

            val span = memberNodes.size * cardPrimarySize + (memberNodes.size - 1) * coupleGap
            val parentCenters = memberIds.flatMap { memberId ->
                tree.parentsOf[memberId].orEmpty().mapNotNull { parentId -> placedCenterById[parentId] }
            }
            val desiredCenter = if (parentCenters.isNotEmpty()) {
                parentCenters.average().toFloat()
            } else {
                Float.NaN
            }

            units.add(
                LayoutUnit(
                    nodes = memberNodes,
                    ids = memberIds,
                    primarySpan = span,
                    desiredCenter = desiredCenter,
                ),
            )
        }

        // 2. Sort units stably by parent barycenter when available; units without placed parents keep order after
        val orderedUnits = units.withIndex()
            .sortedWith(
                compareBy<IndexedValue<LayoutUnit>>(
                    { if (it.value.desiredCenter.isNaN()) 1 else 0 },
                    { if (it.value.desiredCenter.isNaN()) 0f else it.value.desiredCenter },
                    { it.index },
                ),
            )
            .map { it.value }

        // 3. Assign non-overlapping primary positions along the stacking axis
        var cursor = 0f
        val hasAnyAnchored = orderedUnits.any { !it.desiredCenter.isNaN() }
        if (!hasAnyAnchored) {
            val totalSpan = orderedUnits.sumOf { it.primarySpan.toDouble() }.toFloat() +
                max(0, orderedUnits.size - 1) * siblingGap
            cursor = -totalSpan / 2f
            for (unit in orderedUnits) {
                unit.startPos = cursor
                cursor += unit.primarySpan + siblingGap
            }
        } else {
            var prevEnd = Float.NEGATIVE_INFINITY
            for (unit in orderedUnits) {
                val idealStart = if (!unit.desiredCenter.isNaN()) {
                    unit.desiredCenter - unit.primarySpan / 2f
                } else if (prevEnd == Float.NEGATIVE_INFINITY) {
                    0f
                } else {
                    prevEnd + siblingGap
                }
                val resolvedStart = if (prevEnd == Float.NEGATIVE_INFINITY) {
                    idealStart
                } else {
                    max(idealStart, prevEnd + siblingGap)
                }
                unit.startPos = resolvedStart
                prevEnd = resolvedStart + unit.primarySpan
            }

            // Pull the whole generation back slightly if pushed right of desired centers, keeping zero overlap
            val anchoredShifts = orderedUnits
                .filter { !it.desiredCenter.isNaN() }
                .map { (it.startPos + it.primarySpan / 2f) - it.desiredCenter }
            if (anchoredShifts.isNotEmpty()) {
                val avgShift = anchoredShifts.average().toFloat()
                if (abs(avgShift) > 1f) {
                    for (unit in orderedUnits) {
                        unit.startPos -= avgShift
                    }
                }
            }
        }

        unitsBySectionIndex.add(orderedUnits)

        // 4. Materialize rectangles for this generation
        val secondaryPos = sectionIdx * genStride
        for (unit in orderedUnits) {
            var memberPos = unit.startPos
            for (i in unit.nodes.indices) {
                val memberId = unit.ids[i]
                val memberNode = unit.nodes[i]
                val rect = if (isHorizontalFlow) {
                    TreeRect(
                        left = secondaryPos,
                        top = memberPos,
                        right = secondaryPos + cardW,
                        bottom = memberPos + cardH,
                    )
                } else {
                    TreeRect(
                        left = memberPos,
                        top = secondaryPos,
                        right = memberPos + cardW,
                        bottom = secondaryPos + cardH,
                    )
                }
                placedRectById[memberId] = rect
                placedGenById[memberId] = section.normalizedDepth
                placedCenterById[memberId] = memberPos + cardPrimarySize / 2f
                placedNodeOrder.add(memberId to memberNode)
                memberPos += cardPrimarySize + coupleGap
            }
        }
    }

    // 5. Normalize coordinates so all cards sit neatly inside [CANVAS_PADDING .. worldBounds]
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    for (rect in placedRectById.values) {
        minX = min(minX, rect.left)
        minY = min(minY, rect.top)
        maxX = max(maxX, rect.right)
        maxY = max(maxY, rect.bottom)
    }
    val shiftX = TreeLayoutMetrics.CANVAS_PADDING - minX
    val shiftY = TreeLayoutMetrics.CANVAS_PADDING - minY

    val normalizedRectById = placedRectById.mapValues { (_, r) ->
        TreeRect(
            left = r.left + shiftX,
            top = r.top + shiftY,
            right = r.right + shiftX,
            bottom = r.bottom + shiftY,
        )
    }

    val worldWidth = (maxX - minX) + TreeLayoutMetrics.CANVAS_PADDING * 2f
    val worldHeight = (maxY - minY) + TreeLayoutMetrics.CANVAS_PADDING * 2f

    val placedNodes = placedNodeOrder.map { (id, node) ->
        PlacedTreeNode(
            id = id,
            node = node,
            generation = placedGenById[id] ?: 0,
            rect = normalizedRectById.getValue(id),
            isRoot = id == cleanRootId,
            isSpouse = id in tree.spouseNodeIds,
        )
    }
    val placedNodeById = placedNodes.associateBy { it.id }

    // 6. Build spouse double-line connectors (all placed spouse pairs in the same generation)
    val spouseConnectorByCanonicalPair = linkedMapOf<Pair<String, String>, SpouseConnector>()
    val seenConnectorPairs = mutableSetOf<Pair<String, String>>()
    val allCandidateSpousePairs = adjacentSpousePairs + tree.spousePairs

    for ((rawA, rawB) in allCandidateSpousePairs) {
        val canonical = if (rawA <= rawB) rawA to rawB else rawB to rawA
        if (!seenConnectorPairs.add(canonical)) continue
        val rectA = normalizedRectById[rawA] ?: continue
        val rectB = normalizedRectById[rawB] ?: continue
        if (placedGenById[rawA] != placedGenById[rawB]) continue

        val connector = if (isHorizontalFlow) {
            // Spouses sit in the same column (stacked vertically)
            val topRect = if (rectA.top <= rectB.top) rectA else rectB
            val bottomRect = if (rectA.top <= rectB.top) rectB else rectA
            val x = (topRect.centerX + bottomRect.centerX) / 2f
            val start = TreePoint(x, topRect.bottom)
            val end = TreePoint(x, bottomRect.top)
            SpouseConnector(
                firstId = canonical.first,
                secondId = canonical.second,
                start = start,
                end = end,
                mid = TreePoint(x, (start.y + end.y) / 2f),
                isHorizontalLink = false,
            )
        } else {
            // Spouses sit in the same row (side-by-side horizontally)
            val leftRect = if (rectA.left <= rectB.left) rectA else rectB
            val rightRect = if (rectA.left <= rectB.left) rectB else rectA
            val y = (leftRect.centerY + rightRect.centerY) / 2f
            val start = TreePoint(leftRect.right, y)
            val end = TreePoint(rightRect.left, y)
            SpouseConnector(
                firstId = canonical.first,
                secondId = canonical.second,
                start = start,
                end = end,
                mid = TreePoint((start.x + end.x) / 2f, y),
                isHorizontalLink = true,
            )
        }
        spouseConnectorByCanonicalPair[canonical] = connector
    }

    // 7. Build parent-to-child orthogonal elbow connectors
    // Group children by (parentAnchorKey) so siblings from the same couple/parent share a clean elbow bus.
    data class AnchorGroupKey(
        val key: String,
        val genBand: Int,
        val anchor: TreePoint,
        val sortPrimary: Float,
    )

    val childrenByAnchor = linkedMapOf<AnchorGroupKey, MutableList<TreePoint>>()

    for (child in placedNodes) {
        val childParents = tree.parentsOf[child.id]
            .orEmpty()
            .filter { it in normalizedRectById }
        if (childParents.isEmpty()) continue

        val childAnchor = if (isHorizontalFlow) {
            TreePoint(child.rect.left, child.rect.centerY)
        } else {
            TreePoint(child.rect.centerX, child.rect.top)
        }

        val usedParents = mutableSetOf<String>()

        // First match any pair of this child's parents that are connected by a SpouseConnector
        for (i in childParents.indices) {
            for (j in i + 1 until childParents.size) {
                val pA = childParents[i]
                val pB = childParents[j]
                if (pA in usedParents || pB in usedParents) continue
                val canonical = if (pA <= pB) pA to pB else pB to pA
                val spouseConn = spouseConnectorByCanonicalPair[canonical] ?: continue
                usedParents.add(pA)
                usedParents.add(pB)

                val pRectA = normalizedRectById.getValue(pA)
                val pRectB = normalizedRectById.getValue(pB)
                // Anchor on the outgoing edge level aligned with the centre of the couple
                val parentAnchor = if (isHorizontalFlow) {
                    TreePoint(max(pRectA.right, pRectB.right), spouseConn.mid.y)
                } else {
                    TreePoint(spouseConn.mid.x, max(pRectA.bottom, pRectB.bottom))
                }
                val groupKey = AnchorGroupKey(
                    key = "couple_${canonical.first}_${canonical.second}",
                    genBand = placedGenById[pA] ?: 0,
                    anchor = parentAnchor,
                    sortPrimary = if (isHorizontalFlow) parentAnchor.y else parentAnchor.x,
                )
                childrenByAnchor.getOrPut(groupKey) { mutableListOf() }.add(childAnchor)
            }
        }

        // Any remaining single (or non-coupled) parents connect directly from their outgoing edge
        for (parentId in childParents) {
            if (parentId in usedParents) continue
            val pRect = normalizedRectById[parentId] ?: continue
            val parentAnchor = if (isHorizontalFlow) {
                TreePoint(pRect.right, pRect.centerY)
            } else {
                TreePoint(pRect.centerX, pRect.bottom)
            }
            val groupKey = AnchorGroupKey(
                key = "single_$parentId",
                genBand = placedGenById[parentId] ?: 0,
                anchor = parentAnchor,
                sortPrimary = if (isHorizontalFlow) parentAnchor.y else parentAnchor.x,
            )
            childrenByAnchor.getOrPut(groupKey) { mutableListOf() }.add(childAnchor)
        }
    }

    // Assign clean staggered bus lanes per generation gap so parallel sibling buses don't collide
    val groupsByBand = childrenByAnchor.keys.groupBy { it.genBand }
    val busTrackIndexByKey = mutableMapOf<String, Pair<Int, Int>>()
    for ((_, bandGroups) in groupsByBand) {
        val sorted = bandGroups.sortedBy { it.sortPrimary }
        sorted.forEachIndexed { idx, g ->
            busTrackIndexByKey[g.key] = idx to sorted.size
        }
    }

    val parentChildConnectors = buildList {
        for ((groupKey, childAnchors) in childrenByAnchor) {
            val (trackIdx, totalTracks) = busTrackIndexByKey[groupKey.key] ?: (0 to 1)
            val laneFraction = if (totalTracks <= 1) {
                0.5f
            } else {
                0.26f + (0.48f * trackIdx.toFloat() / (totalTracks - 1).toFloat())
            }
            for (childAnchor in childAnchors) {
                val busCoord = if (isHorizontalFlow) {
                    groupKey.anchor.x + (childAnchor.x - groupKey.anchor.x) * laneFraction
                } else {
                    groupKey.anchor.y + (childAnchor.y - groupKey.anchor.y) * laneFraction
                }
                add(
                    ParentChildConnector(
                        parentAnchor = groupKey.anchor,
                        childAnchor = childAnchor,
                        busCoord = busCoord,
                        isHorizontalFlow = isHorizontalFlow,
                    ),
                )
            }
        }
    }

    return FamilyTreeLayout(
        orientation = orientation,
        nodes = placedNodes,
        nodeById = placedNodeById,
        spouseConnectors = spouseConnectorByCanonicalPair.values.toList(),
        parentChildConnectors = parentChildConnectors,
        worldWidth = worldWidth,
        worldHeight = worldHeight,
        rootNodeId = cleanRootId.takeIf { it in placedNodeById },
    )
}
