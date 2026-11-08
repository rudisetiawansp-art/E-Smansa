package id.rudissp.esmansa.jurnal

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ==========================================
// 1. DATA MODELS
// ==========================================

data class JurnalKelasDetail(
    val jamke1: String,
    val jamke2: String,
    val nama: String,
    val mapel: String,
    val materi: String,
)

data class JurnalKelasGroup(
    val tanggal: String,
    val listDetail: List<JurnalKelasDetail>,
)

// ==========================================
// 2. ACTIVITY CONTROLLER
// ==========================================

class JurnalKelasActivity : ComponentActivity() {

    private val jurnalGroupedState = mutableStateListOf<JurnalKelasGroup>()
    private var isLoadingState = mutableStateOf(false)
    private var isRefreshingState = mutableStateOf(false)

    // Default tanggal: awal bulan berjalan s/d hari ini
    private val todayCal = Calendar.getInstance()
    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val todayStr = sdf.format(todayCal.time)
    private val startOfMonthStr = sdf.format(Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }.time)

    private var tglDariState = mutableStateOf(startOfMonthStr)
    private var tglSampaiState = mutableStateOf(todayStr)
    private var selectedKelasState = mutableStateOf("")

    private val daftarKelas = listOf(
        "X 1", "X 2", "X 3", "X 4", "X 5", "X 6", "X 7", "X 8", "X 9",
        "XI 1", "XI 2", "XI 3", "XI 4", "XI 5", "XI 6", "XI 7", "XI 8", "XI 9",
        "XII 1", "XII 2", "XII 3", "XII 4", "XII 5", "XII 6", "XII 7", "XII 8", "XII 9"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Cek jika kelas dikirim melalui intent
        intent.getStringExtra("kelas")?.let {
            if (it.isNotBlank()) {
                selectedKelasState.value = it
            }
        }

        if (selectedKelasState.value.isNotBlank() && tglDariState.value.isNotBlank() && tglSampaiState.value.isNotBlank()) {
            loadJurnalGrouped(selectedKelasState.value, tglDariState.value, tglSampaiState.value)
        }

        setContent {
            AppTheme {
                JurnalKelasScreen(
                    kelasList = daftarKelas,
                    jurnalGrouped = jurnalGroupedState,
                    isLoading = isLoadingState.value,
                    isRefreshing = isRefreshingState.value,
                    tglDari = tglDariState.value,
                    tglSampai = tglSampaiState.value,
                    selectedKelas = selectedKelasState.value,
                    onBackClick = { finish() },
                    onRefresh = {
                        if (selectedKelasState.value.isNotEmpty() && tglDariState.value.isNotEmpty() && tglSampaiState.value.isNotEmpty()) {
                            isRefreshingState.value = true
                            loadJurnalGrouped(selectedKelasState.value, tglDariState.value, tglSampaiState.value)
                        } else {
                            isRefreshingState.value = false
                        }
                    },
                    onSearchJurnalKelas = { kelas, dari, sampai ->
                        if (kelas.isNotEmpty() && dari.isNotEmpty() && sampai.isNotEmpty()) {
                            loadJurnalGrouped(kelas, dari, sampai)
                        } else {
                            Toast.makeText(this, "Lengkapi data pencarian (Kelas dan Tanggal)", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTglDariChange = { tglDariState.value = it },
                    onTglSampaiChange = { tglSampaiState.value = it },
                    onSelectedKelasChange = { selectedKelasState.value = it }
                )
            }
        }
    }

    private fun loadJurnalGrouped(kelasDipilih: String, tglAwal1: String, tglAkhir1: String) {
        isLoadingState.value = true
        val url = AppConstants.GET_JURNAL_KELAS

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                isLoadingState.value = false
                isRefreshingState.value = false
                try {
                    val trimmed = response.trim()
                    jurnalGroupedState.clear()

                    val mapTanggal = linkedMapOf<String, MutableList<JurnalKelasDetail>>()

                    fun parseDetails(jsonArray: JSONArray) {
                        for (i in 0 until jsonArray.length()) {
                            val obj = jsonArray.getJSONObject(i)
                            val tanggal = obj.optString("tanggal", "")
                            val detail = JurnalKelasDetail(
                                jamke1 = obj.optString("jamke1", ""),
                                jamke2 = obj.optString("jamke2", ""),
                                nama = obj.optString("nama", ""),
                                mapel = obj.optString("mapel", ""),
                                materi = obj.optString("materi", "")
                            )

                            if (mapTanggal.containsKey(tanggal)) {
                                mapTanggal[tanggal]?.add(detail)
                            } else {
                                mapTanggal[tanggal] = mutableListOf(detail)
                            }
                        }
                    }

                    if (trimmed.startsWith("[")) {
                        val jsonArray = JSONArray(trimmed)
                        parseDetails(jsonArray)
                    } else if (trimmed.startsWith("{")) {
                        val jsonObj = JSONObject(trimmed)
                        if (jsonObj.optString("status") == "success" && jsonObj.has("data")) {
                            parseDetails(jsonObj.getJSONArray("data"))
                        }
                    }

                    for ((tanggal, details) in mapTanggal) {
                        jurnalGroupedState.add(JurnalKelasGroup(tanggal, details))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Gagal mengolah data jurnal", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoadingState.value = false
                isRefreshingState.value = false
                Toast.makeText(this, "Gagal memuat jurnal kelas: ${error.message}", Toast.LENGTH_SHORT).show()
                Log.e("JurnalError", error.toString())
            }
        ) {
            override fun getParams(): Map<String, String> = mapOf(
                "kelas" to kelasDipilih,
                "tgl_awal" to tglAwal1,
                "tgl_akhir" to tglAkhir1
            )
        }

        Volley.newRequestQueue(this).add(request)
    }
}

// ==========================================
// 3. UI SCREEN & COMPOSABLES
// ==========================================

@Composable
fun JurnalKelasScreen(
    kelasList: List<String>,
    jurnalGrouped: List<JurnalKelasGroup>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    tglDari: String,
    tglSampai: String,
    selectedKelas: String,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onSearchJurnalKelas: (kelas: String, dari: String, sampai: String) -> Unit,
    onTglDariChange: (String) -> Unit,
    onTglSampaiChange: (String) -> Unit,
    onSelectedKelasChange: (String) -> Unit,
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    val filteredJurnalGrouped = remember(textFieldState.text, jurnalGrouped) {
        val query = textFieldState.text.toString().trim()
        if (query.isBlank()) jurnalGrouped
        else jurnalGrouped.mapNotNull { group ->
            val filteredDetails = group.listDetail.filter { detail ->
                detail.nama.contains(query, ignoreCase = true) ||
                        detail.mapel.contains(query, ignoreCase = true) ||
                        detail.materi.contains(query, ignoreCase = true)
            }
            if (filteredDetails.isNotEmpty()) JurnalKelasGroup(group.tanggal, filteredDetails)
            else null
        }
    }

    val totalItems = remember(filteredJurnalGrouped) {
        filteredJurnalGrouped.sumOf { it.listDetail.size }
    }

    val filteredKelasList = remember(textFieldState.text, kelasList) {
        val query = textFieldState.text.toString().trim()
        if (query.isBlank()) kelasList
        else kelasList.filter { it.contains(query, ignoreCase = true) }
    }

    val heroTitle = remember(selectedKelas, tglDari, tglSampai) {
        if (selectedKelas.isNotBlank()) {
            if (tglDari.isNotBlank() && tglSampai.isNotBlank()) {
                "Kelas $selectedKelas ($tglDari s/d $tglSampai)"
            } else {
                "Kelas $selectedKelas"
            }
        } else {
            "Pilih kelas & rentang tanggal"
        }
    }

    val inputField = @Composable {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = {
                scope.launch { searchBarState.animateToCollapsed() }
            },
            placeholder = {
                Text(
                    text = if (selectedKelas.isNotBlank()) "Jurnal: Kelas $selectedKelas" else "Cari guru, mapel, materi, atau kelas...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                IconButton(
                    onClick = {
                        if (searchBarState.currentValue == SearchBarValue.Expanded) {
                            scope.launch { searchBarState.animateToCollapsed() }
                        } else {
                            onBackClick()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
            },
            trailingIcon = {
                if (textFieldState.text.isNotEmpty()) {
                    IconButton(onClick = { textFieldState.clearText() }) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus")
                    }
                } else if (searchBarState.currentValue != SearchBarValue.Expanded) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        )
    }

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            Surface(
                color = scheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    SearchBar(
                        state = searchBarState,
                        inputField = inputField,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SearchBarDefaults.colors(
                            containerColor = scheme.surfaceContainerHigh
                        )
                    )

                    ExpandedFullScreenSearchBar(
                        state = searchBarState,
                        inputField = inputField
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            if (jurnalGrouped.isNotEmpty() && filteredJurnalGrouped.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Hasil Jurnal (${filteredJurnalGrouped.sumOf { it.listDetail.size }})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                                filteredJurnalGrouped.forEach { group ->
                                    items(group.listDetail) { detail ->
                                        ListItem(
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
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    scope.launch { searchBarState.animateToCollapsed() }
                                                },
                                            content = {
                                                Text(
                                                    detail.materi,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            supportingContent = {
                                                Text("${detail.nama} • ${detail.mapel} (${formatTanggalIndo(group.tanggal)})")
                                            }
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            color = scheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Pilih Kelas",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            items(filteredKelasList) { kelasItem ->
                                ListItem(
                                    leadingContent = {
                                        Surface(
                                            shape = CircleShape,
                                            color = scheme.tertiaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.School,
                                                contentDescription = null,
                                                tint = scheme.onTertiaryContainer,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectedKelasChange(kelasItem)
                                            if (tglDari.isNotBlank() && tglSampai.isNotBlank()) {
                                                onSearchJurnalKelas(kelasItem, tglDari, tglSampai)
                                            }
                                            textFieldState.clearText()
                                            scope.launch { searchBarState.animateToCollapsed() }
                                        },
                                    content = {
                                        Text(
                                            text = "Kelas $kelasItem",
                                            fontWeight = FontWeight.Bold
                                        )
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
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface)
        ) {
            if (isLoading && !isRefreshing) {
                ExpressiveLoadingView(message = "Memproses data pencarian...")
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            JurnalKelasHeroSummaryCard(
                                title = heroTitle,
                                jurnalGrouped = filteredJurnalGrouped,
                                onOpenSearch = {
                                    scope.launch { searchBarState.animateToExpanded() }
                                }
                            )
                        }

                        item {
                            JurnalKelasFilterCard(
                                kelasList = kelasList,
                                tglDari = tglDari,
                                tglSampai = tglSampai,
                                selectedKelas = selectedKelas,
                                onTglDariChange = onTglDariChange,
                                onTglSampaiChange = onTglSampaiChange,
                                onSelectedKelasChange = onSelectedKelasChange,
                                onSearch = { onSearchJurnalKelas(selectedKelas, tglDari, tglSampai) }
                            )
                        }

                        item {
                            Text(
                                text = "Daftar Jurnal Kelas ($totalItems)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        if (filteredJurnalGrouped.isEmpty()) {
                            item {
                                EmptyJurnalView(
                                    title = if (selectedKelas.isBlank()) "Pilih Kelas" else "Jurnal Belum Ada",
                                    description = if (selectedKelas.isBlank())
                                        "Pilih rentang tanggal dan nama kelas di atas lalu tekan tombol 'Terapkan Filter' untuk menampilkan jurnal."
                                    else
                                        "Tidak ada catatan jurnal untuk kelas $selectedKelas pada rentang tanggal tersebut."
                                )
                            }
                        } else {
                            filteredJurnalGrouped.forEach { group ->
                                item(key = "header_${group.tanggal}") {
                                    JurnalKelasDateHeader(tanggal = group.tanggal)
                                }
                                items(group.listDetail) { detail ->
                                    JurnalKelasDetailItem(detail = detail)
                                }
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hero Card Expressive untuk Ringkasan Jurnal Kelas (Acuan JadwalV2)
 */
@Composable
fun JurnalKelasHeroSummaryCard(
    title: String,
    jurnalGrouped: List<JurnalKelasGroup>,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalHari = jurnalGrouped.size
    val totalKBM = remember(jurnalGrouped) {
        jurnalGrouped.sumOf { group ->
            group.listDetail.sumOf { detail ->
                val j1 = detail.jamke1.toIntOrNull() ?: 1
                val j2 = detail.jamke2.toIntOrNull() ?: j1
                maxOf(1, j2 - j1 + 1)
            }
        }
    }
    val scheme = MaterialTheme.colorScheme

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.primaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Jurnal Kelas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onOpenSearch() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Total Hari",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalHari Hari",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = scheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Jam KBM",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalKBM Jam",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JurnalKelasFilterCard(
    kelasList: List<String>,
    tglDari: String,
    tglSampai: String,
    selectedKelas: String,
    onTglDariChange: (String) -> Unit,
    onTglSampaiChange: (String) -> Unit,
    onSelectedKelasChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expandedKelasMenu by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                onDateSelected(selectedDate)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Pencarian Jurnal Kelas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = tglDari,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tanggal Dari") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker(onTglDariChange) }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = "Pilih Tanggal Dari")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker(onTglDariChange) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outline
                    )
                )

                OutlinedTextField(
                    value = tglSampai,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Sampai") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker(onTglSampaiChange) }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = "Pilih Tanggal Sampai")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showDatePicker(onTglSampaiChange) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outline
                    )
                )
            }

            ExposedDropdownMenuBox(
                expanded = expandedKelasMenu,
                onExpandedChange = { expandedKelasMenu = !expandedKelasMenu }
            ) {
                OutlinedTextField(
                    value = selectedKelas,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Pilih Kelas") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedKelasMenu) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(16.dp)
                )

                ExposedDropdownMenu(
                    expanded = expandedKelasMenu,
                    onDismissRequest = { expandedKelasMenu = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    kelasList.forEach { kelas ->
                        DropdownMenuItem(
                            text = { Text(kelas) },
                            onClick = {
                                onSelectedKelasChange(kelas)
                                expandedKelasMenu = false
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onSearch,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary
                )
            ) {
                Icon(Icons.Default.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Terapkan Filter", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun JurnalKelasDateHeader(
    tanggal: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CalendarToday,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = formatTanggalIndo(tanggal),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = scheme.primary
        )
    }
}

@Composable
fun JurnalKelasDetailItem(
    detail: JurnalKelasDetail,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }

                    Text(
                        text = detail.nama,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.secondaryContainer
                ) {
                    Text(
                        text = "Jam ${detail.jamke1}-${detail.jamke2}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = detail.mapel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )

                Text(
                    text = detail.materi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun JurnalKelasScreenPreview() {
    AppTheme {
        val mockGroup = listOf(
            JurnalKelasGroup(
                tanggal = "2026-06-10",
                listDetail = listOf(
                    JurnalKelasDetail("1", "2", "Dra. Ani", "Matematika", "Trigonometri Dasar")
                )
            )
        )
        JurnalKelasScreen(
            kelasList = listOf("X 1", "X 2"),
            jurnalGrouped = mockGroup,
            isLoading = false,
            isRefreshing = false,
            tglDari = "2026-06-01",
            tglSampai = "2026-06-10",
            selectedKelas = "X 1",
            onBackClick = {},
            onRefresh = {},
            onSearchJurnalKelas = { _, _, _ -> },
            onTglDariChange = {},
            onTglSampaiChange = {},
            onSelectedKelasChange = {}
        )
    }
}
