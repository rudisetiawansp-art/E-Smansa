package id.rudissp.esmansa.buku

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

class TambahBuku : ComponentActivity() {

    private var base64Depan: String = ""
    private var base64Samping: String = ""

    private var bitmapDepan by mutableStateOf<Bitmap?>(null)
    private var bitmapSamping by mutableStateOf<Bitmap?>(null)

    private val takePictureDepan = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            bitmapDepan = bitmap
            base64Depan = encodeImageToBase64(bitmap)
        }
    }

    private val takePictureSamping = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            bitmapSamping = bitmap
            base64Samping = encodeImageToBase64(bitmap)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mode = intent.getStringExtra("mode") ?: ""
        val isEditMode = mode == "editmode"

        val initNoBuku = intent.getStringExtra("nobuku") ?: ""
        val initJudul = intent.getStringExtra("judul") ?: ""
        val initPenulis = intent.getStringExtra("penulis") ?: ""
        val initPenerbit = intent.getStringExtra("penerbit") ?: ""
        val initHarga = intent.getStringExtra("harga") ?: ""
        val initSumberDana = intent.getStringExtra("sumberdana") ?: ""
        val initJumlah = intent.getStringExtra("jumlah") ?: ""
        val initJenis = intent.getStringExtra("jenis") ?: ""
        val initFotoDepan = intent.getStringExtra("foto_depan") ?: ""
        val initFotoSamping = intent.getStringExtra("foto_samping") ?: ""
        val initTanggalBeli = intent.getStringExtra("tanggalbeli") ?: ""

        setContent {
            AppTheme {
                TambahBukuScreen(
                    isEditMode = isEditMode,
                    initNoBuku = initNoBuku,
                    initJudul = initJudul,
                    initPenulis = initPenulis,
                    initPenerbit = initPenerbit,
                    initHarga = initHarga,
                    initSumberDana = initSumberDana,
                    initJumlah = initJumlah,
                    initJenis = initJenis,
                    initFotoDepan = initFotoDepan,
                    initFotoSamping = initFotoSamping,
                    initTanggalBeli = initTanggalBeli,
                    bitmapDepan = bitmapDepan,
                    bitmapSamping = bitmapSamping,
                    onKameraDepan = { takePictureDepan.launch(null) },
                    onKameraSamping = { takePictureSamping.launch(null) },
                    onBackClick = { finish() },
                    onSave = { tanggal, noBuku, judul, penulis, penerbit, harga, sumberDana, jumlah, jenis ->
                        if (isEditMode) {
                            updateDataBuku(tanggal, noBuku, judul, penulis, penerbit, harga, sumberDana, jumlah, jenis)
                        } else {
                            simpanDataBuku(tanggal, noBuku, judul, penulis, penerbit, harga, sumberDana, jumlah, jenis)
                        }
                    }
                )
            }
        }
    }

    private fun encodeImageToBase64(bm: Bitmap): String {
        val baos = ByteArrayOutputStream()
        bm.compress(Bitmap.CompressFormat.JPEG, 80, baos)
        val b = baos.toByteArray()
        return Base64.encodeToString(b, Base64.DEFAULT)
    }

    private fun simpanDataBuku(
        tanggal: String, noBuku: String, judul: String, penulis: String,
        penerbit: String, harga: String, sumberDana: String, jumlah: String, jenis: String
    ) {
        if (noBuku.isEmpty() || judul.isEmpty() || penulis.isEmpty() || penerbit.isEmpty() ||
            harga.isEmpty() || sumberDana.isEmpty() || jumlah.isEmpty() || jenis.isEmpty() ||
            base64Depan.isEmpty() || base64Samping.isEmpty()
        ) {
            Toast.makeText(this, "Data belum lengkap!! Pastikan foto juga sudah terisi.", Toast.LENGTH_SHORT).show()
            return
        }

        val stringRequest = object : StringRequest(
            Method.POST, AppConstants.TAMBAH_BUKU,
            { response ->
                try {
                    val jsonObject = JSONObject(response)
                    val status = jsonObject.optBoolean("status", false)
                    val pesan = jsonObject.optString("pesan", "")

                    if (status) {
                        Toast.makeText(this, "Berhasil: $pesan", Toast.LENGTH_SHORT).show()
                        Handler(Looper.getMainLooper()).postDelayed({
                            startActivity(Intent(this, BukuActivity::class.java))
                            finish()
                        }, 500)
                    } else {
                        Toast.makeText(this, "Gagal: $pesan", Toast.LENGTH_LONG).show()
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error parsing data", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                Toast.makeText(this, "Error koneksi: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                params["tanggalbeli"] = tanggal
                params["nobuku"] = noBuku
                params["judul"] = judul
                params["penulis"] = penulis
                params["penerbit"] = penerbit
                params["harga"] = harga
                params["sumberdana"] = sumberDana
                params["jumlah"] = jumlah
                params["jenis"] = jenis
                params["foto_depan"] = base64Depan
                params["foto_samping"] = base64Samping
                return params
            }
        }

        Volley.newRequestQueue(this).add(stringRequest)
    }

    private fun updateDataBuku(
        tanggal: String, noBuku: String, judul: String, penulis: String,
        penerbit: String, harga: String, sumberDana: String, jumlah: String, jenis: String
    ) {
        val stringRequest = object : StringRequest(
            Method.POST, AppConstants.EDIT_BUKU,
            { _ ->
                Toast.makeText(this, "Berhasil mengedit data Buku", Toast.LENGTH_SHORT).show()
                Handler(Looper.getMainLooper()).postDelayed({
                    startActivity(Intent(this, BukuActivity::class.java))
                    finish()
                }, 500)
            },
            { error ->
                Toast.makeText(this, "Gagal: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                val params = HashMap<String, String>()
                params["tanggalbeli"] = tanggal
                params["nobuku"] = noBuku
                params["judul"] = judul
                params["penulis"] = penulis
                params["penerbit"] = penerbit
                params["harga"] = harga
                params["sumberdana"] = sumberDana
                params["jumlah"] = jumlah
                params["jenis"] = jenis

                if (base64Depan.isNotEmpty()) {
                    params["foto_depan"] = base64Depan
                }
                if (base64Samping.isNotEmpty()) {
                    params["foto_samping"] = base64Samping
                }
                return params
            }
        }

        Volley.newRequestQueue(this).add(stringRequest)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TambahBukuScreen(
    isEditMode: Boolean,
    initNoBuku: String,
    initJudul: String,
    initPenulis: String,
    initPenerbit: String,
    initHarga: String,
    initSumberDana: String,
    initJumlah: String,
    initJenis: String,
    initFotoDepan: String,
    initFotoSamping: String,
    initTanggalBeli: String,
    bitmapDepan: Bitmap?,
    bitmapSamping: Bitmap?,
    onKameraDepan: () -> Unit,
    onKameraSamping: () -> Unit,
    onBackClick: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var tanggal by remember { mutableStateOf(initTanggalBeli) }
    var noBuku by remember { mutableStateOf(initNoBuku) }
    var judul by remember { mutableStateOf(initJudul) }
    var penulis by remember { mutableStateOf(initPenulis) }
    var penerbit by remember { mutableStateOf(initPenerbit) }
    var harga by remember { mutableStateOf(initHarga) }
    var jumlah by remember { mutableStateOf(initJumlah) }

    val sumberDanaOptions = listOf("Dana Pribadi", "Dana BOS", "Hibah", "Hadiah")
    var sumberDana by remember { mutableStateOf(initSumberDana) }
    var sumberDanaExpanded by remember { mutableStateOf(false) }

    val jenisBukuOptions = listOf("Fiksi", "Non Fiksi", "Referensi", "Pegangan Guru", "Buku Teks")
    var jenis by remember { mutableStateOf(initJenis) }
    var jenisExpanded by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance()
    val datePicker = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            tanggal = format.format(calendar.time)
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
                        text = if (isEditMode) "Perbarui Data Buku" else "Input Koleksi Baru",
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

            // Bagian Foto diletakkan paling atas sebagai Hero Visual
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Kamera Depan Container
                ElevatedCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                        .clickable { onKameraDepan() },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerHigh),
                    elevation = CardDefaults.elevatedCardElevation(2.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmapDepan != null) {
                            SubcomposeAsyncImage(
                                model = bitmapDepan,
                                contentDescription = "Foto Depan",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (isEditMode && initFotoDepan.isNotEmpty()) {
                            SubcomposeAsyncImage(
                                model = "https://sman1sukorejo.sch.id/elgrassio/uploads/$initFotoDepan",
                                contentDescription = "Foto Depan",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp),
                                    tint = scheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Sampul Depan", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Kamera Samping Container
                ElevatedCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(180.dp)
                        .clickable { onKameraSamping() },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = scheme.surfaceContainerHigh),
                    elevation = CardDefaults.elevatedCardElevation(2.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmapSamping != null) {
                            SubcomposeAsyncImage(
                                model = bitmapSamping,
                                contentDescription = "Foto Samping",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else if (isEditMode && initFotoSamping.isNotEmpty()) {
                            SubcomposeAsyncImage(
                                model = "https://sman1sukorejo.sch.id/elgrassio/uploads/$initFotoSamping",
                                contentDescription = "Foto Samping",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp),
                                    tint = scheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Sisi Samping", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Text(
                text = "Detail Informasi Buku",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = scheme.onSurface,
                modifier = Modifier.padding(top = 8.dp)
            )

            // Form Fields dibungkus ElevatedCard besar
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
                        value = noBuku,
                        onValueChange = { if (!isEditMode) noBuku = it },
                        label = { Text("Nomor Induk Buku") },
                        enabled = !isEditMode,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )

                    OutlinedTextField(
                        value = judul,
                        onValueChange = { judul = it },
                        label = { Text("Judul Buku") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    OutlinedTextField(
                        value = penulis,
                        onValueChange = { penulis = it },
                        label = { Text("Penulis") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    OutlinedTextField(
                        value = penerbit,
                        onValueChange = { penerbit = it },
                        label = { Text("Penerbit") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = jenisExpanded,
                            onExpandedChange = { jenisExpanded = !jenisExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = jenis,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Kategori") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = jenisExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = jenisExpanded,
                                onDismissRequest = { jenisExpanded = false },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                jenisBukuOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            jenis = option
                                            jenisExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = jumlah,
                            onValueChange = { jumlah = it },
                            label = { Text("Jml") },
                            modifier = Modifier.weight(0.4f),
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = scheme.outlineVariant.copy(alpha = 0.5f))

                    OutlinedTextField(
                        value = tanggal,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tanggal Pengadaan") },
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = sumberDanaExpanded,
                            onExpandedChange = { sumberDanaExpanded = !sumberDanaExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = sumberDana,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Sumber Dana") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sumberDanaExpanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = sumberDanaExpanded,
                                onDismissRequest = { sumberDanaExpanded = false },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                sumberDanaOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            sumberDana = option
                                            sumberDanaExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = harga,
                            onValueChange = { harga = it },
                            label = { Text("Harga (Rp)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Action Button Expressive (Pill Shape)
            Button(
                onClick = {
                    onSave(tanggal, noBuku, judul, penulis, penerbit, harga, sumberDana, jumlah, jenis)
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
                    text = if (isEditMode) "Perbarui Koleksi" else "Simpan Koleksi",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}