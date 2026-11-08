package id.rudissp.esmansa.metu

import android.app.DatePickerDialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.DefaultRetryPolicy
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class SiswaSearchModel(
    val id: String = "",
    val nis: String = "",
    val nama: String = "",
    val kelas: String = "",
    val foto: String = ""
)

class Tambahizinv2 : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private var izinId: String = ""
    private var isEditMode: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", Context.MODE_PRIVATE)

        val mode = intent.getStringExtra("mode") ?: ""
        isEditMode = mode == "edit"

        val item = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("izin", Izinv2Model::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("izin") as? Izinv2Model
        }

        izinId = item?.id ?: ""
        val initNis = item?.nis ?: ""
        val initNama = item?.nama ?: ""
        val initKelas = item?.kelas ?: ""
        val initJam1 = item?.jam1 ?: "1"
        val initJam2 = item?.jam2 ?: "2"
        val initGuru = item?.guru ?: prefs.getString("namalengkap", "") ?: ""
        val initAlasan = item?.alasan ?: ""
        val initTanggal = item?.tanggal ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val initFoto = item?.foto ?: ""

        setContent {
            AppTheme {
                Tambahizinv2Screen(
                    isEditMode = isEditMode,
                    initNis = initNis,
                    initNama = initNama,
                    initKelas = initKelas,
                    initJam1 = initJam1,
                    initJam2 = initJam2,
                    initGuru = initGuru,
                    initAlasan = initAlasan,
                    initTanggal = initTanggal,
                    initFoto = initFoto,
                    onBackClick = { finish() },
                    onSave = { nis, nama, kelas, jam1, jam2, guru, alasan, tanggal, capturedBitmap, selectedUri ->
                        simpanData(nis, nama, kelas, jam1, jam2, guru, alasan, tanggal, capturedBitmap, selectedUri)
                    }
                )
            }
        }
    }

    private fun simpanData(
        nis: String,
        nama: String,
        kelas: String,
        jam1: String,
        jam2: String,
        guru: String,
        alasan: String,
        tanggal: String,
        capturedBitmap: Bitmap?,
        selectedUri: Uri?
    ) {
        if (nama.isBlank() || kelas.isBlank() || jam1.isBlank() || jam2.isBlank() || alasan.isBlank()) {
            Toast.makeText(this, "Lengkapi nama siswa, kelas, jam, dan alasan!", Toast.LENGTH_SHORT).show()
            return
        }

        var fotoBase64 = ""

        if (capturedBitmap != null) {
            try {
                val stream = ByteArrayOutputStream()
                capturedBitmap.compress(Bitmap.CompressFormat.JPEG, 60, stream)
                fotoBase64 = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        } else if (selectedUri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(contentResolver, selectedUri)
                } else {
                    val source = ImageDecoder.createSource(contentResolver, selectedUri)
                    ImageDecoder.decodeBitmap(source)
                }
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 60, stream)
                fotoBase64 = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val url = if (isEditMode) AppConstants.EDIT_IZINV2 else AppConstants.SAVE_IZINV2
        val queue = Volley.newRequestQueue(this)

        val stringRequest = object : StringRequest(
            Method.POST, url,
            { response ->
                val trimmed = response.trim()
                if (trimmed.contains("success") || trimmed.contains("berhasil")) {
                    Toast.makeText(this, if (isEditMode) "Izin berhasil diperbarui" else "Izin berhasil disimpan", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    try {
                        val json = JSONObject(response)
                        if (json.optBoolean("success", false) || json.optString("status") == "success") {
                            Toast.makeText(this, "Izin berhasil disimpan", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this, json.optString("message", "Gagal menyimpan"), Toast.LENGTH_SHORT).show()
                        }
                    } catch (_: Exception) {
                        Toast.makeText(this, "Respon server: $response", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message ?: "Network error"}", Toast.LENGTH_LONG).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                if (isEditMode) params["id"] = izinId
                params["nis"] = nis
                params["nama"] = nama
                params["kelas"] = kelas
                params["jam1"] = jam1
                params["jam2"] = jam2
                params["guru"] = guru
                params["alasan"] = alasan
                params["tanggal"] = tanggal
                if (fotoBase64.isNotEmpty()) params["foto"] = fotoBase64
                return params
            }
        }
        stringRequest.retryPolicy = DefaultRetryPolicy(0, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT)
        queue.add(stringRequest)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Tambahizinv2Screen(
    isEditMode: Boolean,
    initNis: String,
    initNama: String,
    initKelas: String,
    initJam1: String,
    initJam2: String,
    initGuru: String,
    initAlasan: String,
    initTanggal: String,
    initFoto: String,
    onBackClick: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Bitmap?, Uri?) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    var nis by remember { mutableStateOf(initNis) }
    var nama by remember { mutableStateOf(initNama) }
    var kelas by remember { mutableStateOf(initKelas) }
    var jam1 by remember { mutableStateOf(initJam1.ifBlank { "1" }) }
    var jam2 by remember { mutableStateOf(initJam2.ifBlank { "2" }) }
    var guru by remember { mutableStateOf(initGuru) }
    var alasan by remember { mutableStateOf(initAlasan) }
    var tanggal by remember { mutableStateOf(initTanggal) }

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showPhotoOptionsDialog by remember { mutableStateOf(false) }

    // ✅ FIX: Inisialisasi selectedSiswaList dari data edit (nama/nis/kelas gabungan di-split ulang)
    val selectedSiswaList = remember {
        mutableStateListOf<SiswaSearchModel>().apply {
            if (isEditMode && initNama.isNotBlank()) {
                val namaItems = initNama.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val nisItems = initNis.split(",").map { it.trim() }
                val kelasItems = initKelas.split(",").map { it.trim() }

                namaItems.forEachIndexed { index, namaItem ->
                    add(
                        SiswaSearchModel(
                            id = "",
                            nis = nisItems.getOrElse(index) { "" },
                            nama = namaItem,
                            kelas = kelasItems.getOrElse(index) { "" }
                        )
                    )
                }
            }
        }
    }

    var showStudentSearchBottomSheet by remember { mutableStateOf(false) }
    var studentSearchQuery by remember { mutableStateOf("") }
    val allSiswaList = remember { mutableStateListOf<SiswaSearchModel>() }
    var isLoadingSiswa by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let {
            capturedBitmap = it
            selectedPhotoUri = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedPhotoUri = it
            capturedBitmap = null
        }
    }

    fun updateCombinedDataFromSelectedList() {
        if (selectedSiswaList.isNotEmpty()) {
            nama = selectedSiswaList.joinToString(", ") { it.nama }
            kelas = selectedSiswaList.map { it.kelas }.distinct().filter { it.isNotBlank() }.joinToString(", ")
            nis = selectedSiswaList.map { it.nis }.distinct().filter { it.isNotBlank() }.joinToString(", ")
        } else {
            nama = ""
            kelas = ""
            nis = ""
        }
    }

    fun loadSiswaFromDatabase() {
        if (allSiswaList.isNotEmpty()) return
        isLoadingSiswa = true
        val request = StringRequest(Request.Method.GET, AppConstants.GET_SISWA, { response ->
            isLoadingSiswa = false
            try {
                val jsonArray = JSONArray(response)
                val temp = mutableListOf<SiswaSearchModel>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    temp.add(
                        SiswaSearchModel(
                            id = obj.optString("id", ""),
                            nis = obj.optString("nis", ""),
                            nama = obj.optString("nama", ""),
                            kelas = obj.optString("kelas", ""),
                            foto = obj.optString("foto", "")
                        )
                    )
                }
                allSiswaList.clear()
                allSiswaList.addAll(temp)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, { isLoadingSiswa = false })
        Volley.newRequestQueue(context).add(request)
    }

    val filteredSiswaList = remember(studentSearchQuery, allSiswaList.size) {
        if (studentSearchQuery.isBlank()) allSiswaList
        else allSiswaList.filter {
            it.nama.contains(studentSearchQuery, ignoreCase = true) ||
                    it.nis.contains(studentSearchQuery, ignoreCase = true) ||
                    it.kelas.contains(studentSearchQuery, ignoreCase = true)
        }
    }

    // ✅ FIX: Enrich data chip edit dengan id/foto asli setelah allSiswaList terisi
    LaunchedEffect(allSiswaList.size) {
        if (allSiswaList.isNotEmpty() && selectedSiswaList.isNotEmpty()) {
            val updated = selectedSiswaList.map { sel ->
                allSiswaList.find {
                    it.nama.equals(sel.nama, ignoreCase = true) && it.nis == sel.nis
                } ?: sel
            }
            if (updated != selectedSiswaList.toList()) {
                selectedSiswaList.clear()
                selectedSiswaList.addAll(updated)
            }
        }
    }

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            tanggal = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    if (showPhotoOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoOptionsDialog = false },
            title = { Text("Dokumentasi Izin", fontWeight = FontWeight.Bold) },
            text = { Text("Pilih sumber foto untuk dokumentasi izin keluar siswa.") },
            confirmButton = {
                TextButton(onClick = { showPhotoOptionsDialog = false; cameraLauncher.launch() }) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kamera (Ambil Foto)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhotoOptionsDialog = false; galleryLauncher.launch("image/*") }) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galeri")
                }
            }
        )
    }

    if (showStudentSearchBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStudentSearchBottomSheet = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Expanded, SheetValue.Hidden)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Pilih Siswa (Rombongan)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Bisa memilih lebih dari 1 siswa", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { showStudentSearchBottomSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                OutlinedTextField(
                    value = studentSearchQuery,
                    onValueChange = { studentSearchQuery = it },
                    placeholder = { Text("Ketik nama, NIS, atau kelas siswa...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (studentSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { studentSearchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (selectedSiswaList.isNotEmpty()) {
                    Text("Siswa Terpilih (${selectedSiswaList.size}):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = scheme.primary)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        selectedSiswaList.forEach { s ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    selectedSiswaList.remove(s)
                                    updateCombinedDataFromSelectedList()
                                },
                                label = { Text("${s.nama} (${s.kelas})") },
                                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp)) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }

                if (isLoadingSiswa) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { LoadingInd() }
                } else if (filteredSiswaList.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(if (studentSearchQuery.isBlank()) "Tidak ada data siswa." else "Siswa tidak ditemukan", color = scheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredSiswaList) { s ->
                            val isSelected = selectedSiswaList.any { it.id == s.id || (it.nama == s.nama && it.nis == s.nis) }
                            Card(
                                onClick = {
                                    if (isSelected) selectedSiswaList.removeAll { it.id == s.id || (it.nama == s.nama && it.nis == s.nis) }
                                    else selectedSiswaList.add(s)
                                    updateCombinedDataFromSelectedList()
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) scheme.primary else scheme.secondaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = if (isSelected) scheme.onPrimary else scheme.onSecondaryContainer)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.nama, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface)
                                        Text("NIS: ${s.nis.ifBlank { "-" }} | Kelas: ${s.kelas.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = if (isSelected) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant)
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = {
                                            if (isSelected) selectedSiswaList.removeAll { it.id == s.id || (it.nama == s.nama && it.nis == s.nis) }
                                            else selectedSiswaList.add(s)
                                            updateCombinedDataFromSelectedList()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showStudentSearchBottomSheet = false },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(25.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Selesai (${selectedSiswaList.size} Siswa Dipilih)")
                }
            }
        }
    }

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (isEditMode) "Perbarui Izin Keluar" else "Tambah Izin Keluar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.padding(start = 12.dp).clip(CircleShape).background(scheme.surfaceContainerHigh)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = scheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.surfaceContainerLowest)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().height(200.dp).clickable { showPhotoOptionsDialog = true },
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerHigh),
                elevation = CardDefaults.elevatedCardElevation(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when {
                        capturedBitmap != null -> androidx.compose.foundation.Image(bitmap = capturedBitmap!!.asImageBitmap(), contentDescription = "Foto Kamera", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        selectedPhotoUri != null -> SubcomposeAsyncImage(model = selectedPhotoUri, contentDescription = "Foto Galeri", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        initFoto.isNotEmpty() -> SubcomposeAsyncImage(model = initFoto, contentDescription = "Foto Izin", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, loading = { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingInd(modifier = Modifier.size(32.dp)) } })
                        else -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = CircleShape, color = scheme.primaryContainer, modifier = Modifier.size(56.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(28.dp), tint = scheme.onPrimaryContainer) }
                                }
                                Text("Ambil / Pilih Foto Siswa", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                                Text("Ketuk untuk mengambil foto dari kamera atau galeri", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            ElevatedCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Data Siswa", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = scheme.primary)
                            if (selectedSiswaList.isNotEmpty()) Text("${selectedSiswaList.size} Siswa Terpilih", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        }
                        FilledTonalButton(onClick = { showStudentSearchBottomSheet = true; loadSiswaFromDatabase() }, shape = RoundedCornerShape(20.dp)) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cari Rombongan")
                        }
                    }

                    AnimatedVisibility(visible = selectedSiswaList.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Rombongan Siswa Terpilih:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                selectedSiswaList.forEach { s ->
                                    InputChip(
                                        selected = true,
                                        onClick = {
                                            selectedSiswaList.remove(s)
                                            updateCombinedDataFromSelectedList()
                                        },
                                        label = { Text("${s.nama} (${s.kelas})") },
                                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp)) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ElevatedCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Pilih Jam Izin Keluar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = scheme.primary)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Dari Jam Ke:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (1..10).forEach { num ->
                                val strNum = num.toString()
                                FilterChip(selected = (jam1 == strNum), onClick = { jam1 = strNum }, label = { Text("Jam $num") }, shape = RoundedCornerShape(12.dp))
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sampai Jam Ke:", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (1..10).forEach { num ->
                                val strNum = num.toString()
                                FilterChip(selected = (jam2 == strNum), onClick = { jam2 = strNum }, label = { Text("Jam $num") }, shape = RoundedCornerShape(12.dp))
                            }
                        }
                    }
                }
            }

            ElevatedCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLow),
                elevation = CardDefaults.elevatedCardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Keperluan & Pengesahan", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = scheme.primary)
                    OutlinedTextField(value = tanggal, onValueChange = {}, readOnly = true, label = { Text("Tanggal Izin") }, leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = scheme.primary) }, trailingIcon = { IconButton(onClick = { datePicker.show() }) { Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pilih Tanggal") } }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { datePicker.show() })
                    OutlinedTextField(value = alasan, onValueChange = { alasan = it }, label = { Text("Alasan Keluar Sekolah") }, leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, tint = scheme.primary) }, minLines = 3, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = guru, onValueChange = { guru = it }, label = { Text("Guru Pemberi Izin / Piket") }, leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = scheme.primary) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onSave(nis, nama, kelas, jam1, jam2, guru, alasan, tanggal, capturedBitmap, selectedPhotoUri) },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
            ) {
                Icon(if (isEditMode) Icons.Rounded.Update else Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text(if (isEditMode) "Perbarui Izin Keluar" else "Simpan Izin Keluar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}