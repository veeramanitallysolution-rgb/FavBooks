package com.example.data.offline

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BookCategory
import com.example.data.model.BookItem
import com.example.data.pdf.LocalPdfTextExtractor
import com.example.data.pdf.PdfStorageManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val Context.offlineLibraryDataStore by preferencesDataStore(name = "favbooks_offline_library")

data class OfflineCachedBook(
    val bookId: String,
    val userId: String,
    val title: String,
    val author: String,
    val pageCount: Int,
    val currentPage: Int,
    val coverColorHex: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val favorite: Boolean,
    val completed: Boolean,
    val archived: Boolean,
    val categoryName: String,
    val summary: String? = null,
    val summaryLanguage: String? = null,
    val cachedAtMillis: Long = 0L,
    val cachedPagesTextCount: Int = 0,
    val offlineBundleBytes: Long = 0L
) {
    fun toBookItem(): BookItem = BookItem(
        id = bookId,
        userId = userId,
        title = title,
        author = author,
        pageCount = pageCount.coerceAtLeast(1).toLong(),
        currentPage = currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)).toLong(),
        coverColorHex = coverColorHex,
        fileName = fileName,
        fileSizeBytes = fileSizeBytes,
        favorite = favorite,
        completed = completed,
        archived = archived,
        category = categoryName,
        summary = summary,
        summaryLanguage = summaryLanguage
    )

    companion object {
        fun fromBookItem(
            book: BookItem,
            cachedAtMillis: Long,
            cachedPagesTextCount: Int,
            offlineBundleBytes: Long
        ): OfflineCachedBook = OfflineCachedBook(
            bookId = book.id,
            userId = book.userId,
            title = book.title,
            author = book.author,
            pageCount = book.totalPagesInt,
            currentPage = book.currentPageInt,
            coverColorHex = book.coverColorHex,
            fileName = book.fileName,
            fileSizeBytes = book.fileSizeBytes,
            favorite = book.favorite,
            completed = book.completed,
            archived = book.archived,
            categoryName = book.resolvedCategory.name,
            summary = book.summary,
            summaryLanguage = book.summaryLanguage,
            cachedAtMillis = cachedAtMillis,
            cachedPagesTextCount = cachedPagesTextCount,
            offlineBundleBytes = offlineBundleBytes
        )
    }
}

data class OfflineLibraryState(
    val books: Map<String, OfflineCachedBook> = emptyMap()
) {
    val offlineBookIds: Set<String> get() = books.keys
}

class OfflineLibraryStore(private val context: Context) {

    private val appContext = context.applicationContext

    private fun offlineKey(userId: String) = stringPreferencesKey("offline_books_v1_$userId")

    fun observeOfflineState(userId: String): Flow<OfflineLibraryState> {
        return appContext.offlineLibraryDataStore.data.map { prefs ->
            if (userId.isBlank()) {
                OfflineLibraryState()
            } else {
                decodeState(prefs[offlineKey(userId)])
            }
        }
    }

    fun getOfflineBookDir(userId: String, bookId: String): File =
        File(appContext.filesDir, "offline_books/$userId/$bookId")

    fun getOfflinePdfFile(userId: String, bookId: String): File =
        File(getOfflineBookDir(userId, bookId), "book.pdf")

    fun getOfflineCoverFile(userId: String, bookId: String): File =
        File(getOfflineBookDir(userId, bookId), "cover.png")

    fun getOfflinePagesTextFile(userId: String, bookId: String): File =
        File(getOfflineBookDir(userId, bookId), "pages_text.txt")

    fun hasOfflinePdf(userId: String, bookId: String): Boolean {
        val file = getOfflinePdfFile(userId, bookId)
        return file.exists() && file.length() > 0L
    }

    suspend fun prepareOfflineBook(
        userId: String,
        book: BookItem,
        pdfStorage: PdfStorageManager
    ): Result<OfflineCachedBook> = withContext(Dispatchers.IO) {
        if (userId.isBlank() || book.id.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Invalid user or book ID."))
        }
        runCatching {
            val destDir = getOfflineBookDir(userId, book.id).apply { mkdirs() }
            val offlinePdf = getOfflinePdfFile(userId, book.id)
            val primaryPdf = pdfStorage.getPdfFile(userId, book.id)

            val sourcePdf = when {
                primaryPdf.exists() && primaryPdf.length() > 0L -> primaryPdf
                offlinePdf.exists() && offlinePdf.length() > 0L -> offlinePdf
                else -> error("PDF file is not on this device yet. Link the PDF first.")
            }

            if (sourcePdf.absolutePath != offlinePdf.absolutePath) {
                val tempPdf = File(destDir, "book.pdf.tmp")
                sourcePdf.copyTo(tempPdf, overwrite = true)
                if (offlinePdf.exists()) offlinePdf.delete()
                if (!tempPdf.renameTo(offlinePdf)) {
                    tempPdf.copyTo(offlinePdf, overwrite = true)
                    tempPdf.delete()
                }
            }

            // Preserve cover artwork in offline folder
            val primaryCover = pdfStorage.getCoverFile(userId, book.id)
            val offlineCover = getOfflineCoverFile(userId, book.id)
            if (primaryCover.exists() && primaryCover.length() > 0L) {
                primaryCover.copyTo(offlineCover, overwrite = true)
            }

            // Pre-extract text per page so offline Audio Play, summaries, and text tools work without network
            val extractedPages = extractAllPagesText(offlinePdf)
            val textFile = getOfflinePagesTextFile(userId, book.id)
            if (extractedPages.isNotEmpty()) {
                val sb = StringBuilder()
                extractedPages.forEach { (pageIdx, pageText) ->
                    sb.append(pageIdx).append('|').append(escapeField(pageText)).append('\n')
                }
                textFile.writeText(sb.toString())
            } else if (textFile.exists()) {
                textFile.delete()
            }

            val totalBytes = offlinePdf.length() +
                (offlineCover.takeIf { it.exists() }?.length() ?: 0L) +
                (textFile.takeIf { it.exists() }?.length() ?: 0L)

            val cachedRecord = OfflineCachedBook.fromBookItem(
                book = book.copy(userId = userId),
                cachedAtMillis = System.currentTimeMillis(),
                cachedPagesTextCount = extractedPages.size,
                offlineBundleBytes = totalBytes
            )

            appContext.offlineLibraryDataStore.edit { prefs ->
                val cur = decodeState(prefs[offlineKey(userId)])
                val nextMap = cur.books.toMutableMap()
                nextMap[book.id] = cachedRecord
                prefs[offlineKey(userId)] = encodeState(OfflineLibraryState(nextMap))
            }

            cachedRecord
        }
    }

    suspend fun removeOfflineBook(userId: String, bookId: String) = withContext(Dispatchers.IO) {
        if (userId.isBlank() || bookId.isBlank()) return@withContext
        appContext.offlineLibraryDataStore.edit { prefs ->
            val cur = decodeState(prefs[offlineKey(userId)])
            if (!cur.books.containsKey(bookId)) return@edit
            val nextMap = cur.books.toMutableMap()
            nextMap.remove(bookId)
            if (nextMap.isEmpty()) {
                prefs.remove(offlineKey(userId))
            } else {
                prefs[offlineKey(userId)] = encodeState(OfflineLibraryState(nextMap))
            }
        }
        runCatching { getOfflineBookDir(userId, bookId).deleteRecursively() }
    }

    suspend fun syncCachedBookMetadata(userId: String, remoteBooks: List<BookItem>) {
        if (userId.isBlank() || remoteBooks.isEmpty()) return
        val remoteById = remoteBooks.associateBy { it.id }
        appContext.offlineLibraryDataStore.edit { prefs ->
            val cur = decodeState(prefs[offlineKey(userId)])
            if (cur.books.isEmpty()) return@edit
            var changed = false
            val nextMap = cur.books.toMutableMap()
            for ((bookId, existing) in cur.books) {
                val remote = remoteById[bookId] ?: continue
                val updated = existing.copy(
                    title = remote.title,
                    author = remote.author,
                    pageCount = remote.totalPagesInt,
                    currentPage = remote.currentPageInt,
                    coverColorHex = remote.coverColorHex,
                    fileName = remote.fileName,
                    fileSizeBytes = remote.fileSizeBytes,
                    favorite = remote.favorite,
                    completed = remote.completed,
                    archived = remote.archived,
                    categoryName = remote.resolvedCategory.name,
                    summary = remote.summary ?: existing.summary,
                    summaryLanguage = remote.summaryLanguage ?: existing.summaryLanguage
                )
                if (updated != existing) {
                    nextMap[bookId] = updated
                    changed = true
                }
            }
            if (changed) {
                prefs[offlineKey(userId)] = encodeState(OfflineLibraryState(nextMap))
            }
        }
    }

    suspend fun updateOfflineProgress(
        userId: String,
        bookId: String,
        currentPage: Int,
        completed: Boolean,
        category: BookCategory
    ) {
        if (userId.isBlank() || bookId.isBlank()) return
        appContext.offlineLibraryDataStore.edit { prefs ->
            val cur = decodeState(prefs[offlineKey(userId)])
            val existing = cur.books[bookId] ?: return@edit
            val maxPage = (existing.pageCount - 1).coerceAtLeast(0)
            val safePage = currentPage.coerceIn(0, maxPage)
            val nextMap = cur.books.toMutableMap()
            nextMap[bookId] = existing.copy(
                currentPage = safePage,
                completed = completed,
                categoryName = category.name
            )
            prefs[offlineKey(userId)] = encodeState(OfflineLibraryState(nextMap))
        }
    }

    suspend fun readCachedPageText(userId: String, bookId: String, pageIndex: Int): String? =
        withContext(Dispatchers.IO) {
            val file = getOfflinePagesTextFile(userId, bookId)
            if (!file.exists() || file.length() == 0L) return@withContext null
            runCatching {
                val prefix = "$pageIndex|"
                file.bufferedReader().useLines { lines ->
                    lines.firstOrNull { it.startsWith(prefix) }
                        ?.substringAfter('|')
                        ?.let { unescapeField(it) }
                        ?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()
        }

    private fun extractAllPagesText(pdfFile: File): Map<Int, String> {
        return runCatching {
            PDFBoxResourceLoader.init(appContext)
            val result = linkedMapOf<Int, String>()
            PDDocument.load(pdfFile).use { doc ->
                val total = doc.numberOfPages.coerceAtMost(MAX_CACHED_TEXT_PAGES)
                val stripper = PDFTextStripper().apply { sortByPosition = true }
                for (pageIdx in 0 until total) {
                    stripper.startPage = pageIdx + 1
                    stripper.endPage = pageIdx + 1
                    val raw = runCatching { stripper.getText(doc) }.getOrDefault("")
                    val clean = LocalPdfTextExtractor.normalizeForSpeech(raw)
                    if (clean.isNotBlank()) {
                        result[pageIdx] = clean
                    }
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val MAX_CACHED_TEXT_PAGES = 400

        fun canOpenBook(
            isOnline: Boolean,
            isMarkedOffline: Boolean,
            hasLocalOrOfflinePdf: Boolean
        ): Boolean {
            if (!hasLocalOrOfflinePdf) return false
            return isOnline || isMarkedOffline
        }

        fun mergeBooksWithOfflineCache(
            remoteBooks: List<BookItem>?,
            offlineBooks: List<BookItem>
        ): List<BookItem> {
            if (remoteBooks == null) return offlineBooks
            if (offlineBooks.isEmpty()) return remoteBooks
            val remoteIds = remoteBooks.map { it.id }.toSet()
            val missingFromRemote = offlineBooks.filter { it.id !in remoteIds }
            return remoteBooks + missingFromRemote
        }

        fun formatOfflineSize(bytes: Long): String {
            if (bytes <= 0L) return "Cached"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return "${kb.toInt().coerceAtLeast(1)} KB"
            val mb = kb / 1024.0
            return String.format(Locale.US, "%.1f MB", mb)
        }

        fun encodeState(state: OfflineLibraryState): String {
            val sb = StringBuilder()
            state.books.values.forEach { item ->
                sb.append("O|")
                    .append(escapeField(item.bookId)).append('|')
                    .append(escapeField(item.userId)).append('|')
                    .append(escapeField(item.title)).append('|')
                    .append(escapeField(item.author)).append('|')
                    .append(item.pageCount).append('|')
                    .append(item.currentPage).append('|')
                    .append(escapeField(item.coverColorHex)).append('|')
                    .append(escapeField(item.fileName)).append('|')
                    .append(item.fileSizeBytes).append('|')
                    .append(if (item.favorite) "1" else "0").append('|')
                    .append(if (item.completed) "1" else "0").append('|')
                    .append(if (item.archived) "1" else "0").append('|')
                    .append(escapeField(item.categoryName)).append('|')
                    .append(escapeField(item.summary.orEmpty())).append('|')
                    .append(escapeField(item.summaryLanguage.orEmpty())).append('|')
                    .append(item.cachedAtMillis).append('|')
                    .append(item.cachedPagesTextCount).append('|')
                    .append(item.offlineBundleBytes)
                    .append('\n')
            }
            return sb.toString()
        }

        fun decodeState(raw: String?): OfflineLibraryState {
            if (raw.isNullOrBlank()) return OfflineLibraryState()
            return runCatching {
                val map = linkedMapOf<String, OfflineCachedBook>()
                for (line in raw.lineSequence()) {
                    if (line.isBlank()) continue
                    val parts = line.split('|')
                    if (parts.firstOrNull() != "O" || parts.size < 19) continue
                    val bookId = unescapeField(parts[1]).takeIf { it.isNotBlank() } ?: continue
                    val userId = unescapeField(parts[2])
                    val title = unescapeField(parts[3]).ifBlank { "Untitled Book" }
                    val author = unescapeField(parts[4]).ifBlank { "Unknown Author" }
                    val pageCount = (parts[5].toIntOrNull() ?: 1).coerceAtLeast(1)
                    val currentPage = (parts[6].toIntOrNull() ?: 0).coerceIn(0, pageCount - 1)
                    val coverHex = unescapeField(parts[7]).ifBlank { "#1D2D44" }
                    val fileName = unescapeField(parts[8]).ifBlank { "book.pdf" }
                    val fileSize = (parts[9].toLongOrNull() ?: 0L).coerceAtLeast(0L)
                    val favorite = parts[10] == "1"
                    val completed = parts[11] == "1"
                    val archived = parts[12] == "1"
                    val categoryName = unescapeField(parts[13]).ifBlank { BookCategory.READING.name }
                    val summary = unescapeField(parts[14]).takeIf { it.isNotBlank() }
                    val summaryLang = unescapeField(parts[15]).takeIf { it.isNotBlank() }
                    val cachedAt = parts[16].toLongOrNull() ?: 0L
                    val textCount = (parts[17].toIntOrNull() ?: 0).coerceAtLeast(0)
                    val bundleBytes = (parts[18].toLongOrNull() ?: 0L).coerceAtLeast(0L)

                    map[bookId] = OfflineCachedBook(
                        bookId = bookId,
                        userId = userId,
                        title = title,
                        author = author,
                        pageCount = pageCount,
                        currentPage = currentPage,
                        coverColorHex = coverHex,
                        fileName = fileName,
                        fileSizeBytes = fileSize,
                        favorite = favorite,
                        completed = completed,
                        archived = archived,
                        categoryName = categoryName,
                        summary = summary,
                        summaryLanguage = summaryLang,
                        cachedAtMillis = cachedAt,
                        cachedPagesTextCount = textCount,
                        offlineBundleBytes = bundleBytes
                    )
                }
                OfflineLibraryState(map)
            }.getOrDefault(OfflineLibraryState())
        }

        private fun escapeField(value: String): String =
            value.replace("%", "%25")
                .replace("|", "%7C")
                .replace("\n", "%0A")
                .replace("\r", "%0D")

        private fun unescapeField(value: String): String =
            value.replace("%0D", "\r")
                .replace("%0A", "\n")
                .replace("%7C", "|")
                .replace("%25", "%")
    }
}

class NetworkConnectivityObserver(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager = runCatching {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    private val _isOnline = MutableStateFlow(checkCurrentlyConnected())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var callback: ConnectivityManager.NetworkCallback? = null

    fun start() {
        val cm = connectivityManager ?: return
        _isOnline.value = checkCurrentlyConnected()
        if (callback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = checkCurrentlyConnected()
            }

            override fun onLost(network: Network) {
                _isOnline.value = checkCurrentlyConnected()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                _isOnline.value = checkCurrentlyConnected()
            }
        }
        callback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    fun stop() {
        val cb = callback ?: return
        callback = null
        runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
    }

    private fun checkCurrentlyConnected(): Boolean {
        val cm = connectivityManager ?: return true
        return runCatching {
            val active = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }
}
