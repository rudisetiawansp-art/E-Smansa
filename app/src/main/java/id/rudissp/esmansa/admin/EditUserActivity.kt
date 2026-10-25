package id.rudissp.esmansa.admin

import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.ui.theme.AppTheme
import id.rudissp.esmansa.loading.LoadingInd
import org.json.JSONObject
import androidx.core.content.edit

class EditUserActivity : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private var oldUsername: String = ""
    private var modeForm: String = "tambah"

    private val isLoadingState = mutableStateOf(false)
    private val namaState = mutableStateOf("")
    private val usernameState = mutableStateOf("")
    private val passwordState = mutableStateOf("")
    private val nipState = mutableStateOf("")
    private val statusState = mutableStateOf("")
    private val jenisState = mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        modeForm = intent.getStringExtra("mode") ?: "tambah"

        when (modeForm) {
            "user_edit" -> {
                oldUsername = prefs.getString("username", "") ?: ""
                if (oldUsername.isNotEmpty()) {
                    loadUserDetail(oldUsername)
                }
            }
            "edit" -> {
                oldUsername = intent.getStringExtra("username") ?: ""
                if (oldUsername.isNotEmpty()) {
                    loadUserDetail(oldUsername)
                }
            }
            else -> {
                // Mode tambah user baru (default values)
                statusState.value = "ASN"
                jenisState.value = "Guru"
            }
        }

        setContent {
            AppTheme {
                EditUserScreen(
                    modeForm = modeForm,
                    oldUsername = oldUsername,
                    isLoading = isLoadingState.value,
                    nama = namaState.value,
                    onNamaChange = { namaState.value = it },
                    username = usernameState.value,
                    onUsernameChange = { usernameState.value = it },
                    password = passwordState.value,
                    onPasswordChange = { passwordState.value = it },
                    nip = nipState.value,
                    onNipChange = { nipState.value = it },
                    status = statusState.value,
                    onStatusChange = { statusState.value = it },
                    jenis = jenisState.value,
                    onJenisChange = { jenisState.value = it },
                    onBackClick = { finish() },
                    onSaveOrUpdate = {
                        val inputNama = namaState.value.trim()
                        val inputUser = usernameState.value.trim()
                        val inputPass = passwordState.value.trim()
                        val inputNip = nipState.value.trim()
                        val inputStatus = statusState.value.trim()
                        val inputJenis = jenisState.value.trim()

                        if (inputUser.isEmpty() || inputNama.isEmpty()) {
                            Toast.makeText(
                                this,
                                "Username dan Nama tidak boleh kosong",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            if (modeForm == "tambah") {
                                tambahUser(
                                    username = inputUser,
                                    nama = inputNama,
                                    password = inputPass,
                                    nip = inputNip,
                                    status = inputStatus,
                                    jenis = inputJenis
                                )
                            } else {
                                updateUser(
                                    oldUserTarget = oldUsername,
                                    newUsername = inputUser,
                                    nama = inputNama,
                                    password = inputPass,
                                    nip = inputNip,
                                    status = inputStatus,
                                    jenis = inputJenis
                                )
                            }
                        }
                    },
                    onResetDeviceId = { resetDeviceID(oldUsername) },
                    onDeleteUser = { hapusUser(oldUsername) }
                )
            }
        }
    }

    private fun loadUserDetail(usernameTarget: String) {
        isLoadingState.value = true
        val url = "${AppConstants.GET_USER_DETAIL}?username=$usernameTarget"
        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoadingState.value = false
            try {
                val json = JSONObject(response)
                if (json.has("error")) {
                    Toast.makeText(this, json.getString("error"), Toast.LENGTH_SHORT).show()
                    return@StringRequest
                }

                namaState.value = json.optString("nama", "")
                usernameState.value = json.optString("username", "")
                passwordState.value = json.optString("password", "")
                nipState.value = json.optString("nip", "")
                statusState.value = json.optString("status", "")
                jenisState.value = json.optString("jenis", "")

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal parsing data", Toast.LENGTH_SHORT).show()
            }
        }, { error ->
            isLoadingState.value = false
            Toast.makeText(this, "Gagal mengambil data", Toast.LENGTH_SHORT).show()
            Log.e("EDIT_USER", "Volley error: ${error.message}")
        })
        Volley.newRequestQueue(this).add(request)
    }

    private fun updateUser(
        oldUserTarget: String,
        newUsername: String,
        nama: String,
        password: String,
        nip: String,
        status: String,
        jenis: String
    ) {
        isLoadingState.value = true
        val url = AppConstants.UPDATE_USER
        val request = object : StringRequest(Method.POST, url, { response ->
            isLoadingState.value = false
            try {
                val json = JSONObject(response)
                Toast.makeText(
                    this,
                    json.optString("success", json.optString("error")),
                    Toast.LENGTH_SHORT
                ).show()

                if (json.has("success")) {
                    val currentLoggedInUser = prefs.getString("username", "")
                    if (oldUserTarget == currentLoggedInUser) {
                        prefs.edit {
                            putString("username", newUsername)
                            putString("namalengkap", nama)
                            putString("password", password)
                            putString("nip", nip)
                            putString("status", status)
                            putString("jenis", jenis)
                        }
                    }
                    finish()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, { error ->
            isLoadingState.value = false
            Toast.makeText(this, "Gagal update: ${error.message}", Toast.LENGTH_SHORT).show()
        }) {
            override fun getParams() = mapOf(
                "old_username" to oldUserTarget,
                "username" to newUsername,
                "nama" to nama,
                "password" to password,
                "nip" to nip,
                "status" to status,
                "jenis" to jenis
            )
        }
        Volley.newRequestQueue(this).add(request)
    }

    private fun tambahUser(
        username: String,
        nama: String,
        password: String,
        nip: String,
        status: String,
        jenis: String
    ) {
        isLoadingState.value = true
        val url = AppConstants.TAMBAH_USER
        val request = object : StringRequest(Method.POST, url, { response ->
            isLoadingState.value = false
            try {
                val json = JSONObject(response)
                Toast.makeText(
                    this,
                    json.optString("success", json.optString("error")),
                    Toast.LENGTH_SHORT
                ).show()
                if (json.has("success")) finish()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, { error ->
            isLoadingState.value = false
            Toast.makeText(this, "Gagal tambah user: ${error.message}", Toast.LENGTH_SHORT).show()
        }) {
            override fun getParams() = mapOf(
                "username" to username,
                "nama" to nama,
                "password" to password,
                "nip" to nip,
                "status" to status,
                "jenis" to jenis
            )
        }
        Volley.newRequestQueue(this).add(request)
    }

    private fun resetDeviceID(usernameTarget: String) {
        isLoadingState.value = true
        val url = AppConstants.RESET_DEVICE_ID
        val request = object : StringRequest(Method.POST, url, { response ->
            isLoadingState.value = false
            try {
                val json = JSONObject(response)
                Toast.makeText(
                    this,
                    json.optString("success", json.optString("error")),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, { error ->
            isLoadingState.value = false
            Toast.makeText(this, "Gagal reset ID: ${error.message}", Toast.LENGTH_SHORT).show()
        }) {
            override fun getParams() = mapOf("username" to usernameTarget)
        }
        Volley.newRequestQueue(this).add(request)
    }

    private fun hapusUser(usernameTarget: String) {
        isLoadingState.value = true
        val url = AppConstants.HAPUS_USER
        val request = object : StringRequest(Method.POST, url, { response ->
            isLoadingState.value = false
            try {
                val json = JSONObject(response)
                if (json.has("success")) {
                    Toast.makeText(this, json.getString("success"), Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, json.getString("error"), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, { error ->
            isLoadingState.value = false
            Toast.makeText(this, "Gagal hapus user: ${error.message}", Toast.LENGTH_SHORT).show()
        }) {
            override fun getParams() = mapOf("username" to usernameTarget)
        }
        Volley.newRequestQueue(this).add(request)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditUserScreen(
    modeForm: String,
    oldUsername: String,
    isLoading: Boolean,
    nama: String,
    onNamaChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    nip: String,
    onNipChange: (String) -> Unit,
    status: String,
    onStatusChange: (String) -> Unit,
    jenis: String,
    onJenisChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onSaveOrUpdate: () -> Unit,
    onResetDeviceId: () -> Unit,
    onDeleteUser: () -> Unit
) {
    val pageTitle = when (modeForm) {
        "user_edit" -> "Edit Profil Saya"
        "edit" -> "Edit Data Pegawai"
        else -> "Tambah User Baru"
    }

    val isEditDisabled = (modeForm == "edit")
    val showAdminActions = (modeForm == "edit")

    var isPasswordVisible by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    var jenisExpanded by remember { mutableStateOf(false) }

    var showResetDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val statusOptions = remember {
        listOf("ASN", "PPPK Paruh Waktu", "GTT/PTT")
    }
    val jenisOptions = remember {
        listOf("Guru", "Operator Layanan Operasional", "Penata Layanan Operasional", "Satpam")
    }

    val scrollState = rememberScrollState()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Banner Avatar Expressive
                ElevatedCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (nama.isNotBlank()) nama else "Formulir Pengguna",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when (modeForm) {
                                    "user_edit" -> "Perbarui informasi pribadi dan akun Anda"
                                    "edit" -> "Mengelola akun @$oldUsername"
                                    else -> "Menambahkan staf / guru baru ke sistem"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isEditDisabled) {
                    // Alert Info bahwa Nama & Username terkunci untuk mode edit pegawai
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Username dan Nama Pegawai dikunci pada mode ini untuk menjaga konsistensi database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Card Section: Data Akun & Pribadi
                ElevatedCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Informasi Akun",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Input Nama
                        OutlinedTextField(
                            value = nama,
                            onValueChange = onNamaChange,
                            enabled = !isEditDisabled,
                            label = { Text("Nama Lengkap") },
                            placeholder = { Text("Masukkan nama lengkap") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOutline,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )

                        // Input Username
                        OutlinedTextField(
                            value = username,
                            onValueChange = onUsernameChange,
                            enabled = !isEditDisabled,
                            label = { Text("Username") },
                            placeholder = { Text("Masukkan username") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AlternateEmail,
                                    contentDescription = null
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )

                        // Input Password
                        OutlinedTextField(
                            value = password,
                            onValueChange = onPasswordChange,
                            label = { Text("Password") },
                            placeholder = { Text("Masukkan password akun") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (isPasswordVisible) "Sembunyikan password" else "Lihat password"
                                    )
                                }
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )

                        // Input NIP
                        OutlinedTextField(
                            value = nip,
                            onValueChange = onNipChange,
                            label = { Text("NIP") },
                            placeholder = { Text("Masukkan nomor NIP") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            )
                        )
                    }
                }

                // Card Section: Kepegawaian & Jabatan
                ElevatedCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Status Kepegawaian",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Dropdown Status Kepegawaian
                        ExposedDropdownMenuBox(
                            expanded = statusExpanded,
                            onExpandedChange = { statusExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = status,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Status Kepegawaian") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkOutline,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded)
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(
                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        enabled = true
                                    ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = statusExpanded,
                                onDismissRequest = { statusExpanded = false }
                            ) {
                                statusOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            onStatusChange(option)
                                            statusExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Dropdown Jenis Pegawai
                        ExposedDropdownMenuBox(
                            expanded = jenisExpanded,
                            onExpandedChange = { jenisExpanded = it },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = jenis,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Jenis Pegawai") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AssignmentInd,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = jenisExpanded)
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(
                                        ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                        enabled = true
                                    ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = jenisExpanded,
                                onDismissRequest = { jenisExpanded = false }
                            ) {
                                jenisOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            onJenisChange(option)
                                            jenisExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons Section Expressive
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tombol Simpan / Update Utama
                    Button(
                        onClick = onSaveOrUpdate,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (modeForm == "tambah") Icons.Rounded.Add else Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (modeForm == "tambah") "Simpan Pengguna Baru" else "Perbarui Data Pengguna",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    // Tombol Khusus Mode Edit (Admin)
                    if (showAdminActions) {
                        // Tombol Reset Device ID
                        FilledTonalButton(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reset Device ID",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }

                        // Tombol Hapus User (Destructive)
                        Button(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Hapus Pengguna",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }
            }

            // Loading Indicator Overlay Expressive
            if (isLoading) {
                Surface(
                    color = Color.Black.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                LoadingInd()
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Memproses...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Konfirmasi Reset Device ID
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Reset Device ID?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Device ID yang terdaftar pada akun @$oldUsername akan direset. Pengguna dapat login kembali pada perangkat baru.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetDeviceId()
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Ya, Reset")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Batal")
                }
            },
            shape = RoundedCornerShape(28.dp)
        )
    }

    // Dialog Konfirmasi Hapus Pengguna
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Hapus Pengguna?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus akun @$oldUsername secara permanen? Data yang telah dihapus tidak dapat dipulihkan kembali.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteUser()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Batal")
                }
            },
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Preview(name = "Tambah User - Light", showBackground = true)
@Composable
private fun PreviewEditUserTambahLight() {
    AppTheme {
        EditUserScreen(
            modeForm = "tambah",
            oldUsername = "",
            isLoading = false,
            nama = "Budi Santoso",
            onNamaChange = {},
            username = "budisantoso",
            onUsernameChange = {},
            password = "password123",
            onPasswordChange = {},
            nip = "198001012005011001",
            onNipChange = {},
            status = "ASN",
            onStatusChange = {},
            jenis = "Guru",
            onJenisChange = {},
            onBackClick = {},
            onSaveOrUpdate = {},
            onResetDeviceId = {},
            onDeleteUser = {}
        )
    }
}

@Preview(name = "Edit Pegawai - Light", showBackground = true)
@Composable
private fun PreviewEditUserEditLight() {
    AppTheme {
        EditUserScreen(
            modeForm = "edit",
            oldUsername = "rudissp",
            isLoading = false,
            nama = "Rudi SSP, S.Kom.",
            onNamaChange = {},
            username = "rudissp",
            onUsernameChange = {},
            password = "secretpassword",
            onPasswordChange = {},
            nip = "198801012010011002",
            onNipChange = {},
            status = "ASN",
            onStatusChange = {},
            jenis = "Guru",
            onJenisChange = {},
            onBackClick = {},
            onSaveOrUpdate = {},
            onResetDeviceId = {},
            onDeleteUser = {}
        )
    }
}

@Preview(
    name = "Edit Profil Saya - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PreviewEditUserProfilDark() {
    AppTheme(darkTheme = true) {
        EditUserScreen(
            modeForm = "user_edit",
            oldUsername = "rudissp",
            isLoading = false,
            nama = "Rudi SSP, S.Kom.",
            onNamaChange = {},
            username = "rudissp",
            onUsernameChange = {},
            password = "secretpassword",
            onPasswordChange = {},
            nip = "198801012010011002",
            onNipChange = {},
            status = "ASN",
            onStatusChange = {},
            jenis = "Guru",
            onJenisChange = {},
            onBackClick = {},
            onSaveOrUpdate = {},
            onResetDeviceId = {},
            onDeleteUser = {}
        )
    }
}

@Preview(name = "Loading State", showBackground = true)
@Composable
private fun PreviewEditUserLoading() {
    AppTheme {
        EditUserScreen(
            modeForm = "edit",
            oldUsername = "rudissp",
            isLoading = true,
            nama = "Rudi SSP, S.Kom.",
            onNamaChange = {},
            username = "rudissp",
            onUsernameChange = {},
            password = "secretpassword",
            onPasswordChange = {},
            nip = "198801012010011002",
            onNipChange = {},
            status = "ASN",
            onStatusChange = {},
            jenis = "Guru",
            onJenisChange = {},
            onBackClick = {},
            onSaveOrUpdate = {},
            onResetDeviceId = {},
            onDeleteUser = {}
        )
    }
}
