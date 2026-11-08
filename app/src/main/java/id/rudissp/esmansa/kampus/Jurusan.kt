package id.rudissp.esmansa.kampus

import android.os.Bundle
import android.util.Log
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONException

data class JurusanItem(
    val kelompokProgramStudi: String,
    val rumpunIlmu: String,
    val kurikulumMerdeka: String
)

class Jurusan : ComponentActivity() {

    private val jurusanListMaster = mutableStateListOf<JurusanItem>()
    private val jurusanListTampil = mutableStateListOf<JurusanItem>()
    private var isLoading by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        fetchDataFromPhp()

        setContent {
            AppTheme {
                JurusanScreen(
                    listJurusan = jurusanListTampil,
                    isLoading = isLoading,
                    onBackClick = { finish() },
                    onSearchQueryChange = { query ->
                        filterData(query)
                    }
                )
            }
        }
    }

    private fun fetchDataFromPhp() {
        val url = AppConstants.BASE_URL + "api_jurusan_all.php"
        val queue = Volley.newRequestQueue(this)
        isLoading = true

        val jsonArrayRequest = JsonArrayRequest(
            Request.Method.GET, url, null,
            { response ->
                isLoading = false
                jurusanListMaster.clear()
                jurusanListTampil.clear()
                try {
                    val temp = mutableListOf<JurusanItem>()
                    for (i in 0 until response.length()) {
                        val item = response.getJSONObject(i)
                        temp.add(
                            JurusanItem(
                                kelompokProgramStudi = item.optString("kelompok_program_studi", ""),
                                rumpunIlmu = item.optString("rumpun_ilmu", ""),
                                kurikulumMerdeka = item.optString("kurikulum_merdeka", "")
                            )
                        )
                    }
                    jurusanListMaster.addAll(temp)
                    jurusanListTampil.addAll(temp)
                } catch (e: JSONException) {
                    Log.e("JSON_ERROR", "Error parsing data: ${e.message}")
                }
            },
            { error ->
                isLoading = false
                Toast.makeText(this, "Gagal mengambil data: ${error.message}", Toast.LENGTH_SHORT).show()
                Log.e("VOLLEY_ERROR", error.toString())
            }
        )

        queue.add(jsonArrayRequest)
    }

    private fun filterData(query: String) {
        val filtered = if (query.isBlank()) {
            jurusanListMaster
        } else {
            jurusanListMaster.filter {
                it.kurikulumMerdeka.contains(query, ignoreCase = true) ||
                        it.kelompokProgramStudi.contains(query, ignoreCase = true) ||
                        it.rumpunIlmu.contains(query, ignoreCase = true)
            }
        }
        jurusanListTampil.clear()
        jurusanListTampil.addAll(filtered)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JurusanScreen(
    listJurusan: List<JurusanItem>,
    isLoading: Boolean,
    onBackClick: () -> Unit,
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
                            placeholder = { Text("Cari...") },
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
                        items(listJurusan) { item ->
                            ListItem(
                                headlineContent = { Text(item.kelompokProgramStudi, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(item.rumpunIlmu, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingContent = {
                                    Surface(
                                        shape = CircleShape,
                                        color = scheme.secondaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.School,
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
                                        searchQuery = item.kelompokProgramStudi
                                        onSearchQueryChange(item.kelompokProgramStudi)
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface)
        ) {
            if (isLoading && listJurusan.isEmpty()) {
                ExpressiveLoadingView(message = "Memuat data jurusan...")
            } else if (listJurusan.isEmpty()) {
                EmptyJurusanView(
                    title = "Jurusan Tidak Ditemukan",
                    description = "Tidak ada jurusan atau mapel pendukung yang cocok dengan pencarian Anda."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
                ) {
                    item {
                        Text(
                            text = "Referensi Kepmen 102/M/2025",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    items(listJurusan) { jurusan ->
                        JurusanCardItem(jurusan = jurusan)
                    }
                }
            }
        }
    }
}

@Composable
fun JurusanCardItem(jurusan: JurusanItem) {
    val scheme = MaterialTheme.colorScheme

    val hasMapel = jurusan.kurikulumMerdeka.isNotBlank() && !jurusan.kurikulumMerdeka.equals("Tidak", ignoreCase = true)

    val chipContainerColor = if (hasMapel) scheme.tertiaryContainer else scheme.errorContainer
    val chipContentColor = if (hasMapel) scheme.onTertiaryContainer else scheme.onErrorContainer

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ikon Bulat di Kiri
            Surface(
                shape = CircleShape,
                color = scheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Informasi Jurusan & Mapel di Kanan (Bertumpuk Rapat)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = jurusan.kelompokProgramStudi,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )

                Text(
                    text = jurusan.rumpunIlmu,
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary
                )

                // Chip Mapel Pendukung (Ringkas)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = chipContainerColor,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = if (hasMapel) jurusan.kurikulumMerdeka else "Tidak ada mapel pendukung",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = chipContentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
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
                    LoadingInd()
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
fun EmptyJurusanView(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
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
                        imageVector = Icons.Default.School,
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

@Preview(showBackground = true, name = "Jurusan Screen - With Data")
@Composable
fun JurusanScreenPreview() {
    val dummyData = listOf(
        JurusanItem(
            kelompokProgramStudi = "Teknik Informatika",
            rumpunIlmu = "Ilmu Komputer",
            kurikulumMerdeka = "Matematika Tingkat Lanjut, Fisika"
        ),
        JurusanItem(
            kelompokProgramStudi = "Akuntansi",
            rumpunIlmu = "Ekonomi",
            kurikulumMerdeka = "Matematika, Ekonomi"
        )
    )

    AppTheme {
        JurusanScreen(
            listJurusan = dummyData,
            isLoading = false,
            onBackClick = {},
            onSearchQueryChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Jurusan Screen - Empty Data")
@Composable
fun JurusanScreenEmptyPreview() {
    AppTheme {
        JurusanScreen(
            listJurusan = emptyList(),
            isLoading = false,
            onBackClick = {},
            onSearchQueryChange = {}
        )
    }
}