package `in`.updev.fileorganizer.android

import `in`.updev.fileorganizer.android.engine.FileOrganizerEngine
import `in`.updev.fileorganizer.android.model.LocalFileEntry
import `in`.updev.fileorganizer.android.model.PlanTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.time.ZoneOffset
import java.time.ZonedDateTime

class FileOrganizerEngineTest {

    @Test
    fun resolvesDynamicLayoutPatternsCleanly() {
        val timestamp = ZonedDateTime.of(2026, 7, 15, 10, 0, 0, 0, ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val entry = LocalFileEntry(
            id = "1",
            name = "vacation.JPG",
            relativePath = "vacation.JPG",
            sizeBytes = 2048L,
            lastModifiedMillis = timestamp
        )

        val byTypeAndDate = FileOrganizerEngine.resolveTargetSubfolder(entry, "{fileType}/{yearMonth}", ZoneOffset.UTC)
        val byExtAndYear = FileOrganizerEngine.resolveTargetSubfolder(entry, "{extension}/{year}", ZoneOffset.UTC)

        assertEquals("Images/2026-07", byTypeAndDate)
        assertEquals("jpg/2026", byExtAndYear)
    }

    @Test
    fun detectsDuplicateGroupsViaSizeAndSha256() {
        val tempDir = Files.createTempDirectory("fo-dup-test").toFile()
        try {
            val fileA = tempDir.resolve("copy1.txt").apply { writeText("identical-content") }
            val fileB = tempDir.resolve("copy2.txt").apply { writeText("identical-content") }
            val unique = tempDir.resolve("unique.txt").apply { writeText("different-content") }
            val empty1 = tempDir.resolve("empty1.txt").apply { writeBytes(byteArrayOf()) }
            val empty2 = tempDir.resolve("empty2.txt").apply { writeBytes(byteArrayOf()) }

            val entries = FileOrganizerEngine.scanLocalDirectory(tempDir)
            assertEquals(5, entries.size)

            val duplicates = FileOrganizerEngine.findDuplicates(entries)
            assertEquals(1, duplicates.size)
            assertEquals(2, duplicates.first().files.size)
            val dupNames = duplicates.first().files.map { it.name }.toSet()
            assertTrue(fileA.name in dupNames && fileB.name in dupNames)
            assertFalse(unique.name in dupNames)
            assertFalse(empty1.name in dupNames)
            assertFalse(empty2.name in dupNames)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun executesDryRunAndActualLocalOrganization() {
        val tempDir = Files.createTempDirectory("fo-org-test").toFile()
        try {
            val timestamp = ZonedDateTime.of(2026, 5, 20, 12, 0, 0, 0, ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
            val img = tempDir.resolve("photo.png").apply {
                writeBytes(byteArrayOf(1, 2, 3, 4))
                setLastModified(timestamp)
            }
            val doc = tempDir.resolve("report.pdf").apply {
                writeBytes(byteArrayOf(5, 6, 7))
                setLastModified(timestamp)
            }

            // Dry run keeps originals in place
            val preview = FileOrganizerEngine.executeLocalOrganize(tempDir, tempDir, "{fileType}", dryRun = true)
            assertEquals(2, preview.size)
            assertTrue(img.exists())
            assertTrue(doc.exists())

            // Actual run moves files into categorized directories
            val executed = FileOrganizerEngine.executeLocalOrganize(tempDir, tempDir, "{fileType}", dryRun = false)
            assertEquals(2, executed.size)
            assertFalse(img.exists())
            assertFalse(doc.exists())
            assertTrue(tempDir.resolve("Images/photo.png").exists())
            assertTrue(tempDir.resolve("Documents/report.pdf").exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun mapsAllFourPlanTiersIncludingFreemiumToMax() {
        assertEquals(PlanTier.FREEMIUM, PlanTier.fromCode("freemium"))
        assertEquals(PlanTier.BASIC, PlanTier.fromCode("BASIC"))
        assertEquals(PlanTier.PRO, PlanTier.fromCode("Pro"))
        assertEquals(PlanTier.MAX, PlanTier.fromCode("max"))
        assertEquals(PlanTier.FREEMIUM, PlanTier.fromCode("unknown"))
    }
}
