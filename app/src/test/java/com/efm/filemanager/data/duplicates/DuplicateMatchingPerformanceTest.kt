package com.efm.filemanager.data.duplicates

import com.efm.filemanager.data.local.FileEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureNanoTime

private const val TREE_SIZE = 100_000
private const val DUPLICATE_GROUP_SIZE = 4
private const val MAX_ELAPSED_MS = 5_000L

/**
 * [candidateSizeGroups]/[groupDuplicateCandidates] are the two grouping passes a real duplicate
 * scan runs over every indexed file (see `DuplicateScanRepository`); both are pure, synchronous
 * Kotlin with no Android dependency, so a large synthetic tree exercises them directly without
 * needing a real device. [TREE_SIZE] duplicate groups of [DUPLICATE_GROUP_SIZE] files each, every
 * group's own size distinct from every other group's -- same shape a real large folder tree
 * mixing some duplicates with many unique files would produce. [MAX_ELAPSED_MS] is a generous
 * ceiling meant to catch a real regression (e.g. either pass becoming accidentally quadratic),
 * not to track exact timing -- see `FileHasherPerformanceTest`'s own note on why.
 */
class DuplicateMatchingPerformanceTest {
    @Test
    fun `candidateSizeGroups and groupDuplicateCandidates stay well under a generous ceiling on a large tree`() {
        val files = buildSyntheticTree()

        var sizeGroups: List<List<FileEntryEntity>>
        val sizeGroupingElapsedMs = measureNanoTime { sizeGroups = candidateSizeGroups(files) }.toMillisRounded()

        val hashed = sizeGroups.flatten().map { entry -> entry to entry.documentId.substringBefore('_') }
        var duplicateGroups: List<Pair<String, List<FileEntryEntity>>>
        val hashGroupingElapsedMs = measureNanoTime { duplicateGroups = groupDuplicateCandidates(hashed) }.toMillisRounded()

        assertEquals(TREE_SIZE / DUPLICATE_GROUP_SIZE, sizeGroups.size)
        assertEquals(TREE_SIZE / DUPLICATE_GROUP_SIZE, duplicateGroups.size)
        assertTrue(
            "candidateSizeGroups took ${sizeGroupingElapsedMs}ms, expected under ${MAX_ELAPSED_MS}ms",
            sizeGroupingElapsedMs < MAX_ELAPSED_MS,
        )
        assertTrue(
            "groupDuplicateCandidates took ${hashGroupingElapsedMs}ms, expected under ${MAX_ELAPSED_MS}ms",
            hashGroupingElapsedMs < MAX_ELAPSED_MS,
        )
    }

    private fun buildSyntheticTree(): List<FileEntryEntity> =
        (0 until TREE_SIZE).map { index ->
            val groupIndex = index / DUPLICATE_GROUP_SIZE
            entry(name = "${groupIndex}_${index % DUPLICATE_GROUP_SIZE}.bin", size = groupIndex.toLong())
        }

    private fun entry(
        name: String,
        size: Long,
    ) = FileEntryEntity(
        uri = "content://tree/primary/document/$name",
        parentUri = "content://tree/primary/document/parent",
        documentId = name,
        name = name,
        isDirectory = false,
        size = size,
        lastModified = 0L,
        mimeType = null,
        ownerPackageName = null,
        sourceConfidence = null,
    )
}

private fun Long.toMillisRounded(): Long = this / 1_000_000L
