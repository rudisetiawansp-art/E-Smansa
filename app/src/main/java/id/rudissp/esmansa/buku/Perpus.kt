package id.rudissp.esmansa.buku

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import id.rudissp.esmansa.VolleySingleton
import kotlinx.coroutines.delay
import org.json.JSONException
import kotlin.time.Duration.Companion.milliseconds

data class BukuItem(
    val slug: String,
    val judul: String,
    val kategori: String,
    val kurikulum: String,
    val jenjang: String,
    val penulis: String,
    val coverUrl: String,
    val unduhUrl: String
)

class Perpus : AppCompatActivity() {

    private var onlineBukuList by mutableStateOf<List<BukuItem>>(emptyList())
    private var isLoading by mutableStateOf(false)
    private var totalBuku by mutableStateOf(0)
    private var refreshTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                BukuScreen(
                    onlineBukuList = onlineBukuList,
                    isLoading = isLoading,
                    refreshTrigger = refreshTrigger,
                    onFetchOnlineData = { query, kategori ->
                        fetchDataBuku(query, kategori)
                    },
                    onCardClick = { slug ->
                        val intent = Intent(this@Perpus, DetailBukuActivity::class.java).apply {
                            putExtra("SLUG", slug)
                        }
                        startActivity(intent)
                    },
                    onReadClick = { url, slug, judul ->
                        val isDownloaded = BukuStorageManager.isBookDownloaded(this@Perpus, slug, url)
                        if (isDownloaded || (url.isNotEmpty() && url != "null") || slug.isNotEmpty()) {
                            val intent = Intent(this@Perpus, BacaActivity::class.java).apply {
                                putExtra("PDF_URL", url)
                                putExtra("SLUG", slug)
                                putExtra("JUDUL_BUKU", judul)
                            }
                            startActivity(intent)
                        } else {
                            Toast.makeText(this@Perpus, "File buku tidak tersedia", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTrigger++
    }

    private fun fetchDataBuku(query: String, kategori: String) {
        isLoading = true
        val limit = if (query.isEmpty() && kategori.isEmpty()) 20 else 100
        var url = AppConstants.BUKUONLINE + "/api/katalog?limit=" + limit

        if (query.isNotBlank()) url += "&q=${Uri.encode(query.trim())}"
        if (kategori.isNotBlank()) url += "&kategori=${Uri.encode(kategori)}"

        val queue = VolleySingleton.getInstance(this).requestQueue
        val jsonObjectRequest = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                isLoading = false
                val newList = mutableListOf<BukuItem>()
                try {
                    totalBuku = response.optInt("total", 0)
                    val hasilArray = response.getJSONArray("hasil")
                    for (i in 0 until hasilArray.length()) {
                        val item = hasilArray.getJSONObject(i)
                        val bukuItem = BukuItem(
                            slug = item.optString("slug", ""),
                            judul = item.optString("judul", ""),
                            kategori = item.optString("kategori", ""),
                            kurikulum = item.optString("kurikulum", ""),
                            jenjang = item.optString("jenjang", ""),
                            penulis = item.optString("penulis", ""),
                            coverUrl = item.optString("cover_url", ""),
                            unduhUrl = item.optString("unduh_url", "")
                        )
                        newList.add(bukuItem)

                        // Simpan metadata lokal jika buku ini sudah terunduh di HP
                        if (BukuStorageManager.isBookDownloaded(this, bukuItem.slug, bukuItem.unduhUrl)) {
                            BukuStorageManager.saveBookMetadata(this, bukuItem)
                        }
                    }
                    onlineBukuList = newList
                } catch (e: JSONException) {
                    Log.e("JSON_ERROR", "Error parsing data SIBI: ${e.message}")
                }
            },
            {
                isLoading = false
                Toast.makeText(this, "Gagal mengambil data katalog online", Toast.LENGTH_SHORT).show()
            }
        )

        jsonObjectRequest.tag = "BUKU_REQUEST"
        queue.cancelAll("BUKU_REQUEST")
        queue.add(jsonObjectRequest)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BukuScreen(
    onlineBukuList: List<BukuItem>,
    isLoading: Boolean,
    refreshTrigger: Int,
    onFetchOnlineData: (String, String) -> Unit,
    onCardClick: (String) -> Unit,
    onReadClick: (url: String, slug: String, judul: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // State untuk Search Bar & Online Catalog Search
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var selectedOnlineKategori by remember { mutableStateOf("") }

    // State untuk Offline / Downloaded Books (Tampilan Awal)
    var downloadedBooks by remember { mutableStateOf<List<BukuItem>>(emptyList()) }
    var selectedOfflineKategori by remember { mutableStateOf("") }
    var offlineFilterQuery by remember { mutableStateOf("") }

    // Storage dialog state
    var showStorageDialog by remember { mutableStateOf(false) }
    var totalCacheSize by remember { mutableLongStateOf(0L) }
    var downloadedCount by remember { mutableIntStateOf(0) }

    val kategoriList = listOf(
        Pair("", "Semua"),
        Pair("teks", "Buku Teks"),
        Pair("nonteks", "Nonteks"),
        Pair("modul", "Modul Ajar"),
        Pair("sastra", "Sastra")
    )

    // Muat ulang daftar buku offline saat ada perubahan/resume
    LaunchedEffect(refreshTrigger, showStorageDialog) {
        downloadedBooks = BukuStorageManager.getDownloadedBooks(context)
        totalCacheSize = BukuStorageManager.getTotalCacheSize(context)
        downloadedCount = downloadedBooks.size
    }

    // Trigger online search ketika user aktif mencari di katalog online
    LaunchedEffect(searchQuery, selectedOnlineKategori, isSearchActive) {
        if (isSearchActive) {
            delay(500.milliseconds)
            onFetchOnlineData(searchQuery, selectedOnlineKategori)
        }
    }

    // Filter daftar buku offline untuk tampilan awal
    val filteredOfflineList = remember(downloadedBooks, selectedOfflineKategori, offlineFilterQuery) {
        downloadedBooks.filter { item ->
            val matchKategori = selectedOfflineKategori.isEmpty() || item.kategori.contains(selectedOfflineKategori, ignoreCase = true)
            val matchQuery = offlineFilterQuery.isEmpty() ||
                    item.judul.contains(offlineFilterQuery, ignoreCase = true) ||
                    item.penulis.contains(offlineFilterQuery, ignoreCase = true) ||
                    item.jenjang.contains(offlineFilterQuery, ignoreCase = true)
            matchKategori && matchQuery
        }
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text("Penyimpanan Offline", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total buku tersimpan: $downloadedCount", style = MaterialTheme.typography.bodyMedium)
                    Text("Ruang terpakai: ${BukuStorageManager.formatFileSize(totalCacheSize)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Buku disimpan di perangkat agar dapat dibaca tanpa internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                if (downloadedCount > 0) {
                    Button(
                        onClick = {
                            val cleared = BukuStorageManager.clearAllCache(context)
                            showStorageDialog = false
                            if (cleared) {
                                totalCacheSize = 0L
                                downloadedCount = 0
                                downloadedBooks = emptyList()
                                Toast.makeText(context, "Unduhan berhasil dihapus", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Gagal menghapus unduhan", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus Semua")
                    }
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showStorageDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            // Material 3 SearchBar ditaruh di AppBar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isSearchActive) 0.dp else 16.dp,
                        vertical = if (isSearchActive) 0.dp else 8.dp
                    )
            ) {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = {
                                keyboardController?.hide()
                                if (searchQuery.isNotBlank()) {
                                    onFetchOnlineData(searchQuery, selectedOnlineKategori)
                                }
                            },
                            expanded = isSearchActive,
                            onExpandedChange = { active ->
                                isSearchActive = active
                                if (active) {
                                    onFetchOnlineData(searchQuery, selectedOnlineKategori)
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "Cari di katalog online SIBI...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                if (isSearchActive) {
                                    IconButton(onClick = {
                                        isSearchActive = false
                                        searchQuery = ""
                                    }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tutup Pencarian")
                                    }
                                } else {
                                    IconButton(onClick = onBack) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                                    }
                                }
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus")
                                    }
                                } else if (!isSearchActive) {
                                    IconButton(onClick = { showStorageDialog = true }) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = "Kelola Penyimpanan",
                                            tint = if (downloadedCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        )
                    },
                    expanded = isSearchActive,
                    onExpandedChange = { active ->
                        isSearchActive = active
                        if (active) {
                            onFetchOnlineData(searchQuery, selectedOnlineKategori)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Isi SearchBar saat aktif (Hasil Pencarian Katalog Online)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Chips Kategori Online
                        Text(
                            text = "Kategori Katalog Online",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            kategoriList.forEach { (kode, label) ->
                                FilterChip(
                                    selected = selectedOnlineKategori == kode,
                                    onClick = { selectedOnlineKategori = kode },
                                    label = {
                                        Text(text = label, style = MaterialTheme.typography.labelMedium)
                                    },
                                    shape = CircleShape
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    LoadingIndicator(modifier = Modifier.size(36.dp))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text("Mencari di katalog online...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        } else if (onlineBukuList.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (searchQuery.isBlank()) "Cari Buku Online" else "Buku Tidak Ditemukan",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (searchQuery.isBlank()) "Ketik judul, penulis, atau kata kunci untuk mencari di katalog SIBI." else "Tidak ada hasil untuk '$searchQuery'. Coba kata kunci lain.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Hasil Pencarian Online (${onlineBukuList.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(onlineBukuList, key = { it.slug }) { item ->
                                    BukuCardItem(
                                        item = item,
                                        refreshTrigger = refreshTrigger,
                                        onCardClick = { onCardClick(item.slug) },
                                        onReadClick = { onReadClick(item.unduhUrl, item.slug, item.judul) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        // TAMPILAN AWAL (Buku yang Sudah Terunduh / Offline)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Hero Card Tampilan Awal (Buku Terunduh)
                item {
                    ExpressiveBukuOfflineHeroCard(
                        downloadedCount = downloadedCount,
                        totalCacheSize = totalCacheSize,
                        onSearchOnlineClick = { isSearchActive = true }
                    )
                }

                // 2. Filter Kategori untuk Buku Offline (Jika ada buku terunduh)
                if (downloadedBooks.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Local filter input untuk buku offline
                            OutlinedTextField(
                                value = offlineFilterQuery,
                                onValueChange = { offlineFilterQuery = it },
                                placeholder = { Text("Filter buku terunduh...", style = MaterialTheme.typography.bodyMedium) },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (offlineFilterQuery.isNotEmpty()) {
                                        IconButton(onClick = { offlineFilterQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                kategoriList.forEach { (kode, label) ->
                                    FilterChip(
                                        selected = selectedOfflineKategori == kode,
                                        onClick = { selectedOfflineKategori = kode },
                                        label = {
                                            Text(text = label, style = MaterialTheme.typography.labelMedium)
                                        },
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Daftar Buku Terunduh (Offline) / State Kosong
                if (downloadedBooks.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.CloudDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Belum Ada Buku Offline",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Buku yang kamu unduh dari katalog online akan tersimpan di sini dan dapat dibaca kapan saja tanpa jaringan internet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = { isSearchActive = true },
                                    shape = CircleShape
                                ) {
                                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cari Buku di Katalog Online")
                                }
                            }
                        }
                    }
                } else if (filteredOfflineList.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tidak ada buku terunduh yang cocok dengan filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "Buku Tersimpan (${filteredOfflineList.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    items(filteredOfflineList, key = { it.slug }) { item ->
                        BukuCardItem(
                            item = item,
                            refreshTrigger = refreshTrigger,
                            onCardClick = { onCardClick(item.slug) },
                            onReadClick = { onReadClick(item.unduhUrl, item.slug, item.judul) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveBukuOfflineHeroCard(
    downloadedCount: Int,
    totalCacheSize: Long,
    onSearchOnlineClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (downloadedCount > 0) "Offline Ready" else "Perpustakaan Digital",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Buku Offline",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (downloadedCount > 0)
                        "$downloadedCount buku tersimpan (${BukuStorageManager.formatFileSize(totalCacheSize)}) siap dibaca tanpa internet."
                    else
                        "Unduh buku favoritmu dari katalog online untuk dibaca tanpa jaringan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(56.dp)
                    .clickable(onClick = onSearchOnlineClick)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.LibraryBooks,
                        contentDescription = "Katalog Online",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BukuCardItem(
    item: BukuItem,
    refreshTrigger: Int,
    onCardClick: () -> Unit,
    onReadClick: () -> Unit
) {
    val context = LocalContext.current
    val isDownloaded = remember(item, refreshTrigger) {
        BukuStorageManager.isBookDownloaded(context, item.slug, item.unduhUrl)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onCardClick
            ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val coverModel = remember(item.coverUrl) {
                    BukuStorageManager.getCoverModel(item.coverUrl)
                }
                if (coverModel != null) {
                    SubcomposeAsyncImage(
                        model = coverModel,
                        contentDescription = "Cover ${item.judul}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp, 96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        loading = { Box(contentAlignment = Alignment.Center) { LoadingIndicator(modifier = Modifier.size(24.dp)) } },
                        error = { Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Book, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) } }
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(72.dp, 96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Book, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.judul,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (item.penulis.isNotEmpty()) item.penulis else "Penulis anonim",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.jenjang.isNotEmpty()) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                                Text(
                                    text = item.jenjang.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (isDownloaded) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Button(
                onClick = onReadClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                enabled = isDownloaded || (item.unduhUrl.isNotEmpty() && item.unduhUrl != "null"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isDownloaded) "Baca (Tersimpan)" else "Baca Buku",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
