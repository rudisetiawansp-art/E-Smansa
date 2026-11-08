package id.rudissp.esmansa.metu

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import java.io.Serializable
import java.text.SimpleDateFormat
import java.util.*

data class Izinv2Model(
    val id: String = "",
    val nis: String = "",
    val nama: String = "",
    val kelas: String = "",
    val jam1: String = "",
    val jam2: String = "",
    val guru: String = "",
    val alasan: String = "",
    val tanggal: String = "",
    val foto: String = ""
) : Serializable

class Izinv2 : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val listMaster = mutableStateListOf<Izinv2Model>()
    private val listTampil = mutableStateListOf<Izinv2Model>()
    private var isLoading by mutableStateOf(false)
    private var isRefreshing by mutableStateOf(false)
    private var namaGuru = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", Context.MODE_PRIVATE)
        namaGuru = prefs.getString("namalengkap", "") ?: ""

        loadData()

        setContent {
            AppTheme {
                Izinv2Screen(
                    namaGuru = namaGuru,
                    listIzin = listTampil,
                    isLoading = isLoading,
                    isRefreshing = isRefreshing,
                    onBackClick = { finish() },
                    onRefresh = { loadData() },
                    onAddClick = {
                        startActivity(Intent(this, Tambahizinv2::class.java))
                    },
                    onItemClick = { item ->
                        val intent = Intent(this, Tambahizinv2::class.java).apply {
                            putExtra("mode", "edit")
                            putExtra("izin", item)
                        }
                        startActivity(intent)
                    },
                    onDeleteClick = { item, index ->
                        deleteIzin(item.id, index)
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
        loadData()
    }

    private fun loadData() {
        isLoading = true
        val url = AppConstants.GET_IZINV2

        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoading = false
            isRefreshing = false
            try {
                val dataArray = JSONArray(response)
                val tempMaster = mutableListOf<Izinv2Model>()
                for (i in 0 until dataArray.length()) {
                    val obj = dataArray.getJSONObject(i)
                    tempMaster.add(
                        Izinv2Model(
                            id = obj.optString("id", ""),
                            nis = obj.optString("nis", ""),
                            nama = obj.optString("nama", ""),
                            kelas = obj.optString("kelas", ""),
                            jam1 = obj.optString("jam1", ""),
                            jam2 = obj.optString("jam2", ""),
                            guru = obj.optString("guru", ""),
                            alasan = obj.optString("alasan", ""),
                            tanggal = obj.optString("tanggal", ""),
                            foto = obj.optString("foto", "")
                        )
                    )
                }
                listMaster.clear()
                listMaster.addAll(tempMaster)
                listTampil.clear()
                listTampil.addAll(tempMaster)
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal memproses data izin", Toast.LENGTH_SHORT).show()
            }
        }, { error ->
            isLoading = false
            isRefreshing = false
            Toast.makeText(this, "Gagal memuat data: ${error.message}", Toast.LENGTH_SHORT).show()
        })

        Volley.newRequestQueue(this).add(request)
    }

    private fun filterData(query: String) {
        val filtered = if (query.isBlank()) {
            listMaster
        } else {
            listMaster.filter {
                it.nama.contains(query, ignoreCase = true) ||
                        it.nis.contains(query, ignoreCase = true) ||
                        it.kelas.contains(query, ignoreCase = true) ||
                        it.alasan.contains(query, ignoreCase = true) ||
                        it.tanggal.contains(query, ignoreCase = true)
            }
        }
        listTampil.clear()
        listTampil.addAll(filtered)
    }

    private fun deleteIzin(id: String, position: Int) {
        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.HAPUS_IZINV2

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                if (response.trim() == "success" || response.contains("success")) {
                    if (position in listTampil.indices) {
                        val removed = listTampil[position]
                        listTampil.removeAt(position)
                        listMaster.remove(removed)
                    }
                    Toast.makeText(this, "Data izin berhasil dihapus", Toast.LENGTH_SHORT).show()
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
fun Izinv2Screen(
    namaGuru: String,
    listIzin: List<Izinv2Model>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (Izinv2Model) -> Unit,
    onDeleteClick: (Izinv2Model, Int) -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var searchActive by remember { mutableStateOf(false) }

    var selectedDateCalendar by remember { mutableStateOf<Calendar?>(null) }

    val datePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val cal = Calendar.getInstance()
            cal.set(year, month, dayOfMonth)
            selectedDateCalendar = cal
            val formattedDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
            onSearchQueryChange(formattedDate)
        },
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    )

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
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
                            placeholder = { Text("Cari nama, NIS, kelas, atau alasan...") },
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { datePicker.show() }) {
                                        Icon(
                                            Icons.Rounded.CalendarToday,
                                            contentDescription = "Filter Tanggal",
                                            tint = if (selectedDateCalendar != null) scheme.primary else scheme.onSurfaceVariant
                                        )
                                    }
                                    if (searchQuery.isNotEmpty() || selectedDateCalendar != null) {
                                        IconButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedDateCalendar = null
                                                onSearchQueryChange("")
                                            }
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Hapus Filter")
                                        }
                                    } else if (!searchActive) {
                                        Icon(Icons.Default.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
                                    }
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
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (listIzin.isEmpty() && searchQuery.isNotBlank()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Data izin tidak ditemukan",
                                        color = scheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        } else {
                            items(listIzin) { item ->
                                ListItem(
                                    headlineContent = { Text(item.nama, fontWeight = FontWeight.Bold) },
                                    supportingContent = { Text("Kelas ${item.kelas} | Jam: ${item.jam1} - ${item.jam2}") },
                                    leadingContent = {
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ExitToApp,
                                                contentDescription = null,
                                                tint = scheme.onPrimaryContainer,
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
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tambah Izin", fontWeight = FontWeight.Bold) },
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
                item {
                    Izinv2HeroCard(namaGuru = namaGuru, totalIzin = listIzin.size)
                }

                if (selectedDateCalendar != null) {
                    item {
                        val displayDate = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID")).format(selectedDateCalendar!!.time)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarToday,
                                        contentDescription = null,
                                        tint = scheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Filter Tanggal: $displayDate",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSecondaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        selectedDateCalendar = null
                                        searchQuery = ""
                                        onSearchQueryChange("")
                                    },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Hapus Filter",
                                        tint = scheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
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
                            text = "Daftar Izin Keluar (${listIzin.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface
                        )
                    }
                }

                if (isLoading && listIzin.isEmpty()) {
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
                } else if (listIzin.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tidak ada catatan izin keluar",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(listIzin) { index, item ->
                        Izinv2CardItem(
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
fun Izinv2HeroCard(namaGuru: String, totalIzin: Int) {
    val scheme = MaterialTheme.colorScheme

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
                        text = "Izin Keluar Siswa (v2)",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = namaGuru.ifEmpty { "Pencatatan Izin Keluar Sekolah" },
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
                            imageVector = Icons.Rounded.ExitToApp,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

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
                        text = totalIzin.toString(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Siswa Diizinkan",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
fun Izinv2CardItem(
    item: Izinv2Model,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus Izin Keluar") },
            text = { Text("Yakin akan menghapus izin keluar untuk siswa \"${item.nama}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("Ya, Hapus", color = scheme.error)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.tanggal,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = scheme.secondaryContainer
                    ) {
                        Text(
                            text = item.kelas,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = item.nama,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.AccessTime,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Jam: ${item.jam1} - ${item.jam2}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurfaceVariant
                    )
                }

                if (item.alasan.isNotBlank()) {
                    Text(
                        text = "Alasan: ${item.alasan}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                        text = { Text("Edit") },
                        onClick = {
                            showMenu = false
                            onClick()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Hapus", color = scheme.error) },
                        onClick = {
                            showMenu = false
                            showDeleteDialog = true
                        },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = scheme.error) }
                    )
                }
            }
        }
    }
}
