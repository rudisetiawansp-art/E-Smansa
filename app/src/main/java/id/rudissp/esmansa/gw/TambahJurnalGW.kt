package id.rudissp.esmansa.gw

import android.app.DatePickerDialog
import android.content.Intent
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.DefaultRetryPolicy
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

class TambahJurnalGW : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private var jurnalId: String = ""
    private var selectedPhotoUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)

        val mode = intent.getStringExtra("mode") ?: ""
        val isEditMode = mode == "editmode"

        jurnalId = intent.getStringExtra("id") ?: ""
        val initTanggal = intent.getStringExtra("tanggal") ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val initNama = intent.getStringExtra("nama") ?: ""
        val initTopik = intent.getStringExtra("topik") ?: ""
        val initBentuk = intent.getStringExtra("bentuk") ?: ""
        val initTinjut = intent.getStringExtra("tinjut") ?: ""
        val initCatatan = intent.getStringExtra("catatan") ?: ""
        val initFoto = intent.getStringExtra("foto") ?: ""

        setContent {
            AppTheme {
                TambahJurnalGWScreen(
                    isEditMode = isEditMode,
                    initTanggal = initTanggal,
                    initNama = initNama,
                    initTopik = initTopik,
                    initBentuk = initBentuk,
                    initTinjut = initTinjut,
                    initCatatan = initCatatan,
                    initFoto = initFoto,
                    selectedPhotoUri = selectedPhotoUri,
                    onPhotoSelected = { uri -> selectedPhotoUri = uri },
                    onBackClick = { finish() },
                    onSave = { tanggal, nama, topik, bentuk, tinjut, catatan ->
                        if (isEditMode) {
                            updateJurnal(tanggal, nama, topik, bentuk, tinjut, catatan)
                        } else {
                            uploadData(tanggal, nama, topik, bentuk, tinjut, catatan)
                        }
                    }
                )
            }
        }
    }

    private fun uploadData(
        tanggal: String, nama: String, topik: String,
        bentuk: String, tinjut: String, catatan: String
    ) {
        val user = prefs.getString("username", "") ?: ""

        if (tanggal.isEmpty() || nama.isEmpty() || topik.isEmpty() ||
            bentuk.isEmpty() || tinjut.isEmpty() || catatan.isEmpty()
        ) {
            Toast.makeText(this, "Semua data harus diisi!", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedPhotoUri == null) {
            Toast.makeText(this, "Pilih foto dokumentasi terlebih dahulu!", Toast.LENGTH_SHORT).show()
            return
        }

        var fotoBase64 = ""
        selectedPhotoUri?.let { uri ->
            try {
                val bitmap = if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(contentResolver, uri)
                } else {
                    val source = ImageDecoder.createSource(contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                }
                val stream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 50, stream)
                val byteArray = stream.toByteArray()
                fotoBase64 = Base64.encodeToString(byteArray, Base64.DEFAULT)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.TAMBAH_JURNALGW

        val stringRequest = object : StringRequest(
            Method.POST, url,
            { _ ->
                Toast.makeText(this, "Jurnal Perwalian berhasil ditambahkan", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, GWJurnal::class.java))
                finish()
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                return mutableMapOf(
                    "tanggal" to tanggal,
                    "nama" to nama,
                    "topik" to topik,
                    "bentuk" to bentuk,
                    "tinjut" to tinjut,
                    "catatan" to catatan,
                    "foto" to fotoBase64,
                    "wali" to user
                )
            }
        }
        stringRequest.retryPolicy = DefaultRetryPolicy(0, 0, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT)
        queue.add(stringRequest)
    }

    private fun updateJurnal(
        tanggal: String, nama: String, topik: String,
        bentuk: String, tinjut: String, catatan: String
    ) {
        val url = AppConstants.EIDT_JURNALGW
        val wali = prefs.getString("username", "") ?: ""

        var fotoBase64 = ""
        selectedPhotoUri?.let { uri ->
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes() ?: byteArrayOf()
                fotoBase64 = Base64.encodeToString(bytes, Base64.DEFAULT)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val stringRequest = object : StringRequest(
            Method.POST, url,
            { response ->
                try {
                    val obj = JSONObject(response)
                    if (obj.optBoolean("success", false)) {
                        Toast.makeText(this, "Jurnal berhasil diupdate", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this, obj.optString("message", "Gagal update"), Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error parsing response", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                params["id"] = jurnalId
                params["tanggal"] = tanggal
                params["nama"] = nama
                params["topik"] = topik
                params["bentuk"] = bentuk
                params["tinjut"] = tinjut
                params["catatan"] = catatan
                params["wali"] = wali
                if (fotoBase64.isNotEmpty()) {
                    params["foto"] = fotoBase64
                }
                return params
            }
        }
        Volley.newRequestQueue(this).add(stringRequest)
    }
}

@Composable
fun TambahJurnalGWScreen(
    isEditMode: Boolean,
    initTanggal: String,
    initNama: String,
    initTopik: String,
    initBentuk: String,
    initTinjut: String,
    initCatatan: String,
    initFoto: String,
    selectedPhotoUri: Uri?,
    onPhotoSelected: (Uri) -> Unit,
    onBackClick: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var tanggal by remember { mutableStateOf(initTanggal) }
    var nama by remember { mutableStateOf(initNama) }
    var topik by remember { mutableStateOf(initTopik) }
    var bentuk by remember { mutableStateOf(initBentuk) }
    var tinjut by remember { mutableStateOf(initTinjut) }
    var catatan by remember { mutableStateOf(initCatatan) }

    val bentukOptions = listOf("Konseling Individu", "Diskusi Kelompok")
    var bentukExpanded by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            tanggal = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri)
        }
    }

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Perbarui Jurnal" else "Jurnal Pendampingan",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Photo Section: Diatur paling atas
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clickable { photoLauncher.launch("image/*") },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerHigh),
                elevation = CardDefaults.elevatedCardElevation(2.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedPhotoUri != null) {
                        SubcomposeAsyncImage(
                            model = selectedPhotoUri,
                            contentDescription = "Preview Foto",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            loading = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                }
                            }
                        )
                    } else if (isEditMode && initFoto.isNotEmpty()) {
                        SubcomposeAsyncImage(
                            model = initFoto,
                            contentDescription = "Foto Jurnal",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            loading = {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                                }
                            }
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = scheme.onSurfaceVariant
                            )
                            Text(
                                "Pilih Foto Dokumentasi",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "Rincian Pendampingan",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Expressive Form Container
            ElevatedCard(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerLowest),
                elevation = CardDefaults.elevatedCardElevation(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    OutlinedTextField(
                        value = tanggal,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Pelaksanaan") },
                        modifier = Modifier
                            .fillMaxWidth()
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
                                Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Tanggal")
                            }
                        }
                    )

                    OutlinedTextField(
                        value = nama,
                        onValueChange = { nama = it },
                        label = { Text("Nama Siswa") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp)
                    )

                    OutlinedTextField(
                        value = topik,
                        onValueChange = { topik = it },
                        label = { Text("Topik / Isu Permasalahan") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp)
                    )

                    ExposedDropdownMenuBox(
                        expanded = bentukExpanded,
                        onExpandedChange = { bentukExpanded = !bentukExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = bentuk,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Bentuk Pendampingan") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = bentukExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = bentukExpanded,
                            onDismissRequest = { bentukExpanded = false },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            bentukOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        bentuk = option
                                        bentukExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = scheme.outlineVariant.copy(alpha = 0.5f))

                    OutlinedTextField(
                        value = tinjut,
                        onValueChange = { tinjut = it },
                        label = { Text("Tindak Lanjut") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp)
                    )

                    OutlinedTextField(
                        value = catatan,
                        onValueChange = { catatan = it },
                        label = { Text("Catatan / Evaluasi") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action Button Expressive (Pill Shape)
            Button(
                onClick = {
                    onSave(tanggal, nama, topik, bentuk, tinjut, catatan)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (isEditMode) Icons.Rounded.Update else Icons.Rounded.Save,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = if (isEditMode) "Perbarui Jurnal" else "Simpan Jurnal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}