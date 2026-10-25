package id.rudissp.esmansa.buku

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object BukuStorageManager {

    private const val FOLDER_NAME = "buku_offline"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    /**
     * Membuka koneksi HTTP dengan mengikuti pengalihan (redirect 301/302/303/307/308) secara otomatis antar domain.
     */
    private fun openConnectionWithRedirects(
        initialUrl: String,
        maxRedirects: Int = 5,
        connectTimeout: Int = 15000,
        readTimeout: Int = 60000
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects < maxRedirects) {
            val url = URL(currentUrl)
            val conn = url.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.connectTimeout = connectTimeout
            conn.readTimeout = readTimeout
            conn.connect()

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrEmpty()) {
                    throw Exception("Redirect tanpa header Location")
                }
                currentUrl = if (location.startsWith("http://") || location.startsWith("https://")) {
                    location
                } else {
                    URL(url, location).toString()
                }
                redirects++
            } else {
                return conn
            }
        }
        throw Exception("Terlalu banyak redirect (melebihi $maxRedirects)")
    }

    /**
     * Mendapatkan direktori penyimpanan lokal buku offline di internal storage.
     */
    fun getBukuDir(context: Context): File {
        val dir = File(context.filesDir, FOLDER_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Menghasilkan nama file yang unik dan aman dari slug atau URL buku.
     */
    fun getFileName(slug: String, pdfUrl: String): String {
        val cleanSlug = slug.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return if (cleanSlug.isNotEmpty()) {
            "buku_$cleanSlug.pdf"
        } else {
            val hash = md5(pdfUrl)
            "buku_$hash.pdf"
        }
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return BigInteger(1, md.digest(input.toByteArray())).toString(16).padStart(32, '0')
    }

    /**
     * Memeriksa apakah file adalah dokumen PDF yang valid.
     */
    fun isValidPdf(file: File?): Boolean {
        if (file == null || !file.exists() || file.length() < 100) return false
        return try {
            file.inputStream().use { input ->
                val bufferSize = minOf(file.length().toInt(), 1024)
                val header = ByteArray(bufferSize)
                val bytesRead = input.read(header)
                if (bytesRead < 5) return false
                val headerString = String(header, 0, bytesRead, Charsets.ISO_8859_1)
                headerString.contains("%PDF-")
            }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Memeriksa apakah file buku sudah pernah diunduh dan tersimpan di lokal.
     */
    fun isBookDownloaded(context: Context, slug: String, pdfUrl: String): Boolean {
        val file = getDownloadedFile(context, slug, pdfUrl)
        return file != null && isValidPdf(file)
    }

    /**
     * Mengembalikan file buku lokal jika tersedia, atau null jika belum diunduh.
     */
    fun getDownloadedFile(context: Context, slug: String, pdfUrl: String): File? {
        if (slug.isNotBlank()) {
            val cleanSlug = slug.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileBySlug = File(getBukuDir(context), "buku_$cleanSlug.pdf")
            if (fileBySlug.exists()) {
                if (isValidPdf(fileBySlug)) {
                    return fileBySlug
                } else {
                    fileBySlug.delete()
                }
            }
        }
        if (pdfUrl.isNotBlank()) {
            val fileName = getFileName(slug, pdfUrl)
            val fileByUrl = File(getBukuDir(context), fileName)
            if (fileByUrl.exists()) {
                if (isValidPdf(fileByUrl)) {
                    return fileByUrl
                } else {
                    fileByUrl.delete()
                }
            }
        }
        return null
    }

    /**
     * Mendapatkan ukuran file buku lokal dalam byte (0 jika belum diunduh).
     */
    fun getDownloadedFileSize(context: Context, slug: String, pdfUrl: String): Long {
        val file = getDownloadedFile(context, slug, pdfUrl)
        return file?.length() ?: 0L
    }

    /**
     * Menghapus file buku dan metadatanya dari penyimpanan lokal.
     */
    fun deleteDownloadedBook(context: Context, slug: String, pdfUrl: String): Boolean {
        val fileName = getFileName(slug, pdfUrl)
        val file = File(getBukuDir(context), fileName)
        val tempFile = File(getBukuDir(context), "$fileName.tmp")
        if (tempFile.exists()) {
            tempFile.delete()
        }

        val cleanSlug = slug.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        if (cleanSlug.isNotEmpty()) {
            val fileBySlug = File(getBukuDir(context), "buku_$cleanSlug.pdf")
            if (fileBySlug.exists()) fileBySlug.delete()

            val metaFile = File(getBukuDir(context), "meta_$cleanSlug.json")
            if (metaFile.exists()) metaFile.delete()

            val coverFile = File(getBukuDir(context), "cover_$cleanSlug.jpg")
            if (coverFile.exists()) coverFile.delete()
        }

        return if (file.exists()) file.delete() else true
    }

    /**
     * Mengunduh gambar sampul buku secara lokal agar tersedia secara offline.
     */
    suspend fun downloadCoverImage(context: Context, slug: String, coverUrl: String): String = withContext(Dispatchers.IO) {
        if (coverUrl.isBlank() || coverUrl == "null" || slug.isBlank()) return@withContext coverUrl
        val cleanSlug = slug.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val coverFile = File(getBukuDir(context), "cover_$cleanSlug.jpg")

        if (coverFile.exists() && coverFile.length() > 0) {
            return@withContext coverFile.absolutePath
        }

        if (!coverUrl.startsWith("http://") && !coverUrl.startsWith("https://")) {
            return@withContext coverUrl
        }

        var conn: HttpURLConnection? = null
        try {
            conn = openConnectionWithRedirects(coverUrl, maxRedirects = 5, connectTimeout = 10000, readTimeout = 15000)
            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                conn.inputStream.use { input ->
                    coverFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (coverFile.exists() && coverFile.length() > 0) {
                    return@withContext coverFile.absolutePath
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            conn?.disconnect()
        }
        return@withContext coverUrl
    }

    /**
     * Menyimpan metadata buku ke file JSON lokal saat buku diunduh/diakses.
     */
    fun saveBookMetadata(context: Context, item: BukuItem) {
        if (item.slug.isBlank()) return
        val cleanSlug = item.slug.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val metaFile = File(getBukuDir(context), "meta_$cleanSlug.json")
        val coverFile = File(getBukuDir(context), "cover_$cleanSlug.jpg")

        val finalCoverUrl = if (coverFile.exists() && coverFile.length() > 0) {
            coverFile.absolutePath
        } else {
            item.coverUrl
        }

        try {
            val json = JSONObject().apply {
                put("slug", item.slug)
                put("judul", item.judul)
                put("kategori", item.kategori)
                put("kurikulum", item.kurikulum)
                put("jenjang", item.jenjang)
                put("penulis", item.penulis)
                put("coverUrl", finalCoverUrl)
                put("unduhUrl", item.unduhUrl)
            }
            metaFile.writeText(json.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Mengambil daftar semua buku yang sudah tersimpan di penyimpanan lokal beserta metadatanya.
     */
    fun getDownloadedBooks(context: Context): List<BukuItem> {
        val dir = getBukuDir(context)
        val files = dir.listFiles() ?: return emptyList()
        val pdfFiles = files.filter { it.isFile && it.name.startsWith("buku_") && it.name.endsWith(".pdf") && isValidPdf(it) }

        val result = mutableListOf<BukuItem>()
        for (pdf in pdfFiles) {
            val cleanSlug = pdf.name.removePrefix("buku_").removeSuffix(".pdf")
            val metaFile = File(dir, "meta_$cleanSlug.json")
            val coverFile = File(dir, "cover_$cleanSlug.jpg")

            val localCoverPath = if (coverFile.exists() && coverFile.length() > 0) coverFile.absolutePath else ""

            fun formatCleanTitle(slug: String): String {
                return slug.replace("_", " ").replace("-", " ")
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() } }
            }

            if (metaFile.exists()) {
                try {
                    val json = JSONObject(metaFile.readText())
                    var cover = json.optString("coverUrl", "")
                    if (localCoverPath.isNotEmpty()) {
                        cover = localCoverPath
                    }

                    var judul = json.optString("judul", "")
                    if (judul.isEmpty() || (judul.startsWith("Buku ") && judul.contains(cleanSlug))) {
                        judul = formatCleanTitle(cleanSlug)
                    }

                    result.add(
                        BukuItem(
                            slug = json.optString("slug", cleanSlug),
                            judul = judul,
                            kategori = json.optString("kategori", ""),
                            kurikulum = json.optString("kurikulum", ""),
                            jenjang = json.optString("jenjang", ""),
                            penulis = json.optString("penulis", ""),
                            coverUrl = cover,
                            unduhUrl = json.optString("unduhUrl", "")
                        )
                    )
                } catch (e: Exception) {
                    result.add(
                        BukuItem(
                            slug = cleanSlug,
                            judul = formatCleanTitle(cleanSlug),
                            kategori = "",
                            kurikulum = "",
                            jenjang = "",
                            penulis = "",
                            coverUrl = localCoverPath,
                            unduhUrl = ""
                        )
                    )
                }
            } else {
                result.add(
                    BukuItem(
                        slug = cleanSlug,
                        judul = formatCleanTitle(cleanSlug),
                        kategori = "",
                        kurikulum = "",
                        jenjang = "",
                        penulis = "",
                        coverUrl = localCoverPath,
                        unduhUrl = ""
                    )
                )
            }
        }
        return result
    }

    /**
     * Menghitung total ukuran file yang diunduh dalam byte.
     */
    fun getTotalCacheSize(context: Context): Long {
        val dir = getBukuDir(context)
        var totalSize = 0L
        val files = dir.listFiles() ?: return 0L
        for (f in files) {
            if (f.isFile && (f.name.endsWith(".pdf") || f.name.endsWith(".jpg"))) {
                totalSize += f.length()
            }
        }
        return totalSize
    }

    /**
     * Menghitung jumlah buku yang sudah tersimpan secara offline.
     */
    fun getDownloadedBookCount(context: Context): Int {
        val dir = getBukuDir(context)
        val files = dir.listFiles() ?: return 0
        return files.count { it.isFile && it.name.startsWith("buku_") && it.name.endsWith(".pdf") && it.length() > 0 }
    }

    /**
     * Menghapus semua file buku dan sampul yang tersimpan di penyimpanan lokal.
     */
    fun clearAllCache(context: Context): Boolean {
        val dir = getBukuDir(context)
        val files = dir.listFiles() ?: return true
        var success = true
        for (f in files) {
            if (f.isFile) {
                if (!f.delete()) {
                    success = false
                }
            }
        }
        return success
    }

    /**
     * Mengunduh file buku dari [pdfUrl] dan menyimpannya secara permanen ke [FOLDER_NAME].
     */
    suspend fun downloadBook(
        context: Context,
        slug: String,
        pdfUrl: String,
        onProgress: (progress: Float, currentBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val fileName = getFileName(slug, pdfUrl)
        val targetFile = File(getBukuDir(context), fileName)

        // Jika sudah ada dan valid, langsung kembalikan
        if (targetFile.exists() && isValidPdf(targetFile)) {
            return@withContext Result.success(targetFile)
        } else if (targetFile.exists()) {
            targetFile.delete()
        }

        val tempFile = File(getBukuDir(context), "$fileName.tmp")
        var connection: HttpURLConnection? = null

        try {
            connection = openConnectionWithRedirects(pdfUrl, maxRedirects = 5, connectTimeout = 15000, readTimeout = 60000)

            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK || responseCode == HttpURLConnection.HTTP_PARTIAL) {
                val fileLength = connection.contentLengthLong

                connection.inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var total: Long = 0
                        var count: Int

                        while (input.read(buffer).also { count = it } != -1) {
                            total += count
                            output.write(buffer, 0, count)

                            if (fileLength > 0) {
                                val progress = total.toFloat() / fileLength.toFloat()
                                withContext(Dispatchers.Main) {
                                    onProgress(progress, total, fileLength)
                                }
                            } else {
                                withContext(Dispatchers.Main) {
                                    onProgress(-1f, total, 0L)
                                }
                            }
                        }
                    }
                }

                if (tempFile.renameTo(targetFile)) {
                    if (isValidPdf(targetFile)) {
                        Result.success(targetFile)
                    } else {
                        targetFile.delete()
                        Result.failure(Exception("File yang diunduh bukan dokumen PDF yang valid."))
                    }
                } else {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                    if (isValidPdf(targetFile)) {
                        Result.success(targetFile)
                    } else {
                        targetFile.delete()
                        Result.failure(Exception("File yang diunduh bukan dokumen PDF yang valid."))
                    }
                }
            } else {
                if (tempFile.exists()) tempFile.delete()
                Result.failure(Exception("Gagal mengunduh: HTTP $responseCode"))
            }
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(e)
        } finally {
            connection?.disconnect()
        }
    }

    /**
     * Format ukuran byte ke string readable (KB/MB).
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 MB"
        val mb = bytes / (1024f * 1024f)
        return if (mb < 0.1f) {
            val kb = bytes / 1024f
            String.format("%.1f KB", kb)
        } else {
            String.format("%.1f MB", mb)
        }
    }

    /**
     * Mengembalikan model gambar yang valid untuk Coil (File lokal jika tersedia, atau URL string).
     */
    fun getCoverModel(coverPathOrUrl: String): Any? {
        if (coverPathOrUrl.isBlank() || coverPathOrUrl == "null") return null
        if (coverPathOrUrl.startsWith("/") || coverPathOrUrl.startsWith("file://")) {
            val cleanPath = coverPathOrUrl.removePrefix("file://")
            val file = File(cleanPath)
            if (file.exists() && file.length() > 0) {
                return file
            }
        }
        return coverPathOrUrl
    }
}