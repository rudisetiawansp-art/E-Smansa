package id.rudissp.esmansa.pray

import android.app.DatePickerDialog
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview

data class SiswaModel(
    val nama: String,
    val waktu: String,
    val keterangan: String
)

data class SiswaAdminModel(
    val nis: String,
    val nama: String,
    val device_id: String?,
    val is_halangan: Boolean
)

class Pray : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var requestQueue: RequestQueue
    private var subTitleName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        subTitleName = prefs.getString("namalengkap", "") ?: ""
        requestQueue = Volley.newRequestQueue(this)

        setContent {
            AppTheme {
                PrayScreen(
                    subTitle = subTitleName,
                    requestQueue = requestQueue,
                    onBackClick = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayScreen(
    subTitle: String,
    requestQueue: RequestQueue,
    onBackClick: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val tabs = listOf("Rekap Harian", "Data Halangan")
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Presensi Ibadah",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (subTitle.isNotEmpty()) {
                                Text(
                                    text = subTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary
                                )
                            }
                        }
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceContainerLowest)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = pagerState.currentPage == index
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            shape = CircleShape,
                            color = if (isSelected) scheme.primary else scheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            when (page) {
                0 -> PrayHarianContent(requestQueue = requestQueue)
                1 -> PraySiswaContent(requestQueue = requestQueue)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayHarianContent(requestQueue: RequestQueue) {
    val context = LocalContext.current
    val sdf = SimpleDateFormat("yyyy-MM-dd", LocalLocale.current.platformLocale)
    var tanggal by remember { mutableStateOf(sdf.format(Date())) }

    val kelasOptions = context.resources.getStringArray(id.rudissp.esmansa.R.array.kelasnya).toList()
    var selectedKelas by remember { mutableStateOf(kelasOptions.firstOrNull() ?: "") }
    var kelasExpanded by remember { mutableStateOf(false) }

    val siswaList = remember { mutableStateListOf<SiswaModel>() }
    var isLoading by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, y, m, d ->
            tanggal = "$y-${String.format("%02d", m + 1)}-${String.format("%02d", d)}"
            if (selectedKelas.isNotEmpty()) {
                loadHarianData(requestQueue, tanggal, selectedKelas, siswaList) { isLoading = it }
            }
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    LaunchedEffect(selectedKelas, tanggal) {
        if (selectedKelas.isNotEmpty()) {
            loadHarianData(requestQueue, tanggal, selectedKelas, siswaList) { isLoading = it }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.surface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Filter Panel
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Filter Data Presensi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = tanggal,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal") },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { datePicker.show() },
                            enabled = false,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = scheme.onSurface,
                                disabledBorderColor = scheme.outline,
                                disabledLabelColor = scheme.onSurfaceVariant
                            ),
                            trailingIcon = {
                                IconButton(onClick = { datePicker.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = scheme.primary)
                                }
                            }
                        )

                        ExposedDropdownMenuBox(
                            expanded = kelasExpanded,
                            onExpandedChange = { kelasExpanded = !kelasExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedKelas,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Kelas") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kelasExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = kelasExpanded,
                                onDismissRequest = { kelasExpanded = false },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                kelasOptions.forEach { kelas ->
                                    DropdownMenuItem(
                                        text = { Text(kelas) },
                                        onClick = {
                                            selectedKelas = kelas
                                            kelasExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item { ExpressiveLoadingView("Memuat data rekap harian...") }
        } else if (siswaList.isEmpty()) {
            item {
                EmptyPrayView(
                    title = "Data Kosong",
                    description = "Tidak ada data presensi ibadah yang tercatat untuk kelas dan tanggal tersebut."
                )
            }
        } else {
            // Grouped List Container
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        siswaList.forEachIndexed { index, siswa ->
                            val isHalangan = siswa.keterangan.contains("halangan", ignoreCase = true)
                            val isSudah = siswa.waktu.isNotBlank() && siswa.waktu != "-" && siswa.waktu != "null"

                            val statusColor = when {
                                isHalangan -> Color(0xFFF57F17) // Kuning (Amber)
                                isSudah -> Color(0xFF2E7D32) // Hijau
                                else -> scheme.error // Merah
                            }

                            val statusText = when {
                                isHalangan -> "Halangan"
                                isSudah -> siswa.waktu
                                else -> "Belum Presensi"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.15f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = statusColor)
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = siswa.nama,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface
                                    )
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                            }

                            if (index < siswaList.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    color = scheme.outlineVariant.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun loadHarianData(
    requestQueue: RequestQueue,
    tgl: String,
    kls: String,
    siswaList: MutableList<SiswaModel>,
    onLoading: (Boolean) -> Unit
) {
    onLoading(true)
    val kelasEncoded = URLEncoder.encode(kls, "UTF-8")
    val url = "https://sman1sukorejo.sch.id/smania/ibadah/api_rekap_harian.php?tanggal=$tgl&kelas=$kelasEncoded"

    val request = JsonArrayRequest(
        Request.Method.GET, url, null,
        { response ->
            onLoading(false)
            siswaList.clear()
            for (i in 0 until response.length()) {
                val obj = response.getJSONObject(i)
                siswaList.add(
                    SiswaModel(
                        nama = obj.optString("nama", ""),
                        waktu = obj.optString("waktu", ""),
                        keterangan = obj.optString("keterangan", "")
                    )
                )
            }
        },
        {
            onLoading(false)
        }
    )
    requestQueue.add(request)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PraySiswaContent(requestQueue: RequestQueue) {
    val context = LocalContext.current
    val sdf = SimpleDateFormat("yyyy-MM-dd", LocalLocale.current.platformLocale)
    var tanggal by remember { mutableStateOf(sdf.format(Date())) }

    val kelasOptions = context.resources.getStringArray(id.rudissp.esmansa.R.array.kelasnya).toList()
    var selectedKelas by remember { mutableStateOf(kelasOptions.firstOrNull() ?: "") }
    var kelasExpanded by remember { mutableStateOf(false) }

    val siswaAdminList = remember { mutableStateListOf<SiswaAdminModel>() }
    var isLoading by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, y, m, d ->
            tanggal = "$y-${String.format("%02d", m + 1)}-${String.format("%02d", d)}"
            if (selectedKelas.isNotEmpty()) {
                loadAdminSiswaData(requestQueue, tanggal, selectedKelas, siswaAdminList) { isLoading = it }
            }
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    LaunchedEffect(selectedKelas, tanggal) {
        if (selectedKelas.isNotEmpty()) {
            loadAdminSiswaData(requestQueue, tanggal, selectedKelas, siswaAdminList) { isLoading = it }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(scheme.surface),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Filter Panel
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Pilih Data Kelas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = tanggal,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tanggal") },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { datePicker.show() },
                            enabled = false,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = scheme.onSurface,
                                disabledBorderColor = scheme.outline,
                                disabledLabelColor = scheme.onSurfaceVariant
                            ),
                            trailingIcon = {
                                IconButton(onClick = { datePicker.show() }) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = scheme.primary)
                                }
                            }
                        )

                        ExposedDropdownMenuBox(
                            expanded = kelasExpanded,
                            onExpandedChange = { kelasExpanded = !kelasExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = selectedKelas,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Kelas") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kelasExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = kelasExpanded,
                                onDismissRequest = { kelasExpanded = false },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                kelasOptions.forEach { kelas ->
                                    DropdownMenuItem(
                                        text = { Text(kelas) },
                                        onClick = {
                                            selectedKelas = kelas
                                            kelasExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item { ExpressiveLoadingView("Memuat data siswa...") }
        } else if (siswaAdminList.isEmpty()) {
            item {
                EmptyPrayView(
                    title = "Data Kosong",
                    description = "Belum ada daftar siswa untuk dikelola pada kelas tersebut."
                )
            }
        } else {
            // Grouped List Container
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        siswaAdminList.forEachIndexed { index, siswa ->

                            val isSudah = !siswa.device_id.isNullOrBlank() && siswa.device_id != "null"
                            val statusColor = when {
                                siswa.is_halangan -> Color(0xFFF57F17) // Kuning (Amber)
                                isSudah -> Color(0xFF2E7D32) // Hijau
                                else -> scheme.error // Merah
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Status Indicator Icon
                                Surface(
                                    shape = CircleShape,
                                    color = statusColor.copy(alpha = 0.15f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = statusColor)
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = siswa.nama,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "NIS: ${siswa.nis}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }

                                // Interactive Actions
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (siswa.is_halangan) Color(0xFFF57F17).copy(alpha = 0.15f) else scheme.surfaceContainerHigh,
                                        onClick = {
                                            eksekusiAksi(requestQueue, context, "tambah_halangan", siswa.nis, tanggal, !siswa.is_halangan) {
                                                loadAdminSiswaData(requestQueue, tanggal, selectedKelas, siswaAdminList) {}
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = if (siswa.is_halangan) "Halangan" else "Set Halangan",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (siswa.is_halangan) Color(0xFFF57F17) else scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            eksekusiAksi(requestQueue, context, "reset_device", siswa.nis, tanggal, null) {
                                                loadAdminSiswaData(requestQueue, tanggal, selectedKelas, siswaAdminList) {}
                                            }
                                        },
                                        modifier = Modifier.background(scheme.secondaryContainer, CircleShape).size(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = scheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            if (index < siswaAdminList.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    color = scheme.outlineVariant.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun loadAdminSiswaData(
    requestQueue: RequestQueue,
    tgl: String,
    kls: String,
    siswaList: MutableList<SiswaAdminModel>,
    onLoading: (Boolean) -> Unit
) {
    onLoading(true)
    val url = "https://sman1sukorejo.sch.id/smania/ibadah/api_siswa_per_kelas.php?kelas=$kls&tanggal=$tgl"

    val request = JsonArrayRequest(
        Request.Method.GET, url, null,
        { response ->
            onLoading(false)
            siswaList.clear()
            for (i in 0 until response.length()) {
                val obj = response.getJSONObject(i)
                siswaList.add(
                    SiswaAdminModel(
                        nis = obj.optString("nis", ""),
                        nama = obj.optString("nama", ""),
                        device_id = obj.optString("device_id", ""),
                        is_halangan = obj.optBoolean("is_halangan", false)
                    )
                )
            }
        },
        {
            onLoading(false)
        }
    )
    requestQueue.add(request)
}

private fun eksekusiAksi(
    requestQueue: RequestQueue,
    context: android.content.Context,
    action: String,
    nis: String,
    tanggal: String,
    status: Boolean?,
    onSuccess: () -> Unit
) {
    val url = "https://sman1sukorejo.sch.id/smania/ibadah/api_admin_action.php"
    val request = object : StringRequest(Method.POST, url,
        { response ->
            try {
                val json = JSONObject(response)
                Toast.makeText(context, json.optString("message", "Berhasil"), Toast.LENGTH_SHORT).show()
                onSuccess()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        },
        { Toast.makeText(context, "Koneksi Gagal", Toast.LENGTH_SHORT).show() }
    ) {
        override fun getParams(): MutableMap<String, String> {
            val params = HashMap<String, String>()
            params["action"] = action
            params["nis"] = nis
            params["tanggal"] = tanggal
            if (status != null) params["status"] = status.toString()
            return params
        }
    }
    requestQueue.add(request)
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
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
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
fun EmptyPrayView(
    title: String,
    description: String,
    modifier: Modifier = Modifier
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
                        imageVector = Icons.Rounded.EventNote,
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PrayScreenPreview() {
    AppTheme {
        PrayScreen(
            subTitle = "Rudi Susanto, S.Pd.",
            requestQueue = Volley.newRequestQueue(LocalContext.current),
            onBackClick = {}
        )
    }
}