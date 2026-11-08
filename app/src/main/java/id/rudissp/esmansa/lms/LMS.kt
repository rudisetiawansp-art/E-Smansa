package id.rudissp.esmansa.lms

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.volley.Response
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.json.JSONObject

data class LmsModel(
    val idTugas: String,
    val jenis: String,
    val mapel: String,
    val judul: String,
    val daftarKelas: String,
    val deadline: String
)

class LMS : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val listLmsState = mutableStateListOf<LmsModel>()
    private var isLoadingState = mutableStateOf(true)
    private var isRefreshingState = mutableStateOf(false)
    private var namaGuruLogin = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        namaGuruLogin = prefs.getString("namalengkap", "") ?: ""

        fetchDataLMS()

        setContent {
            AppTheme {
                LMSScreen(
                    namaGuru = namaGuruLogin,
                    listLms = listLmsState,
                    isLoading = isLoadingState.value,
                    isRefreshing = isRefreshingState.value,
                    onBackClick = { finish() },
                    onRefresh = {
                        isRefreshingState.value = true
                        fetchDataLMS()
                    },
                    onItemClick = { item ->
                        val intent = Intent(this, DetailLMS::class.java).apply {
                            putExtra("ID_TUGAS", item.idTugas)
                            putExtra("JUDUL", item.judul)
                            putExtra("IS_ONLINE", item.jenis)
                        }
                        startActivity(intent)
                    },
                    onAddTugas = {
                        startActivity(Intent(this, TambahTugas::class.java))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        fetchDataLMS()
    }

    private fun fetchDataLMS() {
        val urlApi = AppConstants.GET_TUGAS

        val stringRequest = object : StringRequest(Method.POST, urlApi,
            Response.Listener { response ->
                isLoadingState.value = false
                isRefreshingState.value = false
                try {
                    val jsonObject = JSONObject(response)
                    if (jsonObject.getString("status") == "success") {
                        val jsonArray = jsonObject.getJSONArray("data")
                        listLmsState.clear()

                        for (i in 0 until jsonArray.length()) {
                            val item = jsonArray.getJSONObject(i)
                            listLmsState.add(
                                LmsModel(
                                    idTugas = item.getString("id_tugas"),
                                    jenis = item.getString("jenis"),
                                    mapel = item.getString("mapel"),
                                    judul = item.getString("judul"),
                                    daftarKelas = item.getString("daftar_kelas"),
                                    deadline = item.getString("deadline")
                                )
                            )
                        }
                    } else {
                        listLmsState.clear()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Format respon salah", Toast.LENGTH_SHORT).show()
                }
            },
            Response.ErrorListener {
                isLoadingState.value = false
                isRefreshingState.value = false
                Toast.makeText(this, "Gagal terhubung ke server", Toast.LENGTH_SHORT).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                params["nama_guru"] = namaGuruLogin
                return params
            }
        }
        Volley.newRequestQueue(this).add(stringRequest)
    }
}

@Composable
fun LMSScreen(
    namaGuru: String,
    listLms: List<LmsModel>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onItemClick: (LmsModel) -> Unit,
    onAddTugas: () -> Unit
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    val filteredList = remember(textFieldState.text, listLms) {
        if (textFieldState.text.isBlank()) listLms
        else listLms.filter {
            it.judul.contains(textFieldState.text, ignoreCase = true) ||
                    it.mapel.contains(textFieldState.text, ignoreCase = true) ||
                    it.daftarKelas.contains(textFieldState.text, ignoreCase = true) ||
                    it.jenis.contains(textFieldState.text, ignoreCase = true)
        }
    }

    val inputField = @Composable {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = {
                scope.launch { searchBarState.animateToCollapsed() }
            },
            // Hapus parameter `expanded` dan `onExpandedChange`
            placeholder = { Text("Cari...") },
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
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredList) { item ->
                                val isMateri = item.jenis.equals("materi", ignoreCase = true)
                                ListItem(
                                    leadingContent = {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isMateri) scheme.secondaryContainer else scheme.errorContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isMateri) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Rounded.Assignment,
                                                contentDescription = null,
                                                tint = if (isMateri) scheme.secondary else scheme.error,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch { searchBarState.animateToCollapsed() }
                                            textFieldState.clearText()
                                            onItemClick(item)
                                        },
                                    content = {
                                        Text(item.judul, fontWeight = FontWeight.Bold)
                                    },
                                    supportingContent = {
                                        Text("${item.mapel} • ${item.daftarKelas}")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTugas,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Buat Baru", fontWeight = FontWeight.Bold) },
                containerColor = scheme.primaryContainer,
                contentColor = scheme.onPrimaryContainer,
                shape = RoundedCornerShape(20.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface)
        ) {
            if (isLoading && !isRefreshing) {
                ExpressiveLoadingView(message = "Memuat data LMS...")
            } else {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            LmsHeroSummaryCard(
                                namaGuru = namaGuru,
                                listLms = listLms
                            )
                        }

                        if (filteredList.isEmpty()) {
                            item {
                                EmptyLmsView(
                                    title = "Belum Ada Tugas / Materi",
                                    description = "Belum ada catatan tugas atau materi yang tersedia saat ini."
                                )
                            }
                        } else {
                            itemsIndexed(filteredList, key = { index, item -> "${item.idTugas}_$index" }) { _, item ->
                                LmsCardItem(
                                    item = item,
                                    onClick = { onItemClick(item) }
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
fun LmsHeroSummaryCard(
    namaGuru: String,
    listLms: List<LmsModel>,
    modifier: Modifier = Modifier
) {
    val totalLms = listLms.size
    val totalMateri = listLms.count { it.jenis.equals("materi", ignoreCase = true) }
    val totalPenugasan = totalLms - totalMateri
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.primary,
                        modifier = Modifier.size(48.dp)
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
                    Column {
                        Text(
                            text = "LMS Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.onPrimaryContainer
                        )
                        Text(
                            text = namaGuru.ifBlank { "Pengajar SMAN 1 Sukorejo" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surface.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = "$totalLms Total",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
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
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = scheme.secondary, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Materi", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text("$totalMateri Sesi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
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
                        Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, tint = scheme.error, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Penugasan", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            Text("$totalPenugasan Tugas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LmsCardItem(
    item: LmsModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMateri = item.jenis.equals("materi", ignoreCase = true)
    val scheme = MaterialTheme.colorScheme

    // Memecah teks daftar kelas menjadi List jika dipisahkan oleh koma
    val listKelas = item.daftarKelas.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                color = if (isMateri) scheme.secondaryContainer.copy(alpha = 0.4f) else scheme.errorContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isMateri) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Rounded.Assignment,
                            contentDescription = null,
                            tint = if (isMateri) scheme.secondary else scheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isMateri) "MATERI" else "PENUGASAN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isMateri) scheme.secondary else scheme.error
                        )
                    }

                    Text(
                        text = item.mapel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = item.judul,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Render kelas dengan FlowRow agar responsif ke baris baru jika lebih dari 3-4 kelas
                if (listKelas.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listKelas.forEach { kelas ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = scheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = kelas,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Belum ditugaskan ke kelas",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.outline
                    )
                }

                if (item.deadline.isNotBlank() && item.deadline != "null") {
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isMateri) scheme.surfaceVariant else scheme.errorContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = if (isMateri) scheme.onSurfaceVariant else scheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isMateri) "Dibuat: ${item.deadline}" else "Tenggat: ${item.deadline}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isMateri) scheme.onSurfaceVariant else scheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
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
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                modifier = Modifier.size(88.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LoadingInd()
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun EmptyLmsView(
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
                        imageVector = Icons.Rounded.School,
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

@Preview(showBackground = true)
@Composable
fun LMSScreenPreview() {
    AppTheme {
        val mockList = listOf(
            LmsModel("1", "penugasan", "Pendidikan Pancasila", "Tugas Demokrasi Berbasis Problem Solving", "XII 1, XII 2, XII 3, XII 4, XII 5", "2026-10-31"),
            LmsModel("2", "materi", "Geografi", "Modul Persebaran Flora Fauna", "XI 1, XI 2, XI 3", "2026-10-25")
        )
        LMSScreen(
            namaGuru = "Rudi Setiawan Suwarno Putra, S.Pd",
            listLms = mockList,
            isLoading = false,
            isRefreshing = false,
            onBackClick = {},
            onRefresh = {},
            onItemClick = {},
            onAddTugas = {}
        )
    }
}