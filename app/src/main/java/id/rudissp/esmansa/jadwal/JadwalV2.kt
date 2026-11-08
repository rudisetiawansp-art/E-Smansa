package id.rudissp.esmansa.jadwal

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

// ==========================================
// 1. DATA MODELS
// ==========================================

data class JadwalItemModel(
    val jamKe: Int,
    val status: String,
    val mapel: String,
    val infoBawah: String
)

data class HariModel(
    val namaHari: String,
    val listJadwal: List<JadwalItemModel>
)

data class SubjectColorScheme(
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color
)

fun getSubjectColorScheme(mapel: String, status: String): SubjectColorScheme {
    val isKosong = status.equals("kosong", ignoreCase = true) || mapel.isBlank() || mapel == "-"
    if (isKosong) {
        return SubjectColorScheme(
            containerColor = Color(0xFFF1F3F4),
            contentColor = Color(0xFF5F6368),
            accentColor = Color(0xFF80868B)
        )
    }
    val palettes = listOf(
        SubjectColorScheme(Color(0xFFE8F0FE), Color(0xFF1967D2), Color(0xFF1A73E8)),
        SubjectColorScheme(Color(0xFFE6F4EA), Color(0xFF137333), Color(0xFF1E8E3E)),
        SubjectColorScheme(Color(0xFFE0F7FA), Color(0xFF00796B), Color(0xFF00897B)),
        SubjectColorScheme(Color(0xFFF3E8FF), Color(0xFF6B21A8), Color(0xFF8B5CF6)),
        SubjectColorScheme(Color(0xFFFCE8E6), Color(0xFFC5221F), Color(0xFFD9381E)),
        SubjectColorScheme(Color(0xFFFEF7E0), Color(0xFFB06000), Color(0xFFE37400)),
        SubjectColorScheme(Color(0xFFFCE4EC), Color(0xFFC2185B), Color(0xFFE91E63)),
        SubjectColorScheme(Color(0xFFFBE9E7), Color(0xFFD84315), Color(0xFFF4511E)),
        SubjectColorScheme(Color(0xFFF0F4C3), Color(0xFF827717), Color(0xFF9E9D24)),
        SubjectColorScheme(Color(0xFFEFEBE9), Color(0xFF4E342E), Color(0xFF6D4C41))
    )
    val hash = kotlin.math.abs(mapel.trim().lowercase().hashCode())
    return palettes[hash % palettes.size]
}

// ==========================================
// 2. ACTIVITY CONTROLLER
// ==========================================

class JadwalV2 : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val listDataJadwal = mutableStateListOf<HariModel>()
    private val listPencarian = mutableStateListOf<String>()

    private var isLoadingState = mutableStateOf(true)
    private var isRefreshingState = mutableStateOf(false)
    private var titleState = mutableStateOf("Jadwal Pelajaran")

    private var myName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        myName = prefs.getString("namalengkap", "") ?: ""
        titleState.value = myName.ifBlank { "Jadwal Pelajaran" }

        loadDataPencarian()
        fetchJadwalGuru(myName)

        setContent {
            AppTheme {
                JadwalScreen(
                    title = titleState.value,
                    myName = myName,
                    listHari = listDataJadwal,
                    listPencarian = listPencarian,
                    isLoading = isLoadingState.value,
                    isRefreshing = isRefreshingState.value,
                    onBackClick = { finish() },
                    onRefresh = {
                        isRefreshingState.value = true
                        if (titleState.value == myName || titleState.value == "Jadwal Pelajaran") {
                            fetchJadwalGuru(myName)
                        } else {
                            val target = titleState.value
                            val kelasArray = resources.getStringArray(id.rudissp.esmansa.R.array.kelasnya)
                            if (kelasArray.contains(target)) {
                                fetchJadwalKelas(target)
                            } else {
                                fetchJadwalGuru(target)
                            }
                        }
                    },
                    onSelectTarget = { target ->
                        titleState.value = target
                        val kelasArray = resources.getStringArray(id.rudissp.esmansa.R.array.kelasnya)
                        if (kelasArray.contains(target)) {
                            fetchJadwalKelas(target)
                        } else {
                            fetchJadwalGuru(target)
                        }
                    },
                    onResetToMyJadwal = {
                        titleState.value = myName.ifBlank { "Jadwal Pelajaran" }
                        fetchJadwalGuru(myName)
                    }
                )
            }
        }
    }

    private fun loadDataPencarian() {
        val kelasArray = resources.getStringArray(id.rudissp.esmansa.R.array.kelasnya)
        listPencarian.clear()
        listPencarian.addAll(kelasArray)

        val request = StringRequest(
            Request.Method.GET, AppConstants.LIST_GURU,
            { response ->
                try {
                    val jsonArray = JSONArray(response)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val nama = obj.getString("nama")
                        if (!listPencarian.contains(nama)) {
                            listPencarian.add(nama)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { }
        )
        Volley.newRequestQueue(this).add(request)
    }

    private fun fetchJadwalGuru(namaGuru: String?) {
        isLoadingState.value = true
        val encodedName = URLEncoder.encode(namaGuru ?: "", "UTF-8")
        val url = AppConstants.BASE_URL + "api_jadwal_guru.php?guru=$encodedName"

        val request = StringRequest(Request.Method.GET, url,
            { response ->
                isLoadingState.value = false
                isRefreshingState.value = false
                try {
                    val jsonResponse = JSONObject(response)
                    if (jsonResponse.getString("status") == "success") {
                        listDataJadwal.clear()
                        val jsonArrayData = jsonResponse.getJSONArray("data")

                        for (i in 0 until jsonArrayData.length()) {
                            val hariObj = jsonArrayData.getJSONObject(i)
                            val namaHari = hariObj.getString("hari")
                            val jadwalArray = hariObj.getJSONArray("jadwal")

                            val listJadwalSementara = ArrayList<JadwalItemModel>()

                            for (j in 0 until jadwalArray.length()) {
                                val jd = jadwalArray.getJSONObject(j)
                                listJadwalSementara.add(
                                    JadwalItemModel(
                                        jamKe = jd.getInt("jam_ke"),
                                        status = jd.getString("status"),
                                        mapel = jd.getString("mapel"),
                                        infoBawah = jd.optString("kelas", "")
                                    )
                                )
                            }
                            listDataJadwal.add(HariModel(namaHari, listJadwalSementara))
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            {
                isLoadingState.value = false
                isRefreshingState.value = false
                Toast.makeText(this, "Gagal memuat jadwal", Toast.LENGTH_SHORT).show()
            }
        )
        Volley.newRequestQueue(this).add(request)
    }

    private fun fetchJadwalKelas(namaKelas: String) {
        isLoadingState.value = true
        val encodedKelas = URLEncoder.encode(namaKelas, "UTF-8")
        val url = AppConstants.API_JADWAL_KELAS + "?kelas=$encodedKelas"

        val request = StringRequest(Request.Method.GET, url,
            { response ->
                isLoadingState.value = false
                isRefreshingState.value = false
                try {
                    val jsonResponse = JSONObject(response)
                    if (jsonResponse.getString("status") == "success") {
                        listDataJadwal.clear()
                        val jsonArrayData = jsonResponse.getJSONArray("data")

                        for (i in 0 until jsonArrayData.length()) {
                            val hariObj = jsonArrayData.getJSONObject(i)
                            val namaHari = hariObj.getString("hari")
                            val jadwalArray = hariObj.getJSONArray("jadwal")

                            val listJadwalSementara = ArrayList<JadwalItemModel>()

                            for (j in 0 until jadwalArray.length()) {
                                val jd = jadwalArray.getJSONObject(j)
                                listJadwalSementara.add(
                                    JadwalItemModel(
                                        jamKe = jd.getInt("jam_ke"),
                                        status = jd.getString("status"),
                                        mapel = jd.getString("mapel"),
                                        infoBawah = jd.optString("nama_guru", "")
                                    )
                                )
                            }
                            listDataJadwal.add(HariModel(namaHari, listJadwalSementara))
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            {
                isLoadingState.value = false
                isRefreshingState.value = false
                Toast.makeText(this, "Gagal memuat jadwal kelas", Toast.LENGTH_SHORT).show()
            }
        )
        Volley.newRequestQueue(this).add(request)
    }
}

@Composable
fun JadwalScreen(
    title: String,
    myName: String,
    listHari: List<HariModel>,
    listPencarian: List<String>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTarget: (String) -> Unit,
    onResetToMyJadwal: () -> Unit
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()

    val scheme = MaterialTheme.colorScheme
    val defaultTitle = remember(myName) { myName.ifBlank { "Jadwal Pelajaran" } }
    val isSearchResult = title.isNotBlank() && title != defaultTitle

    val filteredList = remember(textFieldState.text, listPencarian) {
        if (textFieldState.text.isBlank()) listPencarian
        else listPencarian.filter { it.contains(textFieldState.text, ignoreCase = true) }
    }

    val inputField = @Composable {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = {
                if (textFieldState.text.isNotBlank()) {
                    onSelectTarget(textFieldState.text.toString())
                }
                scope.launch { searchBarState.animateToCollapsed() }
            },
            placeholder = {
                Text(
                    text = if (isSearchResult) "Jadwal: $title" else "Cari guru atau kelas...",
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
                            items(filteredList) { item ->
                                ListItem(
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectTarget(item)
                                            textFieldState.clearText()
                                            scope.launch { searchBarState.animateToCollapsed() }
                                        },
                                    // headlineContent diganti menjadi trailing lambda `content`
                                    content = {
                                        Text(
                                            text = item,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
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
                ExpressiveLoadingView(message = "Memuat jadwal pelajaran...")
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (listHari.isEmpty()) {
                        EmptyJadwalView(
                            title = "Jadwal Kosong",
                            description = "Belum ada data jadwal pelajaran yang tersedia untuk saat ini atau jadwal guru/kelas tidak ditemukan."
                        )
                    } else {
                        JadwalGroupedList(
                            title = title,
                            listHari = listHari,
                            isSearchResult = isSearchResult,
                            onOpenSearch = {
                                scope.launch { searchBarState.animateToExpanded() }
                            },
                            onResetToMyJadwal = onResetToMyJadwal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JadwalHeroSummaryCard(
    title: String,
    listHari: List<HariModel>,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalHari = listHari.size
    val totalKBM = listHari.sumOf { hari -> hari.listJadwal.count { !it.status.equals("kosong", ignoreCase = true) && it.mapel != "-" } }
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
                        text = "Jadwal Pelajaran",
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
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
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
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Total Mengajar", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text("$totalHari Hari", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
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
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = scheme.secondary, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Jam KBM", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text("$totalKBM Jam", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

fun getCurrentIndonesianDayName(): String {
    val calendar = java.util.Calendar.getInstance()
    return when (calendar.get(java.util.Calendar.DAY_OF_WEEK)) {
        java.util.Calendar.MONDAY -> "Senin"
        java.util.Calendar.TUESDAY -> "Selasa"
        java.util.Calendar.WEDNESDAY -> "Rabu"
        java.util.Calendar.THURSDAY -> "Kamis"
        java.util.Calendar.FRIDAY -> "Jumat"
        java.util.Calendar.SATURDAY -> "Sabtu"
        java.util.Calendar.SUNDAY -> "Minggu"
        else -> "Senin"
    }
}

@Composable
fun JadwalGroupedList(
    title: String,
    listHari: List<HariModel>,
    isSearchResult: Boolean,
    onOpenSearch: () -> Unit,
    onResetToMyJadwal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayName = remember { getCurrentIndonesianDayName() }
    var selectedDay by remember(listHari) {
        mutableStateOf(
            listHari.firstOrNull { it.namaHari.equals(todayName, ignoreCase = true) }?.namaHari
                ?: listHari.firstOrNull()?.namaHari ?: ""
        )
    }

    val currentHariModel = listHari.find { it.namaHari.equals(selectedDay, ignoreCase = true) }
    val scheme = MaterialTheme.colorScheme

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            JadwalHeroSummaryCard(
                title = title,
                listHari = listHari,
                onOpenSearch = onOpenSearch
            )
        }

        if (listHari.isNotEmpty()) {
            item {
                val scrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listHari.forEach { hari ->
                        val isSelected = hari.namaHari.equals(selectedDay, ignoreCase = true)
                        Surface(
                            onClick = { selectedDay = hari.namaHari },
                            shape = CircleShape,
                            color = if (isSelected) scheme.primary else scheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = hari.namaHari,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (currentHariModel != null) {
            item {
                JadwalDayGroup(hariModel = currentHariModel)
            }
        } else {
            item {
                EmptyJadwalView(
                    title = "Tidak Ada Jadwal",
                    description = "Tidak ada jadwal pelajaran untuk hari $selectedDay."
                )
            }
        }

        // Tombol "Jadwal Saya" di bawah list
        if (isSearchResult) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onResetToMyJadwal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Kembali ke Jadwal Saya",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun JadwalDayGroup(
    hariModel: HariModel,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val jamKbmHariIni = hariModel.listJadwal.count { !it.status.equals("kosong", ignoreCase = true) && it.mapel != "-" }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = scheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = hariModel.namaHari,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onSurface
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.primary
                    ) {
                        Text(
                            text = "$jamKbmHariIni Jam KBM",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                hariModel.listJadwal.forEachIndexed { index, jadwal ->
                    JadwalRowItem(jadwal = jadwal)
                    if (index < hariModel.listJadwal.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            color = scheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JadwalRowItem(
    jadwal: JadwalItemModel,
    modifier: Modifier = Modifier
) {
    val isKosong = jadwal.status.equals("kosong", ignoreCase = true) || jadwal.mapel == "-"
    val colorScheme = getSubjectColorScheme(jadwal.mapel, jadwal.status)
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isKosong) scheme.surfaceVariant else colorScheme.accentColor,
            modifier = Modifier.size(width = 52.dp, height = 52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Jam",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isKosong) scheme.onSurfaceVariant else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = jadwal.jamKe.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isKosong) scheme.onSurfaceVariant else Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isKosong) "-" else jadwal.mapel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isKosong) scheme.outline else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!isKosong) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorScheme.containerColor
                    ) {
                        Text(
                            text = "KBM",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.contentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (jadwal.infoBawah.isNotBlank()) {
                Text(
                    text = jadwal.infoBawah,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            LoadingInd()

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyJadwalView(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}