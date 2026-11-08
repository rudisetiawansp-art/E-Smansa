package id.rudissp.esmansa.admin

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONArray

data class UserModel(
    val nama: String = "",
    val username: String = "",
    val status: String = "",
    val jenis: String = "",
    val nip: String = ""
)

class AdminActivity : ComponentActivity() {
    private lateinit var prefs: SharedPreferences
    private val dataList = mutableStateListOf<UserModel>()
    private val isLoading = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)
        loadUser()

        setContent {
            AppTheme {
                AdminScreen(
                    users = dataList,
                    isLoading = isLoading.value,
                    onBackClick = { finish() },
                    onAddUserClick = {
                        startActivity(Intent(this, EditUserActivity::class.java))
                    },
                    onUserClick = { user ->
                        val intent = Intent(this, EditUserActivity::class.java).apply {
                            putExtra("username", user.username)
                            putExtra("mode", "edit")
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }

    private fun loadUser() {
        isLoading.value = true
        val url = AppConstants.GET_SEMUA_USER
        val request = StringRequest(Request.Method.GET, url, { response ->
            isLoading.value = false
            try {
                val jsonArray = JSONArray(response)
                dataList.clear()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    dataList.add(
                        UserModel(
                            nama = obj.optString("nama", ""),
                            username = obj.optString("username", ""),
                            status = obj.optString("status", ""),
                            jenis = obj.optString("jenis", ""),
                            nip = obj.optString("nip", "")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Gagal parsing data", Toast.LENGTH_SHORT).show()
            }
        }, { error ->
            isLoading.value = false
            Toast.makeText(this, "Gagal: ${error.message}", Toast.LENGTH_SHORT).show()
            Log.e("ADMIN_ERROR", "Error: ${error.message}")
        })

        Volley.newRequestQueue(this).add(request)
    }

    override fun onResume() {
        super.onResume()
        loadUser()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    users: List<UserModel>,
    isLoading: Boolean,
    onBackClick: () -> Unit,
    onAddUserClick: () -> Unit,
    onUserClick: (UserModel) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    val filteredList = remember(searchQuery, users) {
        if (searchQuery.isBlank()) {
            users
        } else {
            users.filter {
                it.nama.contains(searchQuery, ignoreCase = true) ||
                        it.username.contains(searchQuery, ignoreCase = true) ||
                        it.nip.contains(searchQuery, ignoreCase = true) ||
                        it.status.contains(searchQuery, ignoreCase = true) ||
                        it.jenis.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val sortedList = remember(filteredList) {
        filteredList.sortedBy { it.nama.lowercase() }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = scheme.surface,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isSearchActive) 0.dp else 16.dp,
                        vertical = 8.dp
                    )
            ) {
                // Menggunakan SearchBar API terbaru
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSearch = { isSearchActive = false },
                            expanded = isSearchActive,
                            onExpandedChange = { isSearchActive = it },
                            placeholder = { Text("Cari nama, NIP, atau username...") },
                            leadingIcon = {
                                if (isSearchActive) {
                                    IconButton(onClick = {
                                        isSearchActive = false
                                        searchQuery = ""
                                    }) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Tutup pencarian"
                                        )
                                    }
                                } else {
                                    IconButton(onClick = onBackClick) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Kembali"
                                        )
                                    }
                                }
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hapus teks"
                                            )
                                        }
                                    } else if (!isSearchActive) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                    }
                                }
                            }
                        )
                    },
                    expanded = isSearchActive,
                    onExpandedChange = { isSearchActive = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = SearchBarDefaults.colors(
                        containerColor = scheme.surfaceContainerHigh
                    )
                ) {
                    // Konten yang muncul HANYA saat SearchBar expanded
                    if (filteredList.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isBlank()) "Ketik kata kunci untuk mencari" else "Tidak ada user yang cocok dengan \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(sortedList, key = { _, user -> user.nip.ifBlank { user.username } }) { _, user ->
                                ElevatedCard(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = scheme.surfaceContainerLowest
                                    ),
                                    elevation = CardDefaults.elevatedCardElevation(2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp)
                                    ) {
                                        UserListRowItem(
                                            user = user,
                                            onClick = {
                                                isSearchActive = false
                                                onUserClick(user)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !isSearchActive,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick = onAddUserClick,
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tambah User",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    ) { innerPadding ->
        // Konten utama Scaffold yang muncul saat SearchBar TIDAK expanded
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                UserHeroCard(users = users)
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daftar Pegawai (${filteredList.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface
                    )
                }
            }

            if (isLoading && users.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LoadingInd()
                    }
                }
            } else if (filteredList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada data user",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(sortedList, key = { _, user -> user.nip.ifBlank { user.username } }) { _, user ->
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = scheme.surfaceContainerLowest
                        ),
                        elevation = CardDefaults.elevatedCardElevation(1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UserListRowItem(
                            user = user,
                            onClick = { onUserClick(user) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun UserHeroCard(
    users: List<UserModel>,
    modifier: Modifier = Modifier
) {
    val totalUser = users.size
    val totalPNS = remember(users) { users.count { it.status.equals("PNS", ignoreCase = true) } }
    val totalPppk = remember(users) { users.count { it.status.contains("PPPK", ignoreCase = true) } }
    val totalPppkpW = remember(users) { users.count { it.status.contains("PPPK Paruh Waktu", ignoreCase = true) } }
    val totalGttPtt = remember(users) {
        users.count {
            it.status.contains("GTT", ignoreCase = true) ||
                    it.status.contains("PTT", ignoreCase = true) ||
                    it.status.equals("Honorer", ignoreCase = true)
        }
    }
    val totalGuru = remember(users) { users.count { it.jenis.contains("Guru", ignoreCase = true) } }
    val totalTendik = remember(users) {
        users.count {
            !it.jenis.contains("Guru", ignoreCase = true) && it.jenis.isNotBlank()
        }
    }

    val scheme = MaterialTheme.colorScheme

    ElevatedCard(
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = scheme.primaryContainer
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ringkasan Data Pegawai",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Statistik kepegawaian aktif SMAN 1",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                // Menampilkan total akun menggantikan Icon(Icons.Rounded.School)
                Surface(
                    shape = CircleShape,
                    color = scheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = totalUser.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onPrimary
                        )
                    }
                }
            }

            // Stat Chips Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipItem(
                        label = "PNS",
                        count = totalPNS,
                        icon = Icons.Rounded.Badge,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipItem(
                        label = "PPPK",
                        count = totalPppk,
                        icon = Icons.Rounded.Person,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipItem(
                        label = "PPPK PW",
                        count = totalPppkpW,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipItem(
                        label = "GTT / PTT",
                        count = totalGttPtt,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChipItem(
                        label = "Guru",
                        count = totalGuru,
                        icon = Icons.Rounded.School,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatChipItem(
                        label = "Tendik",
                        count = totalTendik,
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}


@Composable
private fun StatChipItem(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun UserListRowItem(
    user: UserModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = scheme.secondaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (user.nama.isNotBlank()) {
                    Text(
                        text = user.nama.trim().take(1).uppercase(),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSecondaryContainer
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                    text = user.nama.ifBlank { "Tanpa Nama" },
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    color = scheme.onSurface
                )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = user.username,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(2.dp))

            if (user.nip.isNotBlank()) {
                Text(
                    text = "NIP: ${user.nip}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }


            if (user.status.isNotBlank() || user.jenis.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (user.status.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = if (user.status.equals("ASN", ignoreCase = true)) {
                                scheme.primaryContainer
                            } else {
                                scheme.tertiaryContainer
                            }
                        ) {
                            Text(
                                text = user.status,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (user.status.equals("ASN", ignoreCase = true)) {
                                    scheme.onPrimaryContainer
                                } else {
                                    scheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (user.jenis.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = user.jenis,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = scheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Detail",
            tint = scheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminScreenPreviewLight() {
    AppTheme {
        AdminScreen(
            users = listOf(
                UserModel(
                    nama = "Ahmad Fauzi, S.Pd.",
                    username = "ahmad.fauzi",
                    status = "ASN",
                    jenis = "Guru",
                    nip = "198001012005011001"
                ),
                UserModel(
                    nama = "Siti Aminah, S.Kom.",
                    username = "siti.aminah",
                    status = "PPPK Paruh Waktu",
                    jenis = "Operator Layanan Operasional",
                    nip = "199002022023022002"
                ),
                UserModel(
                    nama = "Budi Hartono",
                    username = "budi.h",
                    status = "GTT/PTT",
                    jenis = "Satpam",
                    nip = ""
                )
            ),
            isLoading = false,
            onBackClick = {},
            onAddUserClick = {},
            onUserClick = {}
        )
    }
}