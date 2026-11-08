package id.rudissp.esmansa.pantau

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class JadwalModel(
    val jamKe: Int,
    val status: String,
    val guru: String,
    val mapel: String,
    val keterangan: String,
)

data class KelasModel(
    val namaKelas: String,
    val jadwalList: List<JadwalModel>,
)

class Pantau : ComponentActivity() {

    private val listDataDashboard = mutableStateListOf<KelasModel>()
    private var maxJamState = mutableIntStateOf(8)
    private var isLoadingState = mutableStateOf(true)
    private var isRefreshingState = mutableStateOf(false)
    private var selectedDateState = mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        fetchDataPemantauan(selectedDateState.value)

        setContent {
            AppTheme {
                PantauScreen(
                    listKelas = listDataDashboard,
                    maxJam = maxJamState.intValue,
                    selectedDate = selectedDateState.value,
                    isLoading = isLoadingState.value,
                    isRefreshing = isRefreshingState.value,
                    onBackClick = { finish() },
                    onRefresh = {
                        isRefreshingState.value = true
                        fetchDataPemantauan(selectedDateState.value)
                    },
                    onDateChange = { newDate ->
                        selectedDateState.value = newDate
                        fetchDataPemantauan(newDate)
                    }
                )
            }
        }
    }

    private fun fetchDataPemantauan(tanggal: String) {
        isLoadingState.value = true
        val url = "${AppConstants.BASE_URL}pantau/api_pemantauan.php?tanggal=$tanggal"

        val queue = Volley.newRequestQueue(this)
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                isLoadingState.value = false
                isRefreshingState.value = false
                try {
                    val status = response.getString("status")
                    if (status == "success") {
                        listDataDashboard.clear()
                        maxJamState.intValue = response.optInt("max_jam", 8)

                        val jsonArrayData = response.getJSONArray("data")
                        for (i in 0 until jsonArrayData.length()) {
                            val kelasObj = jsonArrayData.getJSONObject(i)
                            val namaKelas = kelasObj.getString("kelas")
                            val jadwalArray = kelasObj.getJSONArray("jadwal")

                            val listJadwalSementara = mutableListOf<JadwalModel>()
                            for (j in 0 until jadwalArray.length()) {
                                val jadwalObj = jadwalArray.getJSONObject(j)
                                listJadwalSementara.add(
                                    JadwalModel(
                                        jamKe = jadwalObj.getInt("jam_ke"),
                                        status = jadwalObj.getString("status"),
                                        guru = jadwalObj.getString("guru"),
                                        mapel = jadwalObj.getString("mapel"),
                                        keterangan = jadwalObj.getString("keterangan")
                                    )
                                )
                            }
                            if (!namaKelas.equals("Piket Lobi", ignoreCase = true)) {
                                listDataDashboard.add(KelasModel(namaKelas, listJadwalSementara))
                            }
                        }
                    } else {
                        Toast.makeText(this, "Gagal memuat data dari server", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    Toast.makeText(this, "Format data tidak sesuai", Toast.LENGTH_SHORT).show()
                }
            },
            {
                isLoadingState.value = false
                isRefreshingState.value = false
                Toast.makeText(this, "Koneksi ke server terputus", Toast.LENGTH_SHORT).show()
            }
        )
        queue.add(request)
    }
}

fun formatTanggalIndo(tanggal: String): String {
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = inputFormat.parse(tanggal)
        val outputFormat = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        outputFormat.format(date!!)
    } catch (_: Exception) {
        tanggal
    }
}

@Composable
fun PantauScreen(
    listKelas: List<KelasModel>,
    maxJam: Int,
    selectedDate: String,
    isLoading: Boolean,
    isRefreshing: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onDateChange: (String) -> Unit,
) {

    val scheme = MaterialTheme.colorScheme

    var showDatePickerDialog by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis()
    )

    val totalSudah by remember {
        derivedStateOf {
            listKelas.sumOf { kelas -> kelas.jadwalList.count { it.status == "hadir" } }
        }
    }
    val totalTugas by remember {
        derivedStateOf {
            listKelas.sumOf { kelas -> kelas.jadwalList.count { it.status == "tugas" } }
        }
    }
    val totalBelum by remember {
        derivedStateOf {
            listKelas.sumOf { kelas -> kelas.jadwalList.count { it.status != "hadir" && it.status != "tugas" } }
        }
    }


    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Pemantauan KBM",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = scheme.surfaceContainerLowest
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading && !isRefreshing) {
                LoadingInd()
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
                            PantauHeroSummaryCard(
                                selectedDate = selectedDate,
                                totalSudah = totalSudah,
                                totalTugas = totalTugas,
                                totalBelum = totalBelum,
                                onPickDate = { showDatePickerDialog = true }
                            )
                        }

                        item {
                            Text(
                                text = "Daftar Pemantauan Kelas (${listKelas.size} Kelas)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                        }

                        if (listKelas.isEmpty()) {
                            item {
                                EmptyPantauView(
                                    title = "Belum Ada Data Pemantauan",
                                    description = "Tidak ada data KBM untuk tanggal ${formatTanggalIndo(selectedDate)}."
                                )
                            }
                        } else {
                            item {
                                ElevatedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(28.dp),
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = scheme.surfaceContainerLow
                                    ),
                                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
                                ) {
                                    val horizontalScrollState = rememberScrollState()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                            .horizontalScroll(horizontalScrollState),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Header row (Jam 1 .. maxJam)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = scheme.primaryContainer,
                                                modifier = Modifier.size(width = 80.dp, height = 40.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "Kelas",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = scheme.onPrimaryContainer
                                                    )
                                                }
                                            }

                                            for (i in 1..maxJam) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = scheme.surfaceContainerHighest,
                                                    modifier = Modifier.size(width = 110.dp, height = 40.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = "Jam $i",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = scheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))

                                        // Rows per class
                                        listKelas.forEach { kelas ->
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = scheme.primary,
                                                    modifier = Modifier.size(width = 80.dp, height = 64.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = kelas.namaKelas,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = scheme.onPrimary,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }

                                                for (i in 1..maxJam) {
                                                    val jadwal = kelas.jadwalList.find { it.jamKe == i }
                                                    JadwalSlotCell(jadwal = jadwal)
                                                }
                                            }
                                        }
                                    }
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

    if (showDatePickerDialog) {
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            modifier = Modifier.padding(16.dp),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            // DatePicker Compose mengembalikan waktu dalam UTC
                            val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            formatter.timeZone = java.util.TimeZone.getTimeZone("UTC")
                            val newDate = formatter.format(Date(millis))
                            onDateChange(newDate)
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("OKE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("BATAL")
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun JadwalSlotCell(
    jadwal: JadwalModel?,
    modifier: Modifier = Modifier,
) {
    val status = jadwal?.status ?: "kosong"
    val (bgColor, textColor) = when (status) {
        "hadir" -> Pair(Color(0xFFE6F4EA), Color(0xFF137333))
        "tugas" -> Pair(Color(0xFFFFFFFF), Color(0xFF3C4043))
        "belum_isi", "kosong" -> Pair(Color(0xFFFCE8E6), Color(0xFFC5221F))
        "izin" -> Pair(Color(0xFFE8F0FE), Color(0xFF1967D2))
        else -> Pair(Color(0xFFFCE8E6), Color(0xFFC5221F))
    }

    val guruName = jadwal?.guru
    val isGuruKosong = guruName.isNullOrBlank() || guruName == "-"

    Surface(
        modifier = modifier.size(width = 110.dp, height = 64.dp),
        shape = RoundedCornerShape(16.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isGuruKosong) "Kosong" else guruName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (jadwal != null && jadwal.mapel.isNotBlank() && jadwal.mapel != "-") {
                Text(
                    text = jadwal.mapel,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    color = textColor.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Hero Summary Card Expressive untuk Pemantauan KBM
 */
@Composable
fun PantauHeroSummaryCard(
    selectedDate: String,
    totalSudah: Int,
    totalTugas: Int,
    totalBelum: Int,
    onPickDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pemantauan KBM",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Statistik Kehadiran Mengajar Guru",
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
                            imageVector = Icons.Rounded.Monitor,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.4f))

            // 3 Status Metric Chips: Sudah (Hijau), Tugas (Putih), Belum (Merah)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusMetricChip(
                    title = "Sudah",
                    value = "$totalSudah",
                    icon = Icons.Rounded.CheckCircle,
                    containerColor = Color(0xFFE6F4EA),
                    contentColor = Color(0xFF137333),
                    modifier = Modifier.weight(1f)
                )
                StatusMetricChip(
                    title = "Tugas",
                    value = "$totalTugas",
                    icon = Icons.AutoMirrored.Rounded.Assignment,
                    containerColor = Color(0xFFFFFFFF),
                    contentColor = Color(0xFF3C4043),
                    modifier = Modifier.weight(1f)
                )
                StatusMetricChip(
                    title = "Belum",
                    value = "$totalBelum",
                    icon = Icons.Rounded.Cancel,
                    containerColor = Color(0xFFFCE8E6),
                    contentColor = Color(0xFFC5221F),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickDate() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Tanggal Pemantauan",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTanggalIndo(selectedDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer
                    ) {
                        Text(
                            text = "Ganti",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatusMetricChip(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun EmptyPantauView(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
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
                        imageVector = Icons.Rounded.Monitor,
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

@Preview(showBackground = true)
@Composable
fun PantauScreenPreview() {
    AppTheme {
        val mockList = listOf(
            KelasModel("X 1", listOf(JadwalModel(1, "hadir", "Budi, S.Pd", "Matematika", ""))),
            KelasModel("X 2", listOf(JadwalModel(1, "kosong", "-", "-", "")))
        )
        PantauScreen(
            listKelas = mockList,
            maxJam = 4,
            selectedDate = "2026-06-10",
            isLoading = false,
            isRefreshing = false,
            onBackClick = {},
            onRefresh = {},
            onDateChange = {}
        )
    }
}
