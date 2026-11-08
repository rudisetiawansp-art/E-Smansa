package id.rudissp.esmansa.jurtu

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

class TambahJurtu : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private var jurnalId: String = ""
    private var nama: String = ""
    private var selectedPhotoUri: Uri? = null
    private var selectedBitmap: Bitmap? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        nama = prefs.getString("namalengkap", "") ?: ""

        val mode = intent.getStringExtra("mode") ?: ""
        val isEditMode = mode == "editmode"

        jurnalId = intent.getStringExtra("id") ?: ""
        val initTanggal = intent.getStringExtra("tanggal") ?: SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val initJam1 = intent.getStringExtra("jam1") ?: "08:00"
        val initJam2 = intent.getStringExtra("jam2") ?: "10:00"
        val initRincian = intent.getStringExtra("rincian") ?: ""
        val initFoto = intent.getStringExtra("foto") ?: ""

        setContent {
            AppTheme {
                TambahJurtuScreen(
                    isEditMode = isEditMode,
                    initTanggal = initTanggal,
                    initJam1 = initJam1,
                    initJam2 = initJam2,
                    initRincian = initRincian,
                    initFoto = initFoto,
                    selectedPhotoUri = selectedPhotoUri,
                    selectedBitmap = selectedBitmap,
                    onPhotoSelected = { uri ->
                        selectedPhotoUri = uri
                        selectedBitmap = null
                    },
                    onBitmapSelected = { bmp ->
                        selectedBitmap = bmp
                        selectedPhotoUri = null
                    },
                    onBackClick = { finish() },
                    onSave = { tanggal, jam1, jam2, rincian ->
                        submitData(tanggal, jam1, jam2, rincian)
                    }
                )
            }
        }
    }

    private fun submitData(tanggal: String, jam1: String, jam2: String, rincian: String) {
        if (tanggal.isEmpty() || jam1.isEmpty() || jam2.isEmpty() || rincian.isEmpty()) {
            Toast.makeText(this, "Lengkapi semua data", Toast.LENGTH_SHORT).show()
            return
        }

        var fotoBase64 = ""
        try {
            val bitmapToUpload = if (selectedBitmap != null) {
                selectedBitmap
            } else if (selectedPhotoUri != null) {
                if (Build.VERSION.SDK_INT < 28) {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(contentResolver, selectedPhotoUri)
                } else {
                    val source = ImageDecoder.createSource(contentResolver, selectedPhotoUri!!)
                    ImageDecoder.decodeBitmap(source)
                }
            } else {
                null
            }

            bitmapToUpload?.let { bmp ->
                val stream = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 50, stream)
                val byteArray = stream.toByteArray()
                fotoBase64 = Base64.encodeToString(byteArray, Base64.DEFAULT)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal memproses gambar", Toast.LENGTH_SHORT).show()
            return
        }

        val queue = Volley.newRequestQueue(this)
        val url = AppConstants.TAMBAH_JURTU

        val stringRequest = object : StringRequest(
            Method.POST, url,
            { _ ->
                Toast.makeText(this, "Jurnal Kegiatan Berhasil Ditambahkan", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, Jurtu::class.java))
                finish()
            },
            { error ->
                Toast.makeText(this, "Error: ${error.message}", Toast.LENGTH_LONG).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                params["nama"] = nama
                params["tanggal"] = tanggal
                params["jam1"] = jam1
                params["jam2"] = jam2
                params["kegiatan"] = rincian
                if (fotoBase64.isNotEmpty()) {
                    params["foto"] = fotoBase64
                }
                return params
            }
        }

        stringRequest.retryPolicy = DefaultRetryPolicy(
            10000,
            DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
            DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        )

        queue.add(stringRequest)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TambahJurtuScreen(
    isEditMode: Boolean,
    initTanggal: String,
    initJam1: String,
    initJam2: String,
    initRincian: String,
    initFoto: String,
    selectedPhotoUri: Uri?,
    selectedBitmap: Bitmap?,
    onPhotoSelected: (Uri) -> Unit,
    onBitmapSelected: (Bitmap) -> Unit,
    onBackClick: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var tanggal by remember { mutableStateOf(initTanggal) }
    var jam1 by remember { mutableStateOf(initJam1) }
    var jam2 by remember { mutableStateOf(initJam2) }
    var rincian by remember { mutableStateOf(initRincian) }

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            tanggal = format.format(calendar.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val timePicker1 = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            jam1 = String.format("%02d:%02d", hourOfDay, minute)
        },
        8, 0, true
    )

    val timePicker2 = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            jam2 = String.format("%02d:%02d", hourOfDay, minute)
        },
        10, 0, true
    )

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPhotoSelected(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            onBitmapSelected(bitmap)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Jurnal" else "Buat Jurnal Baru",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onSave(tanggal, jam1, jam2, rincian)
                        }
                    ) {
                        Icon(
                            imageVector = if (isEditMode) Icons.Default.Update else Icons.Default.Save,
                            contentDescription = "Simpan"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = tanggal,
                onValueChange = {},
                readOnly = true,
                label = { Text("Tanggal") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { datePicker.show() },
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                trailingIcon = {
                    IconButton(onClick = { datePicker.show() }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Pilih Tanggal")
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = jam1,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mulai") },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { timePicker1.show() },
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    trailingIcon = {
                        IconButton(onClick = { timePicker1.show() }) {
                            Icon(Icons.Default.AccessTime, contentDescription = null)
                        }
                    }
                )

                Text("s.d.", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = jam2,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Selesai") },
                    modifier = Modifier
                        .weight(1f)
                        .clickable { timePicker2.show() },
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    trailingIcon = {
                        IconButton(onClick = { timePicker2.show() }) {
                            Icon(Icons.Default.AccessTime, contentDescription = null)
                        }
                    }
                )
            }

            OutlinedTextField(
                value = rincian,
                onValueChange = { rincian = it },
                label = { Text("Rincian Kegiatan") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { photoLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih Foto")
                }

                Button(
                    onClick = { cameraLauncher.launch(null) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ambil Foto")
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (selectedBitmap != null) {
                    SubcomposeAsyncImage(
                        model = selectedBitmap,
                        contentDescription = "Preview Foto",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (selectedPhotoUri != null) {
                    SubcomposeAsyncImage(
                        model = selectedPhotoUri,
                        contentDescription = "Preview Foto",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else if (isEditMode && initFoto.isNotEmpty()) {
                    SubcomposeAsyncImage(
                        model = AppConstants.BASE_URL + initFoto,
                        contentDescription = "Foto Jurnal",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("Belum ada Foto dipilih", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
