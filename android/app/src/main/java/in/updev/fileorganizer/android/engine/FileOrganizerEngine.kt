package `in`.updev.fileorganizer.android.engine

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import `in`.updev.fileorganizer.android.model.DiskCategoryStat
import `in`.updev.fileorganizer.android.model.DuplicateGroup
import `in`.updev.fileorganizer.android.model.LocalFileEntry
import `in`.updev.fileorganizer.android.model.OrganizePreviewItem
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Pure Kotlin offline file indexing, organization, duplicate detection, and storage analytics engine.
 * Supports both java.io.File directories (tests / app-private workspaces) and Android SAF DocumentFile trees.
 */
object FileOrganizerEngine {

    private val extensionCategoryMap: Map<String, String> = mapOf(
        "jpg" to "Images", "jpeg" to "Images", "png" to "Images", "gif" to "Images",
        "webp" to "Images", "heic" to "Images", "svg" to "Images", "bmp" to "Images",
        "pdf" to "Documents", "doc" to "Documents", "docx" to "Documents", "txt" to "Documents",
        "md" to "Documents", "xls" to "Documents", "xlsx" to "Documents", "csv" to "Documents",
        "ppt" to "Documents", "pptx" to "Documents",
        "mp3" to "Audio", "wav" to "Audio", "flac" to "Audio", "aac" to "Audio", "ogg" to "Audio", "m4a" to "Audio",
        "mp4" to "Video", "mkv" to "Video", "mov" to "Video", "avi" to "Video", "webm" to "Video",
        "zip" to "Archives", "tar" to "Archives", "gz" to "Archives", "7z" to "Archives", "rar" to "Archives",
        "kt" to "Code", "java" to "Code", "js" to "Code", "jsx" to "Code", "ts" to "Code",
        "py" to "Code", "json" to "Code", "xml" to "Code", "yaml" to "Code", "yml" to "Code"
    )

    val layoutPresets: List<String> = listOf(
        "{fileType}/{yearMonth}",
        "{extension}/{year}",
        "{fileType}",
        "{yearMonth}/{fileType}"
    )

    fun extractExtension(fileName: String): String {
        val idx = fileName.lastIndexOf('.')
        return if (idx > 0 && idx < fileName.length - 1) {
            fileName.substring(idx + 1).lowercase(Locale.ROOT)
        } else {
            "no-ext"
        }
    }

    fun classifyCategory(fileName: String): String {
        val ext = extractExtension(fileName)
        return extensionCategoryMap[ext] ?: "Other"
    }

    fun resolveTargetSubfolder(
        file: LocalFileEntry,
        pattern: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val ext = extractExtension(file.name)
        val category = classifyCategory(file.name)
        val dt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(file.lastModifiedMillis), zoneId)
        val year = dt.year.toString()
        val month = String.format(Locale.ROOT, "%02d", dt.monthValue)
        val day = String.format(Locale.ROOT, "%02d", dt.dayOfMonth)
        val yearMonth = "$year-$month"

        val resolved = pattern
            .replace("{fileType}", category)
            .replace("{category}", category)
            .replace("{extension}", ext)
            .replace("{yearMonth}", yearMonth)
            .replace("{year}", year)
            .replace("{month}", month)
            .replace("{day}", day)
            .trim('/')

        return resolved.ifBlank { category }
    }

    fun previewOrganization(
        files: List<LocalFileEntry>,
        pattern: String = "{fileType}/{yearMonth}"
    ): List<OrganizePreviewItem> {
        return files.map { file ->
            val category = classifyCategory(file.name)
            val subfolder = resolveTargetSubfolder(file, pattern)
            OrganizePreviewItem(
                file = file,
                category = category,
                targetSubfolder = subfolder,
                targetRelativePath = "$subfolder/${file.name}"
            )
        }
    }

    /**
     * Scans a local directory recursively into LocalFileEntry items.
     */
    fun scanLocalDirectory(rootDir: File, maxFiles: Int = -1): List<LocalFileEntry> {
        if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()
        val results = mutableListOf<LocalFileEntry>()
        val rootPath = rootDir.toPath()

        rootDir.walkTopDown()
            .filter { it.isFile }
            .forEach { file ->
                if (maxFiles > 0 && results.size >= maxFiles) return@forEach
                val rel = try {
                    rootPath.relativize(file.toPath()).toString().replace('\\', '/')
                } catch (_: Exception) {
                    file.name
                }
                results += LocalFileEntry(
                    id = file.absolutePath,
                    name = file.name,
                    relativePath = rel,
                    sizeBytes = file.length(),
                    lastModifiedMillis = file.lastModified(),
                    absolutePath = file.absolutePath
                )
            }
        return results
    }

    /**
     * Scans an Android SAF DocumentFile tree recursively without requiring root or legacy storage hacks.
     */
    fun scanDocumentTree(tree: DocumentFile, prefix: String = "", maxFiles: Int = -1): List<LocalFileEntry> {
        val results = mutableListOf<LocalFileEntry>()
        val children = tree.listFiles()
        for (doc in children) {
            if (maxFiles > 0 && results.size >= maxFiles) break
            val name = doc.name ?: continue
            val rel = if (prefix.isEmpty()) name else "$prefix/$name"
            if (doc.isDirectory) {
                val remaining = if (maxFiles > 0) maxFiles - results.size else -1
                results += scanDocumentTree(doc, rel, remaining)
            } else if (doc.isFile) {
                results += LocalFileEntry(
                    id = doc.uri.toString(),
                    name = name,
                    relativePath = rel,
                    sizeBytes = doc.length(),
                    lastModifiedMillis = doc.lastModified(),
                    contentUri = doc.uri.toString()
                )
            }
        }
        return results
    }

    /**
     * Two-phase duplicate finder:
     * 1) Group non-empty files by size to eliminate unique sizes in O(1) without I/O.
     * 2) Hash only size-collision candidates via SHA-256.
     */
    fun findDuplicates(
        files: List<LocalFileEntry>,
        streamProvider: (LocalFileEntry) -> InputStream? = { entry ->
            entry.absolutePath?.let { File(it).takeIf(File::exists)?.inputStream() }
        }
    ): List<DuplicateGroup> {
        val sizeCandidates = files
            .filter { it.sizeBytes > 0 }
            .groupBy { it.sizeBytes }
            .filterValues { it.size > 1 }

        val duplicateGroups = mutableListOf<DuplicateGroup>()

        for ((sizeBytes, group) in sizeCandidates) {
            val byHash = mutableMapOf<String, MutableList<LocalFileEntry>>()
            for (entry in group) {
                val digest = streamProvider(entry)?.use { computeSha256(it) } ?: continue
                byHash.getOrPut(digest) { mutableListOf() }.add(entry)
            }
            byHash.forEach { (hash, matched) ->
                if (matched.size > 1) {
                    duplicateGroups += DuplicateGroup(
                        sha256 = hash,
                        sizeBytes = sizeBytes,
                        files = matched.sortedBy { it.lastModifiedMillis }
                    )
                }
            }
        }

        return duplicateGroups.sortedByDescending { it.files.size * it.sizeBytes }
    }

    /**
     * Executes directory organization on local java.io.File storage (or returns preview count during dryRun).
     */
    fun executeLocalOrganize(
        sourceDir: File,
        destDir: File,
        pattern: String = "{fileType}/{yearMonth}",
        dryRun: Boolean = false
    ): List<OrganizePreviewItem> {
        val entries = scanLocalDirectory(sourceDir)
        val plan = previewOrganization(entries, pattern)
        if (dryRun) return plan

        for (item in plan) {
            val srcPath = item.file.absolutePath ?: continue
            val srcFile = File(srcPath)
            if (!srcFile.exists()) continue

            val targetDir = File(destDir, item.targetSubfolder)
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }
            val targetFile = resolveUniqueTarget(File(targetDir, item.file.name))
            Files.move(srcFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        return plan
    }

    /**
     * Executes organization across an Android SAF DocumentFile directory.
     */
    fun executeSafOrganize(
        context: Context,
        tree: DocumentFile,
        pattern: String = "{fileType}/{yearMonth}",
        dryRun: Boolean = false
    ): List<OrganizePreviewItem> {
        val entries = scanDocumentTree(tree)
        val plan = previewOrganization(entries, pattern)
        if (dryRun) return plan

        for (item in plan) {
            val uriString = item.file.contentUri ?: continue
            val srcUri = Uri.parse(uriString)
            val srcDoc = DocumentFile.fromSingleUri(context, srcUri) ?: continue
            val targetParent = ensureSafFolderHierarchy(tree, item.targetSubfolder.split('/').filter { it.isNotBlank() })
            val mimeType = srcDoc.type ?: "application/octet-stream"
            val destDoc = targetParent.createFile(mimeType, item.file.name) ?: continue

            val copied = context.contentResolver.openInputStream(srcUri)?.use { input ->
                context.contentResolver.openOutputStream(destDoc.uri)?.use { output ->
                    input.copyTo(output)
                    true
                } ?: false
            } ?: false

            if (copied) {
                srcDoc.delete()
            } else {
                destDoc.delete()
            }
        }
        return plan
    }

    fun analyzeStorage(files: List<LocalFileEntry>): List<DiskCategoryStat> {
        if (files.isEmpty()) return emptyList()
        val totalBytes = files.sumOf { it.sizeBytes }.coerceAtLeast(1L)
        return files
            .groupBy { classifyCategory(it.name) }
            .map { (category, group) ->
                val catBytes = group.sumOf { it.sizeBytes }
                DiskCategoryStat(
                    category = category,
                    fileCount = group.size,
                    totalBytes = catBytes,
                    percentage = (catBytes.toFloat() * 100f) / totalBytes.toFloat()
                )
            }
            .sortedByDescending { it.totalBytes }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return String.format(Locale.ROOT, "%.1f %s", value, units[unitIdx])
    }

    fun computeSha256(input: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            md.update(buffer, 0, read)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun ensureSafFolderHierarchy(root: DocumentFile, segments: List<String>): DocumentFile {
        var current = root
        for (segment in segments) {
            val existing = current.findFile(segment)
            current = if (existing != null && existing.isDirectory) {
                existing
            } else {
                current.createDirectory(segment) ?: current
            }
        }
        return current
    }

    private fun resolveUniqueTarget(candidate: File): File {
        if (!candidate.exists()) return candidate
        val name = candidate.name
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var counter = 1
        var next = File(candidate.parentFile, "$base ($counter)$ext")
        while (next.exists()) {
            counter++
            next = File(candidate.parentFile, "$base ($counter)$ext")
        }
        return next
    }
}
