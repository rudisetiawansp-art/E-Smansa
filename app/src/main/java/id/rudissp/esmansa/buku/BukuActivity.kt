package id.rudissp.esmansa.buku

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONException
import org.json.JSONObject

data class BukuModel(
    val nobuku: String,
    val tanggalbeli: String,
    val penerbit: String,
    val harga: String,
    val sumberdana: String,
    val jenis: String,
    val judul: String,
    val penulis: String,
    val jumlah: String,
    val fotoDepan: String,
    val fotoSamping: String
)

class BukuActivity : ComponentActivity() {

    private val listBukuMaster = mutableStateListOf<BukuModel>()
    private val listBukuTampil = mutableStateListOf<BukuModel>()
    private var isLoading by mutableStateOf(false)
    private var isRefreshing by mutableStateOf(false)

    private val urlApiTampil = AppConstants.GET_BUKU

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        loadDataBuku()

        setContent {
            AppTheme {
                BukuScreen(
                    listBuku = listBukuTampil,
                    isLoading = isLoading,
                    isRefreshing = isRefreshing,
                    onBackClick = { finish() },
                    onRefresh = { loadDataBuku() },
                    onAddClick = {
                        startActivity(Intent(this, TambahBuku::class.java))
                        finish()
                    },
                    onItemClick = { buku ->
                        val intent = Intent(this, TambahBuku::class.java).apply {
                            putExtra("nobuku", buku.nobuku)
                            putExtra("judul", buku.judul)
                            putExtra("penulis", buku.penulis)
                            putExtra("jumlah", buku.jumlah)
                            putExtra("foto_depan", buku.fotoDepan)
                            putExtra("foto_samping", buku.fotoSamping)
                            putExtra("tanggalbeli", buku.tanggalbeli)
                            putExtra("penerbit", buku.penerbit)
                            putExtra("harga", buku.harga)
                            putExtra("sumberdana", buku.sumberdana)
                            putExtra("jenis", buku.jenis)
                            putExtra("mode", "editmode")
                        }
                        startActivity(intent)
                    },
                    onDeleteClick = { buku, index ->
                        hapusbuku(buku.nobuku, index)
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
        loadDataBuku()
    }

    private fun loadDataBuku() {
        isLoading = true
        listBukuMaster.clear()
        listBukuTampil.clear()

        val stringRequest = StringRequest(
            Request.Method.GET, urlApiTampil,
            { response ->
                isLoading = false
                isRefreshing = false
                try {
                    val jsonObject = JSONObject(response)
                    val status = jsonObject.getBoolean("status")

                    if (status) {
                        val jsonArray = jsonObject.getJSONArray("data")
                        val tempMaster = ArrayList<BukuModel>()
                        for (i in 0 until jsonArray.length()) {
                            val dataObj = jsonArray.getJSONObject(i)
                            val buku = BukuModel(
                                nobuku = dataObj.optString("nobuku", ""),
                                tanggalbeli = dataObj.optString("tanggalbeli", ""),
                                penerbit = dataObj.optString("penerbit", ""),
                                harga = dataObj.optString("harga", ""),
                                sumberdana = dataObj.optString("sumberdana", ""),
                                jenis = dataObj.optString("jenis", ""),
                                judul = dataObj.optString("judul", ""),
                                penulis = dataObj.optString("penulis", ""),
                                jumlah = dataObj.optString("jumlah", ""),
                                fotoDepan = dataObj.optString("foto_depan", ""),
                                fotoSamping = dataObj.optString("foto_samping", "")
                            )
                            tempMaster.add(buku)
                        }
                        listBukuMaster.clear()
                        listBukuMaster.addAll(tempMaster)
                        listBukuTampil.clear()
                        listBukuTampil.addAll(tempMaster)
                    } else {
                        val pesan = jsonObject.optString("pesan", "Gagal memuat data")
                        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error parsing data JSON", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoading = false
                isRefreshing = false
                Toast.makeText(this, "Error koneksi: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )

        Volley.newRequestQueue(this).add(stringRequest)
    }

    private fun filterData(query: String) {
        val filteredList = if (query.isBlank()) {
            listBukuMaster
        } else {
            listBukuMaster.filter {
                it.judul.contains(query, ignoreCase = true) ||
                        it.penulis.contains(query, ignoreCase = true) ||
                        it.nobuku.contains(query, ignoreCase = true)
            }
        }
        listBukuTampil.clear()
        listBukuTampil.addAll(filteredList)
    }

    private fun hapusbuku(nobuku: String, position: Int) {
        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.HAPUS_BUKU

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                try {
                    val jsonObject = JSONObject(response)
                    val status = jsonObject.optString("status")

                    if (status == "success") {
                        if (position in listBukuTampil.indices) {
                            val removed = listBukuTampil[position]
                            listBukuTampil.removeAt(position)
                            listBukuMaster.remove(removed)
                        }
                        val message = jsonObject.optString("message", "Data berhasil dihapus")
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    } else {
                        val message = jsonObject.optString("message", "Gagal menghapus data")
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    Toast.makeText(this, "Gagal memproses respons server", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                Toast.makeText(this, "Error koneksi: ${error.message}", Toast.LENGTH_SHORT).show()
            }) {
            override fun getParams(): MutableMap<String, String> {
                return mutableMapOf("nobuku" to nobuku)
            }
        }
        queue.add(request)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BukuScreen(
    listBuku: List<BukuModel>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (BukuModel) -> Unit,
    onDeleteClick: (BukuModel, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            // Header SearchBar dinamis standar Expressive Design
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
                            placeholder = { Text("Cari buku, penulis, atau nomor...") },
                            leadingIcon = {
                                if (searchActive) {
                                    IconButton(onClick = {
                                        searchActive = false
                                        searchQuery = ""
                                        onSearchQueryChange("")
                                    }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Tutup")
                                    }
                                } else {
                                    IconButton(onClick = onBackClick) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                                    }
                                }
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            onSearchQueryChange("")
                                        }
                                    ) {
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
                    // Overlay Hasil Pencarian Saat SearchBar Active
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (listBuku.isEmpty() && searchQuery.isNotBlank()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Buku tidak ditemukan",
                                        color = scheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        } else {
                            items(listBuku) { buku ->
                                ListItem(
                                    headlineContent = { Text(buku.judul, fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text("Penulis: ${buku.penulis}") },
                                    leadingContent = {
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.secondaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Book,
                                                contentDescription = null,
                                                tint = scheme.onSecondaryContainer,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        searchActive = false
                                        onItemClick(buku)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !searchActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                // FAB dengan Expressive Radius (28.dp)
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Input Buku", fontWeight = FontWeight.Bold) },
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    shape = RoundedCornerShape(28.dp)
                )
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // HERO CARD: Ringkasan Data (Tampil jika pencarian tidak aktif / tidak menutupi layer)
                item {
                    BukuHeroCard(bukuList = listBuku)
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daftar Koleksi (${listBuku.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                    }
                }

                if (isLoading && listBuku.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                } else if (listBuku.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada data Buku",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(listBuku) { index, buku ->
                        BukuCardItem(
                            buku = buku,
                            onClick = { onItemClick(buku) },
                            onDelete = { onDeleteClick(buku, index) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BukuHeroCard(
    bukuList: List<BukuModel>,
    modifier: Modifier = Modifier
) {
    val totalJudul = bukuList.size
    // Kalkulasi jumlah total eksemplar
    val totalEksemplar = bukuList.sumOf { it.jumlah.toIntOrNull() ?: 0 }

    // Klasifikasi dinamis berdasarkan dataset
    val totalBOS = bukuList.count { it.sumberdana.contains("BOS", ignoreCase = true) || it.sumberdana.contains("B.O.S", ignoreCase = true) }
    val totalTeks = bukuList.count { it.jenis.contains("Teks", ignoreCase = true) || it.jenis.contains("Pelajaran", ignoreCase = true) }

    val scheme = MaterialTheme.colorScheme

    ElevatedCard(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.primaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ringkasan Perpustakaan",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Statistik koleksi buku SMAN 1",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Stat Chips Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipItem(
                        label = "Total Judul",
                        count = totalJudul,
                        icon = Icons.Rounded.LibraryBooks,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipItem(
                        label = "Eksemplar",
                        count = totalEksemplar,
                        icon = Icons.Rounded.Book,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipItem(
                        label = "Dana BOS",
                        count = totalBOS,
                        icon = Icons.Rounded.Payments,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipItem(
                        label = "Buku Teks",
                        count = totalTeks,
                        icon = Icons.Rounded.Class,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChipItem(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BukuCardItem(
    buku: BukuModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Buku") },
            text = { Text("Yakin akan menghapus buku \"${buku.judul}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // ElevatedCard dengan Expressive corner radius (24.dp)
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val imageUrl = "https://sman1sukorejo.sch.id/elgrassio/uploads/${buku.fotoDepan}"
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = buku.judul,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceVariant),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = buku.judul,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = buku.penulis.ifBlank { "Penulis tidak diketahui" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tonal Chips (Expressive Badges)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.secondaryContainer
                    ) {
                        Text(
                            text = "Eksemplar: ${buku.jumlah}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (buku.jenis.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.tertiaryContainer
                        ) {
                            Text(
                                text = buku.jenis,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = scheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu Lainnya",
                        tint = scheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Hapus") },
                        onClick = {
                            showMenu = false
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }
    }
}