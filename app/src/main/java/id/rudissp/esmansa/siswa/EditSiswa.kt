package id.rudissp.esmansa.siswa

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.android.volley.AuthFailureError
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import id.rudissp.esmansa.loading.LoadingInd
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.URLEncoder

class EditSiswa : ComponentActivity() {
    private lateinit var prefs: SharedPreferences
    private val requestQueue by lazy { Volley.newRequestQueue(this) }

    private val BASE_URL = AppConstants.BASE_URL
    private val SMANIA_URL = AppConstants.SMANIA_URL

    // States
    private var isLoadingState = mutableStateOf(false)
    private var isEditModeState = mutableStateOf(false)

    private var idState = mutableStateOf("")
    private var nisState = mutableStateOf("")
    private var nisnState = mutableStateOf("")
    private var namaState = mutableStateOf("")
    private var passState = mutableStateOf("") // State Password
    private var kelasState = mutableStateOf("")
    private var guruWaliState = mutableStateOf("")
    // Device ID tetap disimpan di memori untuk keperluan endpoint Reset ID
    private var deviceIdState = mutableStateOf("")
    private var editInfoState = mutableStateOf("")

    private var rencanaPascaStudiState = mutableStateOf("")
    private var jurusanImpian1State = mutableStateOf("")
    private var jurusanImpian2State = mutableStateOf("")
    private var kampusImpian1State = mutableStateOf("")
    private var kampusImpian2State = mutableStateOf("")
    private var bidangKarierState = mutableStateOf("")
    private var mapelFavoritState = mutableStateOf("")
    private var skillDimilikiState = mutableStateOf("")
    private var skillDipelajariState = mutableStateOf("")
    private var pengalamanState = mutableStateOf("")
    private var programSekolahState = mutableStateOf("")

    private val jurusanListState = mutableStateListOf<String>()
    private val kampusListState = mutableStateListOf<String>()
    private val programListState = mutableStateListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)

        loadProfileFromIntent()

        ambilmantab()

        intent.getStringExtra("nis")?.let { nis ->
            lifecycleScope.launch(Dispatchers.IO) {
                loadSiswaByNisInBackground(nis)
            }
        }

        setContent {
            AppTheme {
                EditSiswaScreen(
                    isLoading = isLoadingState.value,
                    isEditMode = isEditModeState.value,
                    nama = namaState.value,
                    nis = nisState.value,
                    nisn = nisnState.value,
                    kelas = kelasState.value,
                    guruWali = guruWaliState.value,
                    pass = passState.value,
                    onPassChange = { passState.value = it },
                    editInfo = editInfoState.value,
                    rencanaPascaStudi = rencanaPascaStudiState.value,
                    onRencanaChange = { rencanaPascaStudiState.value = it },
                    jurusanImpian1 = jurusanImpian1State.value,
                    onJurusan1Change = { jurusanImpian1State.value = it },
                    jurusanImpian2 = jurusanImpian2State.value,
                    onJurusan2Change = { jurusanImpian2State.value = it },
                    kampusImpian1 = kampusImpian1State.value,
                    onKampus1Change = { kampusImpian1State.value = it },
                    kampusImpian2 = kampusImpian2State.value,
                    onKampus2Change = { kampusImpian2State.value = it },
                    bidangKarier = bidangKarierState.value,
                    onBidangKarierChange = { bidangKarierState.value = it },
                    mapelFavorit = mapelFavoritState.value,
                    onMapelFavoritChange = { mapelFavoritState.value = it },
                    skillDimiliki = skillDimilikiState.value,
                    onSkillDimilikiChange = { skillDimilikiState.value = it },
                    skillDipelajari = skillDipelajariState.value,
                    onSkillDipelajariChange = { skillDipelajariState.value = it },
                    pengalaman = pengalamanState.value,
                    onPengalamanChange = { pengalamanState.value = it },
                    programSekolah = programSekolahState.value,
                    onProgramSekolahChange = { programSekolahState.value = it },
                    jurusanList = jurusanListState,
                    kampusList = kampusListState,
                    programList = programListState,
                    onBackClick = { finish() },
                    onSaveClick = { saveData() },
                    onResetDeviceId = { resetid() }
                )
            }
        }
    }

    private fun loadProfileFromIntent() {
        idState.value = intent.getStringExtra("id") ?: ""
        namaState.value = intent.getStringExtra("nama") ?: ""
        nisState.value = intent.getStringExtra("nis") ?: ""
        passState.value = intent.getStringExtra("pass") ?: ""
        kelasState.value = intent.getStringExtra("kelas") ?: ""
        guruWaliState.value = intent.getStringExtra("guruwali") ?: ""
        nisnState.value = intent.getStringExtra("nisn") ?: ""
        val device_id = intent.getStringExtra("device_id") ?: ""
        deviceIdState.value = if (device_id == "null") "" else device_id

        if (nisState.value.isEmpty()) {
            Toast.makeText(this, "NIS tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }

        fetchWalikelas(kelasState.value)
    }

    private fun loadSiswaByNisInBackground(nis: String) {
        val url = SMANIA_URL + "android/api_siswa.php?nis=$nis"
        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                if (response.optString("status") == "success") {
                    response.optJSONObject("data")?.let { dataObj ->
                        parseSiswaFromJson(dataObj)
                        isEditModeState.value = true
                    }
                }
            },
            { _ -> }
        )
        requestQueue.add(request)
    }

    private fun fetchWalikelas(kelas: String) {
        val encodedKelas = URLEncoder.encode(kelas, "UTF-8")
        val url = "https://sman1sukorejo.sch.id/smania/android/api_wakel.php?kelas=$encodedKelas"

        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                try {
                    if (response.getString("status") == "success") {
                        val data = response.getJSONObject("data")
                        guruWaliState.value = data.getString("walikelas")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { error -> error.printStackTrace() }
        )
        requestQueue.add(request)
    }

    private fun parseSiswaFromJson(obj: JSONObject) {
        rencanaPascaStudiState.value = obj.optString("rencana_pasca_studi", "")
        jurusanImpian1State.value = obj.optString("jurusan_impian_1", "")
        jurusanImpian2State.value = obj.optString("jurusan_impian_2", "")
        kampusImpian1State.value = obj.optString("kampus_impian_1", "")
        kampusImpian2State.value = obj.optString("kampus_impian_2", "")
        bidangKarierState.value = obj.optString("bidang_karier", "")
        mapelFavoritState.value = obj.optString("mapel_favorit", "")
        skillDimilikiState.value = obj.optString("skill_dimiliki", "")
        skillDipelajariState.value = obj.optString("skill_dipelajari", "")
        pengalamanState.value = obj.optString("pengalaman", "")
        programSekolahState.value = obj.optString("program_sekolah", "")
        val editedBy = obj.optString("edited_by", "")
        val editTime = obj.optString("edit_time", "")
        if (editedBy.isNotEmpty() && editTime.isNotEmpty()) {
            editInfoState.value = "Diperbarui oleh: $editedBy pada $editTime"
        }
    }

    private fun saveData() {
        if (nisState.value.isEmpty()) {
            Toast.makeText(this, "NIS tidak boleh kosong", Toast.LENGTH_SHORT).show()
            return
        }
        val siswa = datasiswa(
            nis = nisState.value.trim(),
            pass = passState.value.trim(), // Memasukkan password ke class data
            rencanaPascaStudi = rencanaPascaStudiState.value.trim(),
            jurusanImpian1 = jurusanImpian1State.value.trim(),
            jurusanImpian2 = jurusanImpian2State.value.trim(),
            kampusImpian1 = kampusImpian1State.value.trim(),
            kampusImpian2 = kampusImpian2State.value.trim(),
            bidangKarier = bidangKarierState.value.trim(),
            mapelFavorit = mapelFavoritState.value.trim(),
            skillDimiliki = skillDimilikiState.value.trim(),
            skillDipelajari = skillDipelajariState.value.trim(),
            pengalaman = pengalamanState.value.trim(),
            programSekolah = programSekolahState.value.trim(),
            editedBy = prefs.getString("namalengkap", "")
        )

        if (isEditModeState.value) {
            updateSiswa(siswa)
        } else {
            insertSiswa(siswa)
        }
    }

    private fun insertSiswa(siswa: datasiswa) {
        isLoadingState.value = true
        val request = object : JsonObjectRequest(
            Method.POST, "$SMANIA_URL/android/api_siswa.php", siswaToJson(siswa),
            { response ->
                isLoadingState.value = false
                if (response.optString("status") == "success") {
                    Toast.makeText(this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, response.optString("message", "Gagal menyimpan"), Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoadingState.value = false
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        ) { override fun getBodyContentType() = "application/json; charset=utf-8" }
        requestQueue.add(request)
    }

    private fun updateSiswa(siswa: datasiswa) {
        isLoadingState.value = true
        val request = object : JsonObjectRequest(
            Method.PUT, "$SMANIA_URL/android/api_siswa.php?nis=${siswa.nis}", siswaToJson(siswa),
            { response ->
                isLoadingState.value = false
                if (response.optString("status") == "success") {
                    Toast.makeText(this, "Data berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, response.optString("message", "Gagal update"), Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoadingState.value = false
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        ) { override fun getBodyContentType() = "application/json; charset=utf-8" }
        requestQueue.add(request)
    }

    private fun siswaToJson(siswa: datasiswa): JSONObject {
        return JSONObject().apply {
            put("nis", siswa.nis)
            siswa.pass?.let { put("pass", it) } // Mengirim Password ke Backend
            siswa.rencanaPascaStudi?.let { put("rencana_pasca_studi", it) }
            siswa.jurusanImpian1?.let { put("jurusan_impian_1", it) }
            siswa.jurusanImpian2?.let { put("jurusan_impian_2", it) }
            siswa.kampusImpian1?.let { put("kampus_impian_1", it) }
            siswa.kampusImpian2?.let { put("kampus_impian_2", it) }
            siswa.bidangKarier?.let { put("bidang_karier", it) }
            siswa.mapelFavorit?.let { put("mapel_favorit", it) }
            siswa.skillDimiliki?.let { put("skill_dimiliki", it) }
            siswa.skillDipelajari?.let { put("skill_dipelajari", it) }
            siswa.pengalaman?.let { put("pengalaman", it) }
            siswa.programSekolah?.let { put("program_sekolah", it) }
            siswa.editedBy?.let { put("edited_by", it) }
        }
    }

    private fun resetid() {
        isLoadingState.value = true
        val params = HashMap<String, String>().apply {
            put("id", idState.value)
            put("nis", nisState.value)
            put("nama", namaState.value)
            put("pass", passState.value)
            put("kelas", kelasState.value)
            put("guruwali", guruWaliState.value)
            put("device_id", "")
        }

        val request = object : StringRequest(
            Method.POST, "$BASE_URL/update_siswa.php",
            { response ->
                isLoadingState.value = false
                try {
                    val json = JSONObject(response)
                    if (json.getBoolean("success")) {
                        deviceIdState.value = ""
                        Toast.makeText(this, "Device ID siswa ${namaState.value} berhasil direset", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(this, "Error: $response", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoadingState.value = false
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        ) {
            @Throws(AuthFailureError::class)
            override fun getParams(): Map<String, String> = params
        }
        requestQueue.add(request)
    }


    private fun ambilmantab() {
        val request = JsonArrayRequest(
            Request.Method.GET, AppConstants.BASE_URL + "api_mantab.php", null,
            { response ->
                programListState.clear()
                for (i in 0 until response.length()) { programListState.add(response.getString(i)) }
            }, { }
        )
        requestQueue.add(request)
    }
}

// Data Class diperbarui dengan Password
data class datasiswa(
    var nis: String,
    var pass: String? = null,
    var rencanaPascaStudi: String? = null,
    var jurusanImpian1: String? = null,
    var jurusanImpian2: String? = null,
    var kampusImpian1: String? = null,
    var kampusImpian2: String? = null,
    var bidangKarier: String? = null,
    var mapelFavorit: String? = null,
    var skillDimiliki: String? = null,
    var skillDipelajari: String? = null,
    var pengalaman: String? = null,
    var programSekolah: String? = null,
    var editedBy: String? = null,
    var editTime: String? = null
)

@Composable
fun EditSiswaScreen(
    isLoading: Boolean,
    isEditMode: Boolean,
    nama: String,
    nis: String,
    nisn: String,
    kelas: String,
    guruWali: String,
    pass: String,
    onPassChange: (String) -> Unit,
    editInfo: String,
    rencanaPascaStudi: String,
    onRencanaChange: (String) -> Unit,
    jurusanImpian1: String,
    onJurusan1Change: (String) -> Unit,
    jurusanImpian2: String,
    onJurusan2Change: (String) -> Unit,
    kampusImpian1: String,
    onKampus1Change: (String) -> Unit,
    kampusImpian2: String,
    onKampus2Change: (String) -> Unit,
    bidangKarier: String,
    onBidangKarierChange: (String) -> Unit,
    mapelFavorit: String,
    onMapelFavoritChange: (String) -> Unit,
    skillDimiliki: String,
    onSkillDimilikiChange: (String) -> Unit,
    skillDipelajari: String,
    onSkillDipelajariChange: (String) -> Unit,
    pengalaman: String,
    onPengalamanChange: (String) -> Unit,
    programSekolah: String,
    onProgramSekolahChange: (String) -> Unit,
    jurusanList: List<String>,
    kampusList: List<String>,
    programList: List<String>,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onResetDeviceId: () -> Unit
) {
    val scrollState = rememberScrollState()
    val expressiveFieldShape = RoundedCornerShape(20.dp)
    val expressiveCardShape = RoundedCornerShape(32.dp)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (nama.isNotBlank()) nama else "Profil Siswa",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.padding(start = 8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                tonalElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onResetDeviceId,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset ID", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onSaveClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 18.dp),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan Data", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // Section 1: Akademik & Sistem
                SectionHeader(
                    icon = Icons.Rounded.AccountCircle,
                    title = "Data Akademik & Sistem",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )

                Surface(shape = expressiveCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        ExpressiveReadOnlyField(value = nis, label = "NIS", shape = expressiveFieldShape)
                        ExpressiveReadOnlyField(value = nisn, label = "NISN", shape = expressiveFieldShape)

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            ExpressiveReadOnlyField(value = kelas, label = "Kelas", shape = expressiveFieldShape, modifier = Modifier.weight(1f))
                            ExpressiveReadOnlyField(value = guruWali, label = "Wali Kelas", shape = expressiveFieldShape, modifier = Modifier.weight(1.5f))
                        }

                        // Password kini bisa diedit (Device ID dihapus dari list ini)
                        ExpressiveTextField(
                            value = pass,
                            onValueChange = onPassChange,
                            label = "Password Login Siswa",
                            shape = expressiveFieldShape
                        )
                    }
                }

                // Section 2: Studi & Karir
                SectionHeader(
                    icon = Icons.Rounded.School,
                    title = "Rencana Studi & Karier",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Surface(shape = expressiveCardShape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        ExpressiveTextField(value = rencanaPascaStudi, onValueChange = onRencanaChange, label = "Rencana Pasca Studi", shape = expressiveFieldShape)
                        ExpressiveTextField(value = jurusanImpian1, onValueChange = onJurusan1Change, label = "Jurusan Impian 1", shape = expressiveFieldShape)
                        ExpressiveTextField(value = jurusanImpian2, onValueChange = onJurusan2Change, label = "Jurusan Impian 2", shape = expressiveFieldShape)
                        ExpressiveTextField(value = kampusImpian1, onValueChange = onKampus1Change, label = "Kampus Impian 1", shape = expressiveFieldShape)
                        ExpressiveTextField(value = kampusImpian2, onValueChange = onKampus2Change, label = "Kampus Impian 2", shape = expressiveFieldShape)
                        ExpressiveTextField(value = bidangKarier, onValueChange = onBidangKarierChange, label = "Bidang Karier", shape = expressiveFieldShape)
                        ExpressiveTextField(value = mapelFavorit, onValueChange = onMapelFavoritChange, label = "Mapel Favorit", shape = expressiveFieldShape)
                        ExpressiveTextField(value = skillDimiliki, onValueChange = onSkillDimilikiChange, label = "Skill yang Dimiliki", shape = expressiveFieldShape)
                        ExpressiveTextField(value = skillDipelajari, onValueChange = onSkillDipelajariChange, label = "Skill yang Ingin Dipelajari", shape = expressiveFieldShape)
                        ExpressiveTextField(value = pengalaman, onValueChange = onPengalamanChange, label = "Pengalaman Organisasi / Prestasi", shape = expressiveFieldShape, minLines = 3)
                        AutocompleteTextField(value = programSekolah, onValueChange = onProgramSekolahChange, label = "Program Sekolah / Mantab", suggestions = programList, shape = expressiveFieldShape)
                    }
                }

                if (editInfo.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
                        Text(text = editInfo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium, modifier = Modifier.padding(16.dp), textAlign = TextAlign.Center)
                    }
                }
                Spacer(modifier = Modifier.height(100.dp))
            }

            if (isLoading) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest, shadowElevation = 12.dp, modifier = Modifier.size(96.dp)) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { LoadingInd() }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text("Menyimpan data...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.surfaceContainerHighest)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Komponen UI Pendukung (Bagian ini tidak ada perubahan logika)
// -------------------------------------------------------------

@Composable
fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, containerColor: Color, contentColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(start = 4.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = containerColor, modifier = Modifier.size(48.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp)) }
        }
        Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ExpressiveReadOnlyField(value: String, label: String, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = {},
        label = { Text(label, fontWeight = FontWeight.Medium) },
        readOnly = true,
        shape = shape,
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
            disabledBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent,
            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

@Composable
fun ExpressiveTextField(value: String, onValueChange: (String) -> Unit, label: String, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier = Modifier, minLines: Int = 1) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        shape = shape,
        modifier = modifier.fillMaxWidth(),
        minLines = minLines,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteTextField(value: String, onValueChange: (String) -> Unit, label: String, suggestions: List<String>, shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp)) {
    var expanded by remember { mutableStateOf(false) }
    val filteredSuggestions = remember(value, suggestions) {
        if (value.isBlank()) suggestions else suggestions.filter { it.contains(value, ignoreCase = true) }
    }

    ExposedDropdownMenuBox(expanded = expanded && filteredSuggestions.isNotEmpty(), onExpandedChange = { expanded = it }, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = true
            },
            label = { Text(label) },
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
        )
        if (filteredSuggestions.isNotEmpty()) {
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                filteredSuggestions.forEach { suggestion ->
                    DropdownMenuItem(text = { Text(suggestion, color = MaterialTheme.colorScheme.onSurface) }, onClick = { onValueChange(suggestion); expanded = false })
                }
            }
        }
    }
}