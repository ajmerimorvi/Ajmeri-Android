package com.example.feature.tree

import com.example.core.i18n.AppStrings
import com.example.core.preferences.AppLanguage
import com.example.feature.directory.localizedOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class TreeSearchHit(
    @SerialName("person_id")
    val personId: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    @SerialName("photo_url")
    val photoUrl: String? = null,
) {
    val cleanDisplayName: String
        get() = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "—"

    val avatarInitial: String
        get() = cleanDisplayName.firstOrNull { !it.isWhitespace() && it != '—' }?.uppercase() ?: "?"

    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }
}

@Serializable
data class FamilyTreeNode(
    @SerialName("id")
    val id: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("name_en")
    val nameEn: String? = null,
    @SerialName("photo_url")
    val photoUrl: String? = null,
    @SerialName("gender")
    val gender: String? = null,
    @SerialName("birth_year")
    val birthYear: JsonPrimitive? = null,
    @SerialName("death_year")
    val deathYear: JsonPrimitive? = null,
    @SerialName("is_deceased")
    val isDeceased: Boolean? = null,
    @SerialName("biography")
    val biography: String? = null,
    @SerialName("depth")
    val depth: Int? = null,
    @SerialName("family_associations")
    val familyAssociations: JsonElement? = null,
) {
    fun displayName(language: AppLanguage): String =
        localizedOrNull(name, nameEn, language) ?: "—"

    fun avatarInitial(language: AppLanguage): String =
        displayName(language).firstOrNull { !it.isWhitespace() && it != '—' }?.uppercase() ?: "?"

    val safePhotoUrl: String?
        get() = photoUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) ||
                it.startsWith("http://", ignoreCase = true)
        }

    val cleanBiography: String?
        get() = biography?.trim()?.takeIf { it.isNotEmpty() }

    val birthYearText: String?
        get() = birthYear?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val deathYearText: String?
        get() = deathYear?.takeUnless { it is JsonNull }?.content?.trim()?.takeIf { it.isNotEmpty() }

    val yearsLabel: String?
        get() {
            val birth = birthYearText
            val death = deathYearText
            return when {
                birth != null && death != null -> "$birth – $death"
                birth != null -> birth
                death != null -> "– $death"
                else -> null
            }
        }
}

@Serializable
data class FamilyTreeEdge(
    @SerialName("id")
    val id: String? = null,
    @SerialName("source")
    val source: String? = null,
    @SerialName("target")
    val target: String? = null,
    @SerialName("type")
    val type: String? = null,
) {
    val isParentChild: Boolean
        get() = type?.trim()?.equals("parent_child", ignoreCase = true) == true

    val isSpouse: Boolean
        get() = type?.trim()?.equals("spouse", ignoreCase = true) == true
}

@Serializable
data class FamilyTreeResponse(
    @SerialName("nodes")
    val nodes: List<FamilyTreeNode>? = null,
    @SerialName("edges")
    val edges: List<FamilyTreeEdge>? = null,
)

enum class TreeRangeOption(
    val pUp: Int,
    val pDown: Int,
    val pSide: Int = 2,
) {
    CLOSE_FAMILY(pUp = 2, pDown = 1, pSide = 2),
    EXTENDED_FAMILY(pUp = 3, pDown = 2, pSide = 2),
    FULL_LINEAGE(pUp = 4, pDown = 3, pSide = 2);

    fun label(strings: AppStrings): String = when (this) {
        CLOSE_FAMILY -> strings.treeRangeCloseFamily
        EXTENDED_FAMILY -> strings.treeRangeExtendedFamily
        FULL_LINEAGE -> strings.treeRangeFullLineage
    }
}

enum class TreeDisplayType(val prefKey: String) {
    TREE("tree"),
    LIST("list"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        TREE -> strings.treeViewTabTree
        LIST -> strings.treeViewTabList
    }

    companion object {
        fun fromKey(key: String?): TreeDisplayType =
            entries.firstOrNull { it.prefKey == key } ?: TREE
    }
}

enum class TreeOrientation(val prefKey: String) {
    HORIZONTAL("horizontal"),
    VERTICAL("vertical"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        HORIZONTAL -> strings.treeOrientationHorizontal
        VERTICAL -> strings.treeOrientationVertical
    }

    fun toggled(): TreeOrientation = when (this) {
        HORIZONTAL -> VERTICAL
        VERTICAL -> HORIZONTAL
    }

    companion object {
        fun fromKey(key: String?): TreeOrientation =
            entries.firstOrNull { it.prefKey == key } ?: HORIZONTAL
    }
}

enum class TreeViewMode(val prefKey: String) {
    FULL("full"),
    ANCESTORS("ancestors"),
    DESCENDANTS("descendants"),
    ;

    fun label(strings: AppStrings): String = when (this) {
        FULL -> strings.treeViewModeFull
        ANCESTORS -> strings.treeViewModeAncestors
        DESCENDANTS -> strings.treeViewModeDescendants
    }

    fun resolveQueryParams(range: TreeRangeOption): TreeQueryParams = when (this) {
        FULL -> TreeQueryParams(up = range.pUp, down = range.pDown, side = range.pSide)
        ANCESTORS -> TreeQueryParams(up = 5, down = 0, side = 0)
        DESCENDANTS -> TreeQueryParams(up = 1, down = 4, side = 0)
    }

    companion object {
        fun fromKey(key: String?): TreeViewMode =
            entries.firstOrNull { it.prefKey == key } ?: FULL
    }
}

data class TreeQueryParams(
    val up: Int,
    val down: Int,
    val side: Int,
)

data class GenerationSection(
    val normalizedDepth: Int,
    val nodes: List<FamilyTreeNode>,
) {
    fun title(strings: AppStrings): String = when {
        normalizedDepth <= -4 -> strings.treeGenUpFormat.format(-normalizedDepth)
        normalizedDepth == -3 -> strings.treeGenGreatGrandparents
        normalizedDepth == -2 -> strings.treeGenGrandparents
        normalizedDepth == -1 -> strings.treeGenParents
        normalizedDepth == 0 -> strings.treeGenSameGeneration
        normalizedDepth == 1 -> strings.treeGenChildren
        normalizedDepth == 2 -> strings.treeGenGrandchildren
        else -> strings.treeGenDownFormat.format(normalizedDepth)
    }
}

data class OrganizedFamilyTree(
    val sections: List<GenerationSection>,
    val spouseNodeIds: Set<String>,
    val totalNodes: Int,
    val isLimitReached: Boolean,
    val generationById: Map<String, Int> = emptyMap(),
    val nodesById: Map<String, FamilyTreeNode> = emptyMap(),
    val parentsOf: Map<String, List<String>> = emptyMap(),
    val childrenOf: Map<String, List<String>> = emptyMap(),
    val spousesOf: Map<String, List<String>> = emptyMap(),
    val spousePairs: List<Pair<String, String>> = emptyList(),
)

/**
 * Computes a relative generation number for every node using BFS from the root person
 * over `parent_child` and `spouse` edges (ignoring the RPC hop-distance `depth` field),
 * groups nodes into sorted generation sections, and places spouses adjacent to each other.
 */
fun organizeFamilyTree(
    rootPersonId: String,
    response: FamilyTreeResponse,
    language: AppLanguage,
    nodeLimit: Int = 200,
): OrganizedFamilyTree {
    val cleanRootId = rootPersonId.trim()
    val rawNodes = response.nodes.orEmpty()
    val rawEdges = response.edges.orEmpty()

    // Deduplicate nodes by id while preserving order for nodes without id
    val uniqueNodes = buildList {
        val seenIds = mutableSetOf<String>()
        for (node in rawNodes) {
            val id = node.id?.trim()?.takeIf { it.isNotEmpty() }
            if (id == null || seenIds.add(id)) {
                add(node)
            }
        }
    }

    val nodesById = uniqueNodes.mapNotNull { node ->
        val id = node.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        id to node
    }.toMap()

    // 1. Build adjacency maps from valid edges (ignore edges whose source or target is not in node list)
    val parentsOf = mutableMapOf<String, MutableList<String>>()
    val childrenOf = mutableMapOf<String, MutableList<String>>()
    val spousesOf = mutableMapOf<String, MutableList<String>>()
    val spouseNodeIds = mutableSetOf<String>()

    for (edge in rawEdges) {
        val src = edge.source?.trim()?.takeIf { it.isNotEmpty() } ?: continue
        val tgt = edge.target?.trim()?.takeIf { it.isNotEmpty() } ?: continue
        if (src !in nodesById || tgt !in nodesById) continue

        when {
            edge.isParentChild -> {
                // source = parent, target = child
                parentsOf.getOrPut(tgt) { mutableListOf() }.add(src)
                childrenOf.getOrPut(src) { mutableListOf() }.add(tgt)
            }
            edge.isSpouse -> {
                spousesOf.getOrPut(src) { mutableListOf() }.add(tgt)
                spousesOf.getOrPut(tgt) { mutableListOf() }.add(src)
                spouseNodeIds.add(src)
                spouseNodeIds.add(tgt)
            }
        }
    }

    // 2. BFS starting from root with generation 0; assign generation only on first visit
    val generationById = mutableMapOf<String, Int>()
    if (cleanRootId in nodesById) {
        val queue = ArrayDeque<String>()
        generationById[cleanRootId] = 0
        queue.addLast(cleanRootId)

        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val g = generationById.getValue(currentId)

            for (parentId in parentsOf[currentId].orEmpty()) {
                if (parentId !in generationById) {
                    generationById[parentId] = g - 1
                    queue.addLast(parentId)
                }
            }

            for (childId in childrenOf[currentId].orEmpty()) {
                if (childId !in generationById) {
                    generationById[childId] = g + 1
                    queue.addLast(childId)
                }
            }

            for (spouseId in spousesOf[currentId].orEmpty()) {
                if (spouseId !in generationById) {
                    generationById[spouseId] = g
                    queue.addLast(spouseId)
                }
            }
        }
    }

    // 3. Group nodes by generation (unreached nodes default to 0)
    val grouped = linkedMapOf<Int, MutableList<FamilyTreeNode>>()
    for (node in uniqueNodes) {
        val id = node.id?.trim()?.takeIf { it.isNotEmpty() }
        val gen = if (id != null) generationById[id] ?: 0 else 0
        grouped.getOrPut(gen) { mutableListOf() }.add(node)
    }

    // 4 & 5. Sort sections ascending (oldest ancestors first) and place spouses right next to each other
    val sections = grouped.entries
        .sortedBy { it.key }
        .map { (gen, sectionNodes) ->
            val orderedNodes = orderSectionWithAdjacentSpouses(
                sectionNodes = sectionNodes,
                rootPersonId = cleanRootId,
                spousesOf = spousesOf,
                language = language,
            )
            GenerationSection(
                normalizedDepth = gen,
                nodes = orderedNodes,
            )
        }

    val distinctParentsOf = parentsOf.mapValues { it.value.distinct() }
    val distinctChildrenOf = childrenOf.mapValues { it.value.distinct() }
    val distinctSpousesOf = spousesOf.mapValues { it.value.distinct() }

    val seenSpousePairs = mutableSetOf<Pair<String, String>>()
    val spousePairs = buildList {
        for ((a, list) in distinctSpousesOf) {
            for (b in list) {
                val canonical = if (a <= b) a to b else b to a
                if (seenSpousePairs.add(canonical)) {
                    add(canonical)
                }
            }
        }
    }

    val effectiveGenerationById = buildMap {
        for (node in uniqueNodes) {
            val id = node.id?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            put(id, generationById[id] ?: 0)
        }
    }

    return OrganizedFamilyTree(
        sections = sections,
        spouseNodeIds = spouseNodeIds,
        totalNodes = uniqueNodes.size,
        isLimitReached = uniqueNodes.size >= nodeLimit,
        generationById = effectiveGenerationById,
        nodesById = nodesById,
        parentsOf = distinctParentsOf,
        childrenOf = distinctChildrenOf,
        spousesOf = distinctSpousesOf,
        spousePairs = spousePairs,
    )
}

private fun orderSectionWithAdjacentSpouses(
    sectionNodes: List<FamilyTreeNode>,
    rootPersonId: String,
    spousesOf: Map<String, List<String>>,
    language: AppLanguage,
): List<FamilyTreeNode> {
    val baseSorted = sectionNodes.sortedWith(
        compareBy<FamilyTreeNode>(
            { if (it.id?.trim() == rootPersonId) 0 else 1 },
            { it.displayName(language).lowercase() },
        ),
    )

    val sectionById = baseSorted.mapNotNull { node ->
        val id = node.id?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        id to node
    }.toMap()

    val placedIds = mutableSetOf<String>()
    val result = ArrayList<FamilyTreeNode>(baseSorted.size)

    for (node in baseSorted) {
        val id = node.id?.trim()?.takeIf { it.isNotEmpty() }
        if (id == null) {
            result.add(node)
            continue
        }
        if (!placedIds.add(id)) continue
        result.add(node)

        val unplacedSpouses = spousesOf[id]
            .orEmpty()
            .distinct()
            .mapNotNull { spouseId ->
                if (spouseId in placedIds) null else sectionById[spouseId]
            }
            .sortedBy { it.displayName(language).lowercase() }

        for (spouseNode in unplacedSpouses) {
            val spouseId = spouseNode.id?.trim() ?: continue
            if (placedIds.add(spouseId)) {
                result.add(spouseNode)
            }
        }
    }

    return result
}
