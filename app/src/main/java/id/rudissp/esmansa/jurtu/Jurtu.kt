package id.rudissp.esmansa.jurtu

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class JurtuModel(
    val id: String,
    val nama: String,
    val tanggal: String,
    val jam1: String,
    val jam2: String,
    val rincian: String,
    val foto: String
)

class Jurtu : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val jurtuListMaster = mutableStateListOf<JurtuModel>()
    private val jurtuListTampil = mutableStateListOf<JurtuModel>()
    private var isLoading by mutableStateOf(false)
    private var isRefreshing by mutableStateOf(false)
    private var currentUser = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        currentUser = prefs.getString("namalengkap", "") ?: ""

        getData()

        setContent {
            AppTheme {
                JurtuScreen(
                    currentUser = currentUser,
                    listJurtu = jurtuListTampil,
                    isLoading = isLoading,
                    isRefreshing = isRefreshing,
                    onBackClick = { finish() },
                    onRefresh = { getData() },
                    onAddClick = {
                        startActivity(Intent(this, TambahJurtu::class.java))
                        finish()
                    },
                    onItemClick = { item ->
                        val intent = Intent(this, TambahJurtu::class.java).apply {
                            putExtra("id", item.id)
                            putExtra("nama", item.nama)
                            putExtra("tanggal", item.tanggal)
                            putExtra("jam1", item.jam1)
                            putExtra("jam2", item.jam2)
                            putExtra("rincian", item.rincian)
                            putExtra("foto", item.foto)
                            putExtra("mode", "editmode")
                        }
                        startActivity(intent)
                    },
                    onDeleteClick = { item, index ->
                        hapusJurtu(item.id, index)
                    },
                    onSearchQueryChange = { query ->
                        filterData(query)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        getData()
    }

    private fun getData() {
        val url = AppConstants.GET_JURTU + "?nama=$currentUser"
        isLoading = true
        jurtuListMaster.clear()
        jurtuListTampil.clear()

        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoading = false
            isRefreshing = false
            try {
                val dataArray = JSONArray(response)
                val jsonList = ArrayList<JSONObject>()
                for (i in 0 until dataArray.length()) {
                    jsonList.add(dataArray.getJSONObject(i))
                }

                jsonList.sortWith(Comparator { obj1, obj2 ->
                    val tgl1 = obj1.optString("tanggal", "")
                    val tgl2 = obj2.optString("tanggal", "")
                    val compareTanggal = tgl1.compareTo(tgl2)
                    if (compareTanggal != 0) {
                        compareTanggal
                    } else {
                        val jamAwal1 = obj1.optString("jam1", "")
                        val jamAwal2 = obj2.optString("jam1", "")
                        jamAwal1.compareTo(jamAwal2)
                    }
                })

                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val outputFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
                val tempMaster = mutableListOf<JurtuModel>()

                for (item in jsonList) {
                    val rawTanggal = item.optString("tanggal", "")
                    var tanggalIndonesia = rawTanggal
                    try {
                        val parsedDate = inputFormat.parse(rawTanggal)
                        if (parsedDate != null) {
                            tanggalIndonesia = outputFormat.format(parsedDate)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    val rawJam1 = item.optString("jam1", "")
                    val rawJam2 = item.optString("jam2", "")
                    val jam1TanpaDetik = if (rawJam1.length >= 5) rawJam1.substring(0, 5) else rawJam1
                    val jam2TanpaDetik = if (rawJam2.length >= 5) rawJam2.substring(0, 5) else rawJam2

                    tempMaster.add(
                        JurtuModel(
                            id = item.optString("id", ""),
                            nama = item.optString("nama", ""),
                            tanggal = tanggalIndonesia,
                            jam1 = jam1TanpaDetik,
                            jam2 = jam2TanpaDetik,
                            rincian = item.optString("kegiatan", ""),
                            foto = item.optString("foto", "")
                        )
                    )
                }
                jurtuListMaster.clear()
                jurtuListMaster.addAll(tempMaster)
                jurtuListTampil.clear()
                jurtuListTampil.addAll(tempMaster)

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal memproses data", Toast.LENGTH_SHORT).show()
            }
        }, {
            isLoading = false
            isRefreshing = false
            Toast.makeText(this, "Gagal memuat data", Toast.LENGTH_SHORT).show()
        })

        Volley.newRequestQueue(this).add(request)
    }

    private fun filterData(query: String) {
        val filtered = if (query.isBlank()) {
            jurtuListMaster
        } else {
            jurtuListMaster.filter {
                it.rincian.contains(query, ignoreCase = true) ||
                        it.tanggal.contains(query, ignoreCase = true) ||
                        it.nama.contains(query, ignoreCase = true)
            }
        }
        jurtuListTampil.clear()
        jurtuListTampil.addAll(filtered)
    }

    private fun hapusJurtu(id: String, position: Int) {
        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.HAPUS_JURTU

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                if (response.trim() == "success") {
                    if (position in jurtuListTampil.indices) {
                        val removed = jurtuListTampil[position]
                        jurtuListTampil.removeAt(position)
                        jurtuListMaster.remove(removed)
                    }
                    Toast.makeText(this, "Data berhasil dihapus", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Gagal hapus: $response", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }) {
            override fun getParams(): MutableMap<String, String> {
                return mutableMapOf("id" to id)
            }
        }
        queue.add(request)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JurtuScreen(
    currentUser: String,
    listJurtu: List<JurtuModel>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (JurtuModel) -> Unit,
    onDeleteClick: (JurtuModel, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            // M3 Expressive SearchBar sebagai AppBar dinamis
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (searchActive) 0.dp else 16.dp,
                        vertical = if (searchActive) 0.dp else 8.dp
                    )
            ) {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = searchQuery,
                            onQueryChange = {
                                searchQuery = it
                                onSearchQueryChange(it)
                            },
                            onSearch = { searchActive = false },
                            expanded = searchActive,
                            onExpandedChange = { searchActive = it },
                            placeholder = { Text("Cari rincian kegiatan...") },
                            leadingIcon = {
                                if (searchActive) {
                                    IconButton(onClick = {
                                        searchActive = false
                                        searchQuery = ""
                                        onSearchQueryChange("")
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Tutup pencarian")
                                    }
                                } else {
                                    IconButton(onClick = onBackClick) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                                    }
                                }
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchQuery = ""
                                        onSearchQueryChange("")
                                    }) {
                                        Icon(Icons.Default.Close, contentDescription = "Hapus")
                                    }
                                } else if (!searchActive) {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                                }
                            }
                        )
                    },
                    expanded = searchActive,
                    onExpandedChange = { searchActive = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = SearchBarDefaults.colors(
                        containerColor = scheme.surfaceContainerHigh
                    )
                ) {
                    // Daftar Hasil Pencarian (List Biasa)
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(listJurtu) { item ->
                            ListItem(
                                headlineContent = { Text(item.rincian, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(item.tanggal) },
                                leadingContent = {
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.secondaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Assignment,
                                            contentDescription = null,
                                            tint = scheme.onSecondaryContainer,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        searchActive = false
                                        onItemClick(item)
                                    }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = scheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!searchActive) {
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tambah Jurnal", fontWeight = FontWeight.Bold) },
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    shape = RoundedCornerShape(28.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface)
        ) {
            if (isLoading && listJurtu.isEmpty()) {
                ExpressiveLoadingView(message = "Memuat jurnal kegiatan...")
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (listJurtu.isEmpty()) {
                        EmptyJurtuView(
                            title = "Belum Ada Kegiatan",
                            description = "Jurnal kegiatan Tendik masih kosong. Tekan tombol Tambah untuk membuat catatan baru."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp)
                        ) {
                            item {
                                Text(
                                    text = "Jurnal $currentUser",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = scheme.onSurface,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }

                            itemsIndexed(listJurtu, key = { _, item -> item.id }) { index, item ->
                                JurtuCardItem(
                                    item = item,
                                    onClick = { onItemClick(item) },
                                    onDelete = { onDeleteClick(item, index) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JurtuCardItem(
    item: JurtuModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Jurnal", fontWeight = FontWeight.Bold) },
            text = { Text("Apakah Anda yakin ingin menghapus data kegiatan ini?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Hapus", color = scheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Foto Thumbnail
                val imageUrl = AppConstants.BASE_URL + item.foto
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = item.nama,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                )

                Spacer(modifier = Modifier.width(16.dp))

                // Detail Teks
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.rincian,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = item.nama,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Menu Opsi
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu", tint = scheme.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Hapus Jurnal", color = scheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = scheme.error) },
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))

            // Footer Waktu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primaryContainer
                ) {
                    Text(
                        text = item.tanggal,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "Jam ${item.jam1} - ${item.jam2}",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ExpressiveLoadingView(
    message: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loading infinite transition")
    val animatedProgress = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "loading progress"
    )
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = scheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier.size(88.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LoadingInd() // Asumsi komponen ini sudah di-import dari id.rudissp.esmansa.loading
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyJurtuView(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
        shape = RoundedCornerShape(32.dp),
        color = scheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Assignment,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ================= PREVIEW COMPOSABLES ================= //

@Preview(showBackground = true, name = "Jurtu Screen - With Data")
@Composable
fun JurtuScreenPreview() {
    val dummyData = listOf(
        JurtuModel(
            id = "1",
            nama = "Budi Santoso",
            tanggal = "25 Oktober 2026",
            jam1 = "08:00",
            jam2 = "10:00",
            rincian = "Memperbaiki jaringan WiFi di Lab Komputer",
            foto = ""
        ),
        JurtuModel(
            id = "2",
            nama = "Budi Santoso",
            tanggal = "26 Oktober 2026",
            jam1 = "13:00",
            jam2 = "15:00",
            rincian = "Instalasi proyektor baru di ruang rapat utama",
            foto = ""
        )
    )

    AppTheme {
        JurtuScreen(
            currentUser = "Budi Santoso",
            listJurtu = dummyData,
            isLoading = false,
            isRefreshing = false,
            onBackClick = {},
            onRefresh = {},
            onAddClick = {},
            onItemClick = {},
            onDeleteClick = { _, _ -> },
            onSearchQueryChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Jurtu Screen - Empty Data")
@Composable
fun JurtuScreenEmptyPreview() {
    AppTheme {
        JurtuScreen(
            currentUser = "Budi Santoso",
            listJurtu = emptyList(),
            isLoading = false,
            isRefreshing = false,
            onBackClick = {},
            onRefresh = {},
            onAddClick = {},
            onItemClick = {},
            onDeleteClick = { _, _ -> },
            onSearchQueryChange = {}
        )
    }
}