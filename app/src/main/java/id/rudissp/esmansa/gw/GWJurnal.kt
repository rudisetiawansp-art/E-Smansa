package id.rudissp.esmansa.gw

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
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
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONArray

data class JurnalGWModel(
    val id: String,
    val tanggal: String,
    val nama: String,
    val topik: String,
    val bentuk: String,
    val tinjut: String,
    val catatan: String,
    val foto: String
)

class GWJurnal : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val jurnalListMaster = mutableStateListOf<JurnalGWModel>()
    private val jurnalListTampil = mutableStateListOf<JurnalGWModel>()
    private var isLoading by mutableStateOf(false)
    private var isRefreshing by mutableStateOf(false)
    private var namaGuru = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", Context.MODE_PRIVATE)
        namaGuru = prefs.getString("namalengkap", "") ?: ""

        loaddata()

        setContent {
            AppTheme {
                GWJurnalScreen(
                    namaGuru = namaGuru,
                    listJurnal = jurnalListTampil,
                    isLoading = isLoading,
                    isRefreshing = isRefreshing,
                    onBackClick = { finish() },
                    onRefresh = { loaddata() },
                    onAddClick = {
                        startActivity(Intent(this, TambahJurnalGW::class.java))
                        finish()
                    },
                    onItemClick = { item ->
                        val intent = Intent(this, TambahJurnalGW::class.java).apply {
                            putExtra("id", item.id)
                            putExtra("tanggal", item.tanggal)
                            putExtra("nama", item.nama)
                            putExtra("topik", item.topik)
                            putExtra("bentuk", item.bentuk)
                            putExtra("tinjut", item.tinjut)
                            putExtra("catatan", item.catatan)
                            putExtra("foto", item.foto)
                            putExtra("mode", "editmode")
                        }
                        startActivity(intent)
                    },
                    onDeleteClick = { item, index ->
                        deleteJurnal(item.id, index)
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
        loaddata()
    }

    private fun loaddata() {
        val username = prefs.getString("username", "") ?: ""
        val url = AppConstants.GET_JURNALGW + "?wali=" + username

        isLoading = true
        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoading = false
            isRefreshing = false
            try {
                val dataArray = JSONArray(response)
                val tempMaster = mutableListOf<JurnalGWModel>()
                for (i in 0 until dataArray.length()) {
                    val obj = dataArray.getJSONObject(i)
                    tempMaster.add(
                        JurnalGWModel(
                            id = obj.optString("id", ""),
                            tanggal = obj.optString("tanggal", ""),
                            nama = obj.optString("nama", ""),
                            topik = obj.optString("topik", ""),
                            bentuk = obj.optString("bentuk", ""),
                            tinjut = obj.optString("tinjut", ""),
                            catatan = obj.optString("catatan", ""),
                            foto = obj.optString("foto", "")
                        )
                    )
                }
                jurnalListMaster.clear()
                jurnalListMaster.addAll(tempMaster)
                jurnalListTampil.clear()
                jurnalListTampil.addAll(tempMaster)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal memproses data", Toast.LENGTH_SHORT).show()
            }
        }, {
            isLoading = false
            isRefreshing = false
            Toast.makeText(this, "Gagal memuat data", Toast.LENGTH_LONG).show()
        })

        Volley.newRequestQueue(this).add(request)
    }

    private fun filterData(query: String) {
        val filtered = if (query.isBlank()) {
            jurnalListMaster
        } else {
            jurnalListMaster.filter {
                it.nama.contains(query, ignoreCase = true) ||
                        it.topik.contains(query, ignoreCase = true) ||
                        it.tanggal.contains(query, ignoreCase = true)
            }
        }
        jurnalListTampil.clear()
        jurnalListTampil.addAll(filtered)
    }

    private fun deleteJurnal(id: String, position: Int) {
        val user = prefs.getString("username", "") ?: ""
        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.DELETE_JURNALGW

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                if (response.trim() == "success") {
                    if (position in jurnalListTampil.indices) {
                        val removed = jurnalListTampil[position]
                        jurnalListTampil.removeAt(position)
                        jurnalListMaster.remove(removed)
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
                return mutableMapOf(
                    "id" to id,
                    "wali" to user
                )
            }
        }
        queue.add(request)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GWJurnalScreen(
    namaGuru: String,
    listJurnal: List<JurnalGWModel>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (JurnalGWModel) -> Unit,
    onDeleteClick: (JurnalGWModel, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            // M3 Expressive Dynamic SearchBar as TopBar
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
                            placeholder = { Text("Cari siswa, topik, atau tanggal...") },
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
                    // Overlay pencarian
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (listJurnal.isEmpty() && searchQuery.isNotBlank()) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Jurnal tidak ditemukan",
                                        color = scheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        } else {
                            items(listJurnal) { item ->
                                ListItem(
                                    headlineContent = { Text(item.nama, fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text("Topik: ${item.topik}") },
                                    leadingContent = {
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.secondaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = scheme.onSecondaryContainer,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        searchActive = false
                                        onItemClick(item)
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
                    text = { Text("Tambah Jurnal", fontWeight = FontWeight.Bold) },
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
                // HeroCard
                item {
                    HeroCard(namaGuru = namaGuru, totalJurnal = listJurnal.size)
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
                            text = "Daftar Jurnal (${listJurnal.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                    }
                }

                if (isLoading && listJurnal.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LoadingInd()
                        }
                    }
                } else if (listJurnal.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada data Jurnal",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(listJurnal) { index, item ->
                        JurnalGWCardItem(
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

@Composable
fun HeroCard(namaGuru: String, totalJurnal: Int) {
    val scheme = MaterialTheme.colorScheme

    // Expressive Hero Card dengan radius 32.dp
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.primaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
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
                        text = "Jurnal Guru Wali",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = namaGuru.ifEmpty { "Pendampingan Siswa" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Assignment,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Tonal Chip for Total Count
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = scheme.surface,
                modifier = Modifier.wrapContentWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = totalJurnal.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Jurnal Tercatat",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
fun JurnalGWCardItem(
    item: JurnalGWModel,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Jurnal") },
            text = { Text("Yakin akan menghapus jurnal pendampingan siswa \"${item.nama}\"?") },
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

    // Menggunakan ElevatedCard dengan Expressive corner radius (24.dp)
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
                .padding(16.dp), // Padding diperbesar agar tidak sesak
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubcomposeAsyncImage(
                model = item.foto,
                contentDescription = item.nama,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceVariant),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingInd(modifier = Modifier.size(24.dp))
                    }
                }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.tanggal,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.nama,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )
                Text(
                    text = item.topik,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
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