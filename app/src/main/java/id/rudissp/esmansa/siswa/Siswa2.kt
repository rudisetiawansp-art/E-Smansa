package id.rudissp.esmansa.siswa

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import coil3.compose.AsyncImage
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URLEncoder
import kotlin.time.Duration.Companion.milliseconds

// Data model tetap sama
data class SiswaGW2(
    val id: String,
    val nama: String,
    val nis: String,
    val kelas: String,
    val wali: String,
    val foto: String,
    val pass: String,
    val nisn: String,
    val device_id: String
)

// OPTIMASI 1: Gunakan Immutable State untuk mencegah Compose bingung saat list berubah
data class SiswaScreenState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val currentMode: String = "siswa_saya",
    val groupedSiswa: Map<String, List<SiswaGW2>> = emptyMap(),
    val walikelasMap: Map<String, String> = emptyMap()
)

class Siswa2 : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val requestQueue by lazy { Volley.newRequestQueue(this) }

    // State UI Utama (Single Source of Truth)
    private var uiState by mutableStateOf(SiswaScreenState())

    // Data Global (Tanpa mempengaruhi UI secara langsung, hanya untuk Search)
    private var allSiswaCache by mutableStateOf<List<SiswaGW2>>(emptyList())
    private var sayawakel = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        sayawakel = prefs.getString("kelas", "")?.trim() ?: ""

        // Load awal
        loadData(uiState.currentMode)
        loadAllSiswa()

        setContent {
            AppTheme {
                SiswaScreen(
                    state = uiState,
                    allSiswaList = allSiswaCache,
                    sayawakel = sayawakel,
                    onBackClick = { finish() },
                    onRefresh = {
                        uiState = uiState.copy(isRefreshing = true)
                        loadData(uiState.currentMode, forceRefresh = true)
                        loadAllSiswa()
                    },
                    onModeChange = { mode ->
                        if (uiState.currentMode != mode) {
                            uiState = uiState.copy(
                                currentMode = mode,
                                isLoading = true,
                                groupedSiswa = emptyMap()
                            )
                            loadData(mode)
                        }
                    },
                    onStudentClick = { siswa ->
                        val intent = Intent(this@Siswa2, EditSiswa::class.java).apply {
                            putExtra("id", siswa.id)
                            putExtra("nis", siswa.nis)
                            putExtra("nama", siswa.nama)
                            putExtra("pass", siswa.pass)
                            putExtra("kelas", siswa.kelas)
                            putExtra("guruwali", siswa.wali)
                            putExtra("device_id", siswa.device_id)
                            putExtra("nisn", siswa.nisn)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (uiState.groupedSiswa.isEmpty() && !uiState.isLoading) {
            loadData(uiState.currentMode)
        }
    }

    private fun loadAllSiswa() {
        val request = StringRequest(
            Request.Method.GET, AppConstants.GET_SISWA,
            { response ->
                lifecycleScope.launch(Dispatchers.Default) {
                    val parsedData = parseSiswaJson(response)
                    withContext(Dispatchers.Main) { // Kembalikan ke Main Thread untuk update State
                        allSiswaCache = parsedData
                    }
                }
            },
            { /* Ignore silent error for background sync */ }
        )
        request.retryPolicy = DefaultRetryPolicy(
            0,
            DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )
        requestQueue.add(request)
    }

    private fun loadData(mode: String, forceRefresh: Boolean = false) {
        val namalengkap = prefs.getString("namalengkap", "")?.trim() ?: ""
        val waliEncoded = URLEncoder.encode(namalengkap, "UTF-8")
        val kelasEncoded = URLEncoder.encode(sayawakel, "UTF-8")

        val url = when (mode) {
            "siswa_saya" -> "${AppConstants.GETSISWABYWALI}?guruwali=$waliEncoded"
            "siswa_perwalian" -> "${AppConstants.GETSISWABYWAKEL}?kelas=$kelasEncoded"
            else -> AppConstants.GET_SISWA
        }

        val request = StringRequest(
            Request.Method.GET, url,
            { response ->
                lifecycleScope.launch(Dispatchers.Default) {
                    try {
                        val tempList = parseSiswaJson(response)
                        // OPTIMASI 3: Grouping dilakukan di Background Thread, BUKAN di Composable
                        val grouped =
                            tempList.groupBy { it.kelas.ifBlank { "Lainnya" } }.toSortedMap()

                        if (uiState.walikelasMap.isNotEmpty() && !forceRefresh) {
                            withContext(Dispatchers.Main) {
                                uiState = uiState.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    groupedSiswa = grouped
                                )
                            }
                        } else {
                            fetchAllWalikelas { walikelasMap ->
                                uiState = uiState.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    groupedSiswa = grouped,
                                    walikelasMap = walikelasMap
                                )
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            uiState = uiState.copy(isLoading = false, isRefreshing = false)
                            e.printStackTrace()
                        }
                    }
                }
            },
            { error ->
                uiState = uiState.copy(isLoading = false, isRefreshing = false)
                Toast.makeText(this, "Gagal memuat: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )
        request.retryPolicy = DefaultRetryPolicy(
            0,
            DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )
        requestQueue.add(request)
    }

    private fun parseSiswaJson(response: String): List<SiswaGW2> {
        val list = mutableListOf<SiswaGW2>()
        val jsonArray = JSONArray(response)
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            list.add(
                SiswaGW2(
                    id = obj.optString("id", ""),
                    nama = obj.optString("nama", ""),
                    nis = obj.optString("nis", ""),
                    kelas = obj.optString("kelas", ""),
                    wali = obj.optString("guruwali", ""),
                    foto = obj.optString("foto", ""),
                    pass = obj.optString("pass", ""),
                    nisn = obj.optString("nisn", ""),
                    device_id = obj.optString("device_id", "")
                )
            )
        }
        return list
    }

    private fun fetchAllWalikelas(callback: (Map<String, String>) -> Unit) {
        val request = JsonObjectRequest(
            Request.Method.GET, "https://sman1sukorejo.sch.id/smania/android/api_wakel.php", null,
            { response ->
                lifecycleScope.launch(Dispatchers.Default) {
                    val map = mutableMapOf<String, String>()
                    if (response.optString("status") == "success") {
                        val dataArray = response.optJSONArray("data")
                        if (dataArray != null) {
                            for (i in 0 until dataArray.length()) {
                                val item = dataArray.getJSONObject(i)
                                val kelas = item.optString("kelas", "")
                                if (kelas.isNotEmpty()) {
                                    map[kelas] = item.optString("walikelas", "Tidak diketahui")
                                }
                            }
                        }
                    }
                    withContext(Dispatchers.Main) { callback(map) }
                }
            },
            { callback(emptyMap()) }
        )
        request.retryPolicy = DefaultRetryPolicy(
            0,
            DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )
        requestQueue.add(request)
    }
}

@Composable
fun SiswaScreen(
    state: SiswaScreenState,
    allSiswaList: List<SiswaGW2>,
    sayawakel: String,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onModeChange: (String) -> Unit,
    onStudentClick: (SiswaGW2) -> Unit
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val keyboardController = LocalSoftwareKeyboardController.current

    // OPTIMASI 4: Search berjalan super ringan karena di-debounce dan di Background Thread
    var searchFilteredList by remember { mutableStateOf(emptyList<SiswaGW2>()) }
    val searchText = textFieldState.text.toString()

    LaunchedEffect(searchText, allSiswaList) {
        if (searchText.isBlank()) {
            searchFilteredList = emptyList()
        } else {
            delay(250.milliseconds) // Debounce 250ms
            searchFilteredList = withContext(Dispatchers.Default) {
                allSiswaList.filter {
                    it.nama.contains(searchText, ignoreCase = true) ||
                            it.nis.contains(searchText, ignoreCase = true) ||
                            it.kelas.contains(searchText, ignoreCase = true)
                }
            }
        }
    }

    val inputField = @Composable {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = {
                // OPTIMASI 5: Keyboard hanya turun, Search bar tidak nutup
                keyboardController?.hide()
            },
            placeholder = { Text("Cari nama, NIS, kelas...") },
            leadingIcon = {
                IconButton(
                    onClick = {
                        if (searchBarState.currentValue == SearchBarValue.Expanded) {
                            scope.launch { searchBarState.animateToCollapsed() }
                            textFieldState.clearText()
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
                        Icons.Rounded.Search,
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
                        colors = SearchBarDefaults.colors(containerColor = scheme.surfaceContainerHigh)
                    )
                    ExpandedFullScreenSearchBar(state = searchBarState, inputField = inputField) {
                        if (textFieldState.text.isNotBlank()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                // OPTIMASI 6: contentType memberikan petunjuk ke engine rendering untuk daur ulang memori UI secara cepat
                                items(
                                    items = searchFilteredList,
                                    key = { it.id },
                                    contentType = { "SearchItem" }) { siswa ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                keyboardController?.hide()
                                                onStudentClick(siswa)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        // Leading Content (Ikon Profil)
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

                                        // Headline & Supporting Content (Nama dan Info)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = siswa.nama,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onSurface
                                            )
                                            Text(
                                                text = "Kelas: ${siswa.kelas} • NIS: ${siswa.nis}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = scheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = scheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Ketikkan sesuatu untuk mencari siswa...",
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveTab2(
                    text = "Siswa Asuh",
                    isSelected = state.currentMode == "siswa_saya"
                ) { onModeChange("siswa_saya") }
                if (sayawakel != "XXXX" && sayawakel.isNotBlank()) {
                    ExpressiveTab2(
                        text = "Perwalian Kelas",
                        isSelected = state.currentMode == "siswa_perwalian"
                    ) { onModeChange("siswa_perwalian") }
                }
            }

            if (state.isLoading && !state.isRefreshing) {
                // OPTIMASI 7: Loading berada pas di tengah ruang kosong
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingInd()
                }
            } else {
                PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 80.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (state.groupedSiswa.isEmpty()) {
                            item {
                                EmptySiswaView(
                                    title = "Tidak Ada Siswa",
                                    description = "Belum ada data siswa yang tersedia untuk kategori ini."
                                )
                            }
                        } else {
                            state.groupedSiswa.forEach { (kelasName, students) ->
                                item(key = "header_$kelasName", contentType = "Header") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    SiswaGroupHeader2(kelasName = kelasName, count = students.size)
                                }
                                items(
                                    count = students.size,
                                    key = { index -> students[index].id },
                                    contentType = { "StudentRow" }
                                ) { index ->
                                    val siswa = students[index]
                                    SiswaRowItemWrapped(
                                        siswa = siswa,
                                        walikelasMap = state.walikelasMap,
                                        isFirst = index == 0,
                                        isLast = index == students.size - 1,
                                        onClick = { onStudentClick(siswa) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun ExpressiveTab2(text: String, isSelected: Boolean, onClick: () -> Unit) {
    val containerColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "tabColor"
    )
    val contentColor by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabContentColor"
    )

    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() }) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun SiswaGroupHeader2(kelasName: String, count: Int) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.primaryContainer,
        shape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
            bottomStart = 4.dp,
            bottomEnd = 4.dp
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Rounded.Group,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Kelas $kelasName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = scheme.onPrimaryContainer
                )
            }
            Surface(shape = CircleShape, color = scheme.onPrimary) {
                Text(
                    text = "$count Siswa",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SiswaRowItemWrapped(
    siswa: SiswaGW2,
    walikelasMap: Map<String, String>,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val wakelName = walikelasMap[siswa.kelas] ?: "Tidak diketahui"
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(4.dp, 4.dp, 28.dp, 28.dp)
        isLast -> RoundedCornerShape(4.dp, 4.dp, 28.dp, 28.dp)
        else -> RoundedCornerShape(4.dp)
    }

    Surface(
        shape = shape,
        color = scheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val fotoUrl = "https://sman1sukorejo.sch.id/smania/fotoprofil/" + siswa.foto
            Surface(
                shape = CircleShape,
                color = scheme.surfaceVariant,
                modifier = Modifier.size(52.dp)
            ) {
                AsyncImage(
                    model = fotoUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = siswa.nama,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "NIS: ${siswa.nis} • NISN: ${siswa.nisn.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    text = "Wakel: $wakelName",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun EmptySiswaView(title: String, description: String) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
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
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Person,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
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