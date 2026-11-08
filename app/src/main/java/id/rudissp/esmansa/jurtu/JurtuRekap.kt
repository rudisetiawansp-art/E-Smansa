package id.rudissp.esmansa.jurtu

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.*

data class JurnalItemModel(
    val idJurnal: String,
    val jam: String,
    val deskripsi: String,
    val foto: String
)

data class RekapPegawaiModel(
    val nama: String,
    val nip: String,
    val daftarJurnal: List<JurnalItemModel>
) {
    val statusText: String
        get() = if (daftarJurnal.isEmpty()) "Belum Mengisi" else "Sudah Mengisi"
}

class JurtuRekap : ComponentActivity() {

    private val rekapList = mutableStateListOf<RekapPegawaiModel>()
    private var tanggalUntukAPI by mutableStateOf("")
    private var tanggalTampil by mutableStateOf("")
    private var isLoading by mutableStateOf(false)
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setTanggal(calendar.time)
        getRekapHarian(tanggalUntukAPI)

        setContent {
            AppTheme {
                JurtuRekapScreen(
                    tanggalTampil = tanggalTampil,
                    rekapList = rekapList,
                    isLoading = isLoading,
                    onBackClick = { finish() },
                    onDateSelected = { year, month, day ->
                        calendar.set(year, month, day)
                        setTanggal(calendar.time)
                        getRekapHarian(tanggalUntukAPI)
                    }
                )
            }
        }
    }

    private fun setTanggal(date: Date) {
        val formatAPI = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        tanggalUntukAPI = formatAPI.format(date)

        val formatLayar = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
        tanggalTampil = formatLayar.format(date)
    }

    private fun getRekapHarian(tanggalYangDipilih: String) {
        val url = AppConstants.GET_JURTU_HARIAN + "?tanggal=$tanggalYangDipilih"
        isLoading = true
        rekapList.clear()

        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoading = false
            try {
                val dataArray = JSONArray(response)
                val tempMaster = mutableListOf<RekapPegawaiModel>()

                for (i in 0 until dataArray.length()) {
                    val itemPegawai = dataArray.getJSONObject(i)
                    val kegiatanArray = itemPegawai.getJSONArray("kegiatan")
                    val daftarKegiatanJurnal = ArrayList<JurnalItemModel>()

                    for (j in 0 until kegiatanArray.length()) {
                        val itemJurnal = kegiatanArray.getJSONObject(j)
                        daftarKegiatanJurnal.add(
                            JurnalItemModel(
                                idJurnal = itemJurnal.optString("id", ""),
                                jam = itemJurnal.optString("jam", ""),
                                deskripsi = itemJurnal.optString("deskripsi", ""),
                                foto = itemJurnal.optString("foto", "")
                            )
                        )
                    }

                    tempMaster.add(
                        RekapPegawaiModel(
                            nama = itemPegawai.optString("nama", ""),
                            nip = itemPegawai.optString("nip", ""),
                            daftarJurnal = daftarKegiatanJurnal
                        )
                    )
                }
                rekapList.clear()
                rekapList.addAll(tempMaster)

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Error parsing data rekap", Toast.LENGTH_SHORT).show()
            }
        }, {
            isLoading = false
            Toast.makeText(this, "Gagal memuat rekap harian", Toast.LENGTH_SHORT).show()
        })

        Volley.newRequestQueue(this).add(request)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JurtuRekapScreen(
    tanggalTampil: String,
    rekapList: List<RekapPegawaiModel>,
    isLoading: Boolean,
    onBackClick: () -> Unit,
    onDateSelected: (Int, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            onDateSelected(year, month, dayOfMonth)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Rekap Harian Tendik",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(scheme.surface),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Hero Date Picker
                item {
                    ElevatedCard(
                        onClick = { datePickerDialog.show() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = scheme.primaryContainer
                        ),
                        elevation = CardDefaults.elevatedCardElevation(0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tanggal Rekap",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tanggalTampil,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = scheme.onPrimaryContainer
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = scheme.primary,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Summary Header
                if (!isLoading && rekapList.isNotEmpty()) {
                    item {
                        val totalMengisi = rekapList.count { it.daftarJurnal.isNotEmpty() }
                        Text(
                            text = "Laporan Pegawai ($totalMengisi/${rekapList.size} Mengisi)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                }

                // Section 3: Data Lists or States
                if (isLoading && rekapList.isEmpty()) {
                    item {
                        ExpressiveLoadingView1(message = "Memuat rekap harian...")
                    }
                } else if (rekapList.isEmpty()) {
                    item {
                        EmptyRekapView(
                            title = "Tidak Ada Data",
                            description = "Belum ada rekap jurnal pegawai yang tercatat pada tanggal ini."
                        )
                    }
                } else {
                    items(rekapList) { pegawai ->
                        RekapPegawaiCard(pegawai = pegawai)
                    }
                }
            }
        }
    }
}

@Composable
fun RekapPegawaiCard(pegawai: RekapPegawaiModel) {
    val isSudah = pegawai.daftarJurnal.isNotEmpty()
    val scheme = MaterialTheme.colorScheme

    // Status colors mapping for Material 3
    val statusContainerColor = if (isSudah) Color(0xFFE8F5E9) else scheme.errorContainer
    val statusContentColor = if (isSudah) Color(0xFF2E7D32) else scheme.onErrorContainer

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.elevatedCardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pegawai.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    if (pegawai.nip.isNotEmpty()) {
                        Text(
                            text = "NIP: ${pegawai.nip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = statusContainerColor
                ) {
                    Text(
                        text = pegawai.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Card Body (Jurnal Items or Empty Message)
            if (!isSudah) {
                Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    Text(
                        text = "Pegawai belum mengisi jurnal kegiatan hari ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    color = scheme.outlineVariant.copy(alpha = 0.4f)
                )

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pegawai.daftarJurnal.forEach { jurnal ->
                        RekapKegiatanItem(jurnal = jurnal)
                    }
                }
            }
        }
    }
}

@Composable
fun RekapKegiatanItem(jurnal: JurnalItemModel) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (jurnal.foto.isNotEmpty()) {
                val imageUrl = AppConstants.BASE_URL + jurnal.foto
                SubcomposeAsyncImage(
                    model = imageUrl,
                    contentDescription = jurnal.deskripsi,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(scheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = jurnal.jam,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = jurnal.deskripsi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface
                )
            }
        }
    }
}

@Composable
fun ExpressiveLoadingView1(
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
fun EmptyRekapView(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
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
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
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

@Preview(showBackground = true, name = "Jurtu Rekap - With Data")
@Composable
fun JurtuRekapScreenPreview() {
    val dummyData = listOf(
        RekapPegawaiModel(
            nama = "Budi Santoso, S.Kom.",
            nip = "199001012020121001",
            daftarJurnal = listOf(
                JurnalItemModel(
                    idJurnal = "1",
                    jam = "08:00 - 10:00",
                    deskripsi = "Memperbaiki jaringan WiFi di Lab Komputer",
                    foto = ""
                )
            )
        ),
        RekapPegawaiModel(
            nama = "Siti Aminah",
            nip = "198502142010122003",
            daftarJurnal = emptyList()
        )
    )

    AppTheme {
        JurtuRekapScreen(
            tanggalTampil = "26 Oktober 2026",
            rekapList = dummyData,
            isLoading = false,
            onBackClick = {},
            onDateSelected = { _, _, _ -> }
        )
    }
}