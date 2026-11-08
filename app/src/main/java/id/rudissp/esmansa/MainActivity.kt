@file:OptIn(
    ExperimentalMaterial3Api::class
)

package id.rudissp.esmansa

import android.app.NotificationManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoorBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SecurityUpdateWarning
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import com.google.firebase.messaging.FirebaseMessaging
import id.rudissp.esmansa.admin.AdminActivity
import id.rudissp.esmansa.admin.EditUserActivity
import id.rudissp.esmansa.buku.BukuActivity
import id.rudissp.esmansa.buku.Perpus
import id.rudissp.esmansa.gw.GWJurnal
import id.rudissp.esmansa.jadwal.JadwalV2
import id.rudissp.esmansa.jurnal.JurnalActivity
import id.rudissp.esmansa.jurnal.JurnalKelasActivity
import id.rudissp.esmansa.jurtu.Jurtu
import id.rudissp.esmansa.jurtu.JurtuRekap
import id.rudissp.esmansa.kaldik.Kaldik
import id.rudissp.esmansa.kampus.Jurusan
import id.rudissp.esmansa.link.LInkActivity
import id.rudissp.esmansa.lms.LMS
import id.rudissp.esmansa.metu.Izinv2
import id.rudissp.esmansa.metu.MetuActivity
import id.rudissp.esmansa.pantau.Pantau
import id.rudissp.esmansa.piket.Piket
import id.rudissp.esmansa.pray.Pray
import id.rudissp.esmansa.presensi.PresensiActivity
import id.rudissp.esmansa.presensi.siswa.PresensiSiswa
import id.rudissp.esmansa.siswa.Siswa2
import id.rudissp.esmansa.sppd.SPPDActivity
import id.rudissp.esmansa.ui.theme.AppTheme
import kotlinx.coroutines.delay
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.time.Duration.Companion.milliseconds

data class MenuItemData(
    val title: String,
    val iconRes: ImageVector,
    val onClick: () -> Unit
)

class MainActivity : ComponentActivity() {

    private lateinit var prefs: SharedPreferences

    private val savedShortcutsState = mutableStateOf<List<String>>(emptyList())
    private val namaLengkapState = mutableStateOf("")
    private val roleState = mutableStateOf("")
    private val jenisState = mutableStateOf("")
    private val nipState = mutableStateOf("")
    private val usernameState = mutableStateOf("")
    private val statusState = mutableStateOf("")
    private val walikelasState = mutableStateOf("")

    private val eventHariIniState = mutableStateOf<String?>(null)
    private val eventMendatangState = mutableStateOf<String?>(null)
    private val isEventLoadingState = mutableStateOf(true)
    private val eventErrorState = mutableStateOf<String?>(null)
    private val jamPelajaranSekarangState = mutableStateOf<String?>(null)

    private val requestMultiplePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.entries.forEach { entry ->
            val permissionName = entry.key
            val isGranted = entry.value
            Log.d("PermissionCheck", "$permissionName diizinkan: $isGranted")
            if (permissionName == android.Manifest.permission.CAMERA && isGranted) {
                Log.d("CameraPerm", "Kamera siap digunakan!")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)

        val defaultShortcuts = "Jurnal Pembelajaran"
        val savedStr = prefs.getString("saved_shortcuts", defaultShortcuts) ?: defaultShortcuts
        savedShortcutsState.value = savedStr.split(",").filter { it.isNotBlank() }

        // Read stored user details
        namaLengkapState.value = prefs.getString("namalengkap", "") ?: ""
        roleState.value = prefs.getString("role", "") ?: ""
        jenisState.value = prefs.getString("jenis", "") ?: ""
        nipState.value = prefs.getString("nip", "") ?: ""
        usernameState.value = prefs.getString("username", "") ?: ""
        statusState.value = prefs.getString("status", "") ?: ""
        walikelasState.value = prefs.getString("kelas", "") ?: ""

        askPermission()
        loadEventTerdekatDashboard()
        loadJadwalKbmDashboard()
        ceksayawalas(namaLengkapState.value)

        FirebaseMessaging.getInstance().subscribeToTopic("allUsers")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("FCM", "Subscribed to allUsers")
                } else {
                    Log.e("FCM", "Subscribe failed")
                }
            }

        setContent {
            AppTheme {
                MainDashboardScreen(
                    namaLengkap = namaLengkapState.value,
                    role = roleState.value,
                    jenis = jenisState.value,
                    nip = nipState.value,
                    username = usernameState.value,
                    status = statusState.value,
                    walikelas = walikelasState.value,
                    eventHariIni = eventHariIniState.value,
                    jamPelajaran = jamPelajaranSekarangState.value,
                    eventMendatang = eventMendatangState.value,
                    isEventLoading = isEventLoadingState.value,
                    eventError = eventErrorState.value,
                    prefs = prefs,
                    onOpenKaldik = { startActivity(Intent(this, Kaldik::class.java)) },
                    onEditProfile = {
                        val intent = Intent(this, EditUserActivity::class.java).apply {
                            putExtra("username", usernameState.value)
                            putExtra("mode", "edit")
                        }
                        startActivity(intent)
                    },
                    savedShortcuts = savedShortcutsState.value,
                    onSaveShortcuts = { newShortcuts ->
                        savedShortcutsState.value = newShortcuts
                        prefs.edit { putString("saved_shortcuts", newShortcuts.joinToString(",")) }
                    },
                    onLogout = { logout() },
                    onReloadDashboard = { reloadDashboard() },
                    onUjianClick = { baseUrl ->
                        val timestamp = System.currentTimeMillis() / 1000L
                        val signature = generateHmacSha256(usernameState.value, timestamp)
                        val ssoUrl = "${baseUrl}sso_login.php?username=${usernameState.value}&timestamp=$timestamp&signature=$signature"
                        startActivity(Intent(Intent.ACTION_VIEW, ssoUrl.toUri()))
                    }
                )
            }
        }
    }

    private fun reloadDashboard() {
        loadEventTerdekatDashboard()
        loadJadwalKbmDashboard()
        ceksayawalas(namaLengkapState.value)
    }

    private fun ceksayawalas(walikelas: String?) {
        if (walikelas.isNullOrBlank()) return
        val encodedKelas = URLEncoder.encode(walikelas, "UTF-8")
        val url =
            "https://sman1sukorejo.sch.id/smania/android/api_sayawakel.php?walikelas=$encodedKelas"

        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                try {
                    val status = response.getString("status")
                    if (status == "success") {
                        val data = response.getJSONObject("data")
                        val kelas = data.getString("kelas")
                        walikelasState.value = kelas
                        prefs.edit { putString("kelas", kelas) }
                    } else {
                        walikelasState.value = ""
                        prefs.edit { putString("kelas", "XXXX") }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { error ->
                error.printStackTrace()
            }
        )

        Volley.newRequestQueue(this).add(request)
    }

    private fun loadEventTerdekatDashboard() {
        val queue = Volley.newRequestQueue(this)
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val timeMinRaw = sdf.format(Date())
        val timeMinEncoded = URLEncoder.encode(timeMinRaw, "UTF-8")

        val url =
            "https://www.googleapis.com/calendar/v3/calendars/2c13dee8396be174383342ba6abeff67b6aee566be14c1d99b4b2f9e2750a55a@group.calendar.google.com/events?key=AIzaSyDMUXOGXDwtz5-yhcV2Oo8NpB9FqpGF3vw&timeMin=$timeMinEncoded&orderBy=startTime&singleEvents=true"

        isEventLoadingState.value = true
        eventErrorState.value = null

        val jsonObjectRequest = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                isEventLoadingState.value = false
                try {
                    val items = response.getJSONArray("items")
                    val hariIni = LocalDate.now()

                    var foundHariIni: String? = null
                    var foundMendatang: String? = null

                    for (i in 0 until items.length()) {
                        val item = items.getJSONObject(i)
                        val judul = item.getString("summary")

                        val startObj = item.getJSONObject("start")
                        val endObj = item.getJSONObject("end")

                        val startStr = if (startObj.has("date")) {
                            startObj.getString("date")
                        } else {
                            startObj.getString("dateTime").substring(0, 10)
                        }

                        val endStr = if (endObj.has("date")) {
                            endObj.getString("date")
                        } else {
                            endObj.getString("dateTime").substring(0, 10)
                        }

                        val startDate = LocalDate.parse(startStr)
                        val endDate = LocalDate.parse(endStr)
                        val isAllDay = startObj.has("date")
                        val actualEndDate = if (isAllDay) endDate.minusDays(1) else endDate

                        if (foundHariIni == null && !hariIni.isBefore(startDate) && !hariIni.isAfter(
                                actualEndDate
                            )
                        ) {
                            foundHariIni = judul
                        }

                        if (foundMendatang == null && startDate.isAfter(hariIni)) {
                            val formatTanggal = startDate.format(
                                DateTimeFormatter.ofPattern(
                                    "dd MMMM yyyy",
                                    Locale.forLanguageTag("id-ID")
                                )
                            )
                            foundMendatang = "$judul ($formatTanggal)"
                        }

                        if (foundHariIni != null && foundMendatang != null) {
                            break
                        }
                    }

                    eventHariIniState.value = foundHariIni
                    eventMendatangState.value = foundMendatang
                } catch (e: Exception) {
                    eventErrorState.value = "Gagal memuat agenda"
                    Log.e("DASHBOARD_KALENDER", "Error parsing: ${e.message}")
                }
            },
            { error ->
                isEventLoadingState.value = false
                eventErrorState.value = "Gagal terhubung"
                val statusCode = error.networkResponse?.statusCode
                Log.e(
                    "DASHBOARD_KALENDER",
                    "Error Volley: ${error.message}, Status Code: $statusCode"
                )
            }
        )

        queue.add(jsonObjectRequest)
    }

    private fun logout() {
        prefs.edit { clear() }
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun loadJadwalKbmDashboard() {

        val url = AppConstants.JAMKBM

        val request = JsonObjectRequest(
            Request.Method.GET, url, null,
            { response ->
                try {
                    val status = response.getString("status")
                    if (status == "success") {
                        val dataArray = response.getJSONArray("data")

                        // Dapatkan nama hari ini dalam bahasa Indonesia
                        val calendar = Calendar.getInstance()
                        val hariIni = when (calendar.get(Calendar.DAY_OF_WEEK)) {
                            Calendar.MONDAY -> "Senin"
                            Calendar.TUESDAY -> "Selasa"
                            Calendar.WEDNESDAY -> "Rabu"
                            Calendar.THURSDAY -> "Kamis"
                            Calendar.FRIDAY -> "Jumat"
                            Calendar.SATURDAY -> "Sabtu"
                            Calendar.SUNDAY -> "Minggu"
                            else -> ""
                        }

                        val sdfJam = SimpleDateFormat("HH:mm", Locale.getDefault())
                        val waktuSekarang = sdfJam.format(calendar.time)

                        var statusJamPelajaran: String? = null
                        var jamBerikutnya: String? = null

                        for (i in 0 until dataArray.length()) {
                            val item = dataArray.getJSONObject(i)
                            val hariJadwal = item.getString("hari")

                            if (hariJadwal.equals(hariIni, ignoreCase = true)) {
                                val waktuMulai = item.getString("waktu_mulai")
                                val waktuSelesai = item.getString("waktu_selesai")
                                val jamKe = item.getString("jam_ke")
                                if (waktuSekarang in waktuMulai..waktuSelesai) {
                                    statusJamPelajaran = if (jamKe.contains("istirahat", ignoreCase = true)) {
                                        "Sedang Istirahat"
                                    } else {
                                        "Jam ke-$jamKe"
                                    }
                                    break
                                } else if (waktuSekarang < waktuMulai && jamBerikutnya == null) {
                                    jamBerikutnya = "Mendatang: Jam ke-$jamKe ($waktuMulai)"
                                }
                            }
                        }

                        if (statusJamPelajaran != null) {
                            jamPelajaranSekarangState.value = statusJamPelajaran
                        } else if (jamBerikutnya != null) {
                            jamPelajaranSekarangState.value = jamBerikutnya
                        } else {

                            if (hariIni == "Sabtu" || hariIni == "Minggu") {
                                jamPelajaranSekarangState.value = "Libur"
                            } else {
                                jamPelajaranSekarangState.value = "KBM Selesai"
                            }
                        }

                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    jamPelajaranSekarangState.value = "Gagal memuat jadwal"
                }
            },
            { error ->
                error.printStackTrace()
                jamPelajaranSekarangState.value = "Gagal koneksi jadwal"
            }
        )
        Volley.newRequestQueue(this).add(request)
    }

    private fun askPermission() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (!notificationManager.areNotificationsEnabled()) {
                permissionsToRequest.add(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissionsToRequest.add(android.Manifest.permission.CAMERA)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestMultiplePermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }



    private fun generateHmacSha256(username: String?, timestamp: Long): String {
        val secret = "KunciRahasiaEsmansaSuperSangatAman123!"
        val message = "$username|$timestamp"
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}

@Composable
fun MainDashboardScreen(
    namaLengkap: String,
    role: String,
    jenis: String,
    nip: String,
    username: String,
    status: String,
    walikelas: String,
    jamPelajaran: String?,
    eventHariIni: String?,
    eventMendatang: String?,
    isEventLoading: Boolean,
    eventError: String?,
    prefs: SharedPreferences? = null,
    onOpenKaldik: () -> Unit,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    savedShortcuts: List<String>,
    onSaveShortcuts: (List<String>) -> Unit,
    onUjianClick: (String) -> Unit,
    onReloadDashboard: () -> Unit = {}
) {
    val context = LocalContext.current
    var showConnectionDialog by remember { mutableStateOf(false) }
    // Menu Item Definitions
    val kurikulumItems = remember {
        listOf(
            MenuItemData("Jadwal", Icons.Rounded.ViewTimeline) {
                context.startActivity(Intent(context, JadwalV2::class.java))
            },
            MenuItemData("Jurnal Pembelajaran", Icons.Rounded.NoteAlt) {
                val intent = Intent(context, JurnalActivity::class.java).apply {
                    putExtra("mode", "individu")
                }
                context.startActivity(intent)
            },
            MenuItemData("Jurnal Kelas", Icons.Rounded.Groups) {
                context.startActivity(Intent(context, JurnalKelasActivity::class.java))
            },
            MenuItemData("LMS", Icons.Rounded.School) {
                context.startActivity(Intent(context, LMS::class.java))
            },
            MenuItemData("Pantau Pembelajaran", Icons.Rounded.RemoveRedEye) {
                context.startActivity(Intent(context, Pantau::class.java))
            },
            MenuItemData("Piket Lobi", Icons.Rounded.Group) {
                context.startActivity(Intent(context, Piket::class.java))
            },
            MenuItemData("Ujian Online", Icons.Rounded.SecurityUpdateWarning) {
                showConnectionDialog = true
            }
        )
    }

    val kesiswaanItems = remember {
        listOf(
            MenuItemData("Guru Wali", Icons.Rounded.GroupAdd) {
                context.startActivity(Intent(context, GWJurnal::class.java))
            },
            MenuItemData("Ibadah", Icons.Rounded.Mosque) {
                context.startActivity(Intent(context, Pray::class.java))
            },
            MenuItemData("Izin Siswa", Icons.Rounded.DoorBack) {
                context.startActivity(Intent(context, Izinv2::class.java))
            },
            MenuItemData("Presensi Siswa", Icons.Rounded.Fingerprint) {
                context.startActivity(Intent(context, PresensiSiswa::class.java))
            },
            MenuItemData("Siswa", Icons.Rounded.Person) {
                context.startActivity(Intent(context, Siswa2::class.java))
            }
        )
    }

    val kepegawaianItems = remember(role) {
        val list = mutableListOf(
            MenuItemData("Jurnal Tendik", Icons.Rounded.NoteAlt) {
                context.startActivity(Intent(context, Jurtu::class.java))
            },
            MenuItemData("Presensi", Icons.Rounded.Fingerprint) {
                context.startActivity(Intent(context, PresensiActivity::class.java))
            },
            MenuItemData("Rekap Jural Tendik", Icons.AutoMirrored.Rounded.ListAlt) {
                context.startActivity(Intent(context, JurtuRekap::class.java))
            },
            MenuItemData("SPPD", Icons.Rounded.TravelExplore) {
                context.startActivity(Intent(context, SPPDActivity::class.java))
            }
        )
        if (role.equals("admin", ignoreCase = true)) {
            list.add(
                MenuItemData("Admin", Icons.Rounded.AdminPanelSettings) {
                    context.startActivity(Intent(context, AdminActivity::class.java))
                }
            )
        }
        list.sortBy { it.title }
        list
    }

    val lainItems = remember {
        listOf(
            MenuItemData("Buku Perpustakaan", Icons.Rounded.Book) {
                context.startActivity(Intent(context, BukuActivity::class.java))
            },
            MenuItemData("Info Jurusan PTN", Icons.Rounded.School) {
                context.startActivity(Intent(context, Jurusan::class.java))
            },
            MenuItemData("Link Penting", Icons.Rounded.Link) {
                context.startActivity(Intent(context, LInkActivity::class.java))
            },
            MenuItemData("Perpustakaan Digital", Icons.AutoMirrored.Rounded.LibraryBooks) {
                context.startActivity(Intent(context, Perpus::class.java))
            }
        )
    }

    val scheme = MaterialTheme.colorScheme
    val isGuru = jenis.equals("Guru", ignoreCase = true)

    val categories: List<Pair<DashTab, List<MenuItemData>>> = remember(isGuru, kurikulumItems, kesiswaanItems, kepegawaianItems, lainItems) {
        buildList {
            if (isGuru) add(DashTab.Kurikulum to kurikulumItems)
            add(DashTab.Kesiswaan to kesiswaanItems)
            add(DashTab.Kepegawaian to kepegawaianItems)
            add(DashTab.Lainnya to lainItems)
        }
    }
    val allEntries = remember(categories) {
        categories.flatMap { (t, items) -> items.map { MenuEntry(it, t) } }
    }
    val tabs = remember(categories) {
        listOf(DashTab.Home) + categories.map { it.first }
    }

    var tab by rememberSaveable {
        mutableStateOf(
            DashTab.fromKey(
                prefs?.getString(
                    "dash_tab",
                    null
                )
            )
        )
    }
    val activeTab = if (tab == DashTab.Kurikulum && !isGuru) DashTab.Home else tab
    var query by rememberSaveable { mutableStateOf("") }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showShortcutEditor by remember { mutableStateOf(false) }

    fun selectTab(target: DashTab) {
        tab = target
        query = ""
        prefs?.edit { putString("dash_tab", target.key) }
    }

    BackHandler(enabled = activeTab != DashTab.Home) { selectTab(DashTab.Home) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.surface)
    ) {
        AnimatedContent(
            targetState = activeTab,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (fadeIn(ExpressiveMotion.effects()) +
                        slideInHorizontally(ExpressiveMotion.spatial()) { if (forward) it / 5 else -it / 5 }) togetherWith
                        (fadeOut(ExpressiveMotion.fastEffects()) +
                                slideOutHorizontally(ExpressiveMotion.spatial()) { if (forward) -it / 5 else it / 5 })
            },
            label = "dashTab"
        ) { current ->
            if (current == DashTab.Home) {
                HomePage(
                    namaLengkap = namaLengkap,
                    walikelas = walikelas,
                    nip = nip,
                    jamPelajaran = jamPelajaran,
                    status = status,
                    eventHariIni = eventHariIni,
                    eventMendatang = eventMendatang,
                    isEventLoading = isEventLoading,
                    eventError = eventError,
                    categories = categories,
                    allEntries = allEntries,
                    query = query,
                    onQueryChange = { query = it },
                    onOpenKaldik = onOpenKaldik,
                    onOpenProfile = { showProfileSheet = true },
                    onGoTab = { selectTab(it) },
                    onEditShortcutsClick = { showShortcutEditor = true },
                    savedShortcuts = savedShortcuts,
                    onReloadDashboard = onReloadDashboard
                )
            } else {
                CategoryPage(
                    tab = current,
                    items = categories.firstOrNull { it.first == current }?.second.orEmpty(),
                    onBack = { selectTab(DashTab.Home) }
                )
            }
        }

        DashboardToolbar(
            tabs = tabs,
            selected = activeTab,
            onSelect = { selectTab(it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }

    if (showProfileSheet) {
        ProfileBottomSheet(
            namaLengkap = namaLengkap,
            nip = nip,
            role = role,
            jenis = jenis,
            username = username,
            status = status,
            walikelas = walikelas,
            onDismiss = { showProfileSheet = false },
            onEditProfile = {
                showProfileSheet = false
                onEditProfile()
            },
            onPromptLogout = {
                showProfileSheet = false
                showLogoutDialog = true
            }
        )
    }

    if (showLogoutDialog) {
        LogoutConfirmDialog(
            onDismiss = { showLogoutDialog = false },
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            }
        )
    }

    if (showShortcutEditor) {
        ShortcutEditorSheet(
            allEntries = allEntries, // Diambil dari variabel existing Anda
            currentShortcuts = savedShortcuts,
            onDismiss = { showShortcutEditor = false },
            onSave = { newShortcuts ->
                onSaveShortcuts(newShortcuts)
                showShortcutEditor = false
            }
        )
    }

    if (showConnectionDialog) {
        Dialog(onDismissRequest = { showConnectionDialog = false }) {
            ElevatedCard(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header Icon
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Judul
                    Text(
                        text = "Pilih Koneksi Ujian",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Deskripsi
                    Text(
                        text = "Pilih server yang sesuai dengan jaringan internet yang sedang kamu gunakan saat ini agar koneksi lancar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Stack Pilihan
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Pilihan 1: Wi-Fi Sekolah (Primary)
                        Button(
                            onClick = {
                                showConnectionDialog = false
                                onUjianClick("http://192.168.188.80/esmansa/")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Wi-Fi Sekolah", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        // Pilihan 2: Kuota Pribadi (Tonal / Secondary)
                        FilledTonalButton(
                            onClick = {
                                showConnectionDialog = false
                                onUjianClick("http://36.93.181.53/esmansa/")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kuota Pribadi", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        // Batal
                        TextButton(
                            onClick = { showConnectionDialog = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Batal",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================================================
//  MODEL NAVIGASI
// =====================================================================

private enum class DashTab(
    val key: String,
    val label: String,
    val title: String,
    val icon: ImageVector
) {
    Home("home", "Beranda", "Beranda", Icons.Rounded.Home),
    Kurikulum("kurikulum", "Kurikulum", "Kurikulum", Icons.AutoMirrored.Rounded.MenuBook),
    Kesiswaan("kesiswaan", "Kesiswaan", "Kesiswaan", Icons.Rounded.Groups),
    Kepegawaian("kepegawaian", "Pegawai", "Tendik & Kepegawaian", Icons.Rounded.Fingerprint),
    Lainnya("lainnya", "Lainnya", "Lain-lain", Icons.Rounded.Category);

    companion object {
        fun fromKey(key: String?): DashTab = entries.firstOrNull { it.key == key } ?: Home
    }
}

private data class MenuEntry(val item: MenuItemData, val tab: DashTab)

private data class CategoryStyle(
    val fill: Color,
    val onFill: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
private fun DashTab.style(): CategoryStyle {
    val s = MaterialTheme.colorScheme
    return when (this) {
        DashTab.Home, DashTab.Kurikulum ->
            CategoryStyle(s.primary, s.onPrimary, s.primaryContainer, s.onPrimaryContainer)

        DashTab.Kesiswaan ->
            CategoryStyle(s.secondary, s.onSecondary, s.secondaryContainer, s.onSecondaryContainer)

        DashTab.Kepegawaian ->
            CategoryStyle(s.tertiary, s.onTertiary, s.tertiaryContainer, s.onTertiaryContainer)

        DashTab.Lainnya ->
            CategoryStyle(
                fill = s.onSurfaceVariant,
                onFill = s.surfaceContainerLowest,
                container = s.surfaceContainerHighest,
                onContainer = s.onSurfaceVariant
            )
    }
}

private fun menuDescription(title: String): String = when (title) {
    "Admin" -> "Pengelolaan pengguna aplikasi"
    "Buku Perpustakaan" -> "Input buku perpustakaan"
    "Guru Wali" -> "Jurnal kegiatan guru wali"
    "Ibadah" -> "Pantau ibadah harian siswa"
    "Izin Siswa" -> "Izin meninggalkan sekolah siswa"
    "Jadwal" -> "Jadwal mengajar guru"
    "Jurnal Pembelajaran" -> "Jurnal mengajar harian guru"
    "Jurnal Kelas" -> "Jurnal kegiatan per kelas"
    "Info Jurusan PTN" -> "Informasi jurusan PTN"
    "Laporan" -> "Laporan kejadian penting"
    "Link Penting" -> "Tautan tautan penting"
    "LMS" -> "Platform pembelajaran daring"
    "Pantau Pembelajaran" -> "Pantau kegiatan pembelajaran"
    "Perpustakaan Digital" -> "Perpustakaan digital buku gratis"
    "Piket Lobi" -> "Jurnal piket lobi guru"
    "Presensi" -> "Presensi kehadiran pegawai"
    "Presensi Siswa" -> "Rekap kehadiran siswa kelas"
    "Rekap Jural Tendik" -> "Rekap kegiatan Tendik"
    "Siswa" -> "Data profil siswa lengkap"
    "SPPD" -> "Surat perjalanan dinas pegawai"
    "Jurnal Tendik" -> "Jurnal kegiatan tendik"
    "Ujian Online" -> "Ujian online resmi sekolah"
    else -> ""
}

// =====================================================================
//  PRESS MORPH — sudut berubah bentuk saat ditekan
// =====================================================================

@Composable
private fun rememberPressMorph(interaction: MutableInteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val t by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "pressMorph"
    )
    return t
}

private fun morphShape(
    t: Float,
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
    pressed: Dp = 16.dp
) = RoundedCornerShape(
    topStart = lerp(topStart, pressed, t).coerceAtLeast(0.dp),
    topEnd = lerp(topEnd, pressed, t).coerceAtLeast(0.dp),
    bottomEnd = lerp(bottomEnd, pressed, t).coerceAtLeast(0.dp),
    bottomStart = lerp(bottomStart, pressed, t).coerceAtLeast(0.dp)
)

// =====================================================================
//  FLOATING TOOLBAR
// =====================================================================

@Composable
private fun DashboardToolbar(
    tabs: List<DashTab>,
    selected: DashTab,
    onSelect: (DashTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { t ->
                ToolbarTab(tab = t, selected = t == selected, onClick = { onSelect(t) })
            }
        }
    }
}

@Composable
private fun ToolbarTab(tab: DashTab, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = ExpressiveMotion.effects(),
        label = "tabBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effects(),
        label = "tabFg"
    )
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (selected) 12.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(ExpressiveMotion.size()) + fadeIn(ExpressiveMotion.effects()),
            exit = shrinkHorizontally(ExpressiveMotion.size()) + fadeOut(ExpressiveMotion.fastEffects())
        ) {
            Text(
                text = tab.label,
                color = fg,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

// =====================================================================
//  BERANDA
// =====================================================================

@Composable
private fun HomePage(
    namaLengkap: String,
    walikelas: String,
    nip: String,
    status: String,
    eventHariIni: String?,
    eventMendatang: String?,
    isEventLoading: Boolean,
    eventError: String?,
    jamPelajaran: String?,
    categories: List<Pair<DashTab, List<MenuItemData>>>,
    allEntries: List<MenuEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenKaldik: () -> Unit,
    onOpenProfile: () -> Unit,
    onGoTab: (DashTab) -> Unit,
    savedShortcuts: List<String>,
    onEditShortcutsClick: () -> Unit,
    onReloadDashboard: () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..17 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    val shortcuts = remember(savedShortcuts, allEntries) {
        savedShortcuts.mapNotNull { t -> allEntries.firstOrNull { it.item.title == t } }
    }

    PullToRefreshBox(
        isRefreshing = isEventLoading,
        onRefresh = onReloadDashboard,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Baris atas: avatar + sapaan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatarButton(namaLengkap = namaLengkap, onClick = onOpenProfile)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = namaLengkap.ifBlank { "Pengguna E-Smansa" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Kolom cari menu dipindahkan ke atas agar hasil pencarian luas saat keyboard muncul
            TextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Cari menu...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                        }
                    }
                },
                shape = CircleShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerHigh,
                    unfocusedContainerColor = scheme.surfaceContainer,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .staggeredEntrance(1)
            )

            // CHIP INFO MULTI-WARNA (tampil saat tidak sedang mencari)
            if (query.isBlank()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .staggeredEntrance(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status.isNotBlank()) {
                        item {
                            Surface(shape = CircleShape, color = scheme.primaryContainer) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    if (walikelas.isNotBlank() && walikelas != "XXXX") {
                        item {
                            Surface(shape = CircleShape, color = scheme.secondaryContainer) {
                                Text(
                                    text = "Wali $walikelas",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    if (nip.isNotBlank() && nip != "-") {
                        item {
                            Surface(shape = CircleShape, color = scheme.tertiaryContainer) {
                                Text(
                                    text = "NIP. $nip",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = query.isNotBlank(),
                transitionSpec = {
                    (fadeIn(ExpressiveMotion.effects()) +
                            scaleIn(
                                initialScale = 0.96f,
                                animationSpec = ExpressiveMotion.spatial()
                            )) togetherWith
                            fadeOut(ExpressiveMotion.fastEffects())
                },
                label = "searchSwitch"
            ) { searching ->
                if (searching) {
                    SearchResults(query = query.trim(), entries = allEntries)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        TodayHeroCard(
                            eventHariIni = eventHariIni,
                            eventMendatang = eventMendatang,
                            jamPelajaran = jamPelajaran,
                            isLoading = isEventLoading,
                            errorMessage = eventError,
                            onClick = onOpenKaldik,
                            onRetry = onReloadDashboard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .staggeredEntrance(2)
                        )
                        // 1. KELOMPOK PINTASAN
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp, 0.dp, 4.dp, 0.dp)
                                    .staggeredEntrance(3),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pintasan",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(onClick = onEditShortcutsClick) {
                                    Text("Atur", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (shortcuts.isNotEmpty()) {
                                ShortcutCarousel(
                                    entries = shortcuts,
                                    modifier = Modifier.staggeredEntrance(4)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Kategori", Modifier.staggeredEntrance(5))
                            CategoryBento(
                                categories = categories,
                                onGoTab = onGoTab,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            ExpressiveFooter(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .staggeredEntrance(9)
                            )
                        }
                    }
                }
            }

            BottomToolbarSpace()
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(horizontal = 20.dp)
    )
}

/** Ruang kosong di bawah supaya konten tidak tertutup floating toolbar. */
@Composable
private fun BottomToolbarSpace() {
    Box(modifier = Modifier.navigationBarsPadding()) {
        Spacer(modifier = Modifier.height(96.dp))
    }
}

// ---------- Hero tanggal + agenda ----------

private sealed interface AgendaState {
    data object Loading : AgendaState
    data class Error(val message: String) : AgendaState
    data object Empty : AgendaState
    data class Data(val today: String?, val upcoming: String?) : AgendaState
}

@Composable
private fun TodayHeroCard(
    eventHariIni: String?,
    eventMendatang: String?,
    jamPelajaran: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onClick: () -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val state: AgendaState = when {
        isLoading -> AgendaState.Loading
        errorMessage != null -> AgendaState.Error(errorMessage)
        eventHariIni == null && eventMendatang == null -> AgendaState.Empty
        else -> AgendaState.Data(eventHariIni, eventMendatang)
    }

    val today = remember { LocalDate.now() }
    val idLocale = remember { Locale.forLanguageTag("id-ID") }
    val dayName = remember { today.format(DateTimeFormatter.ofPattern("EEEE", idLocale)) }
    val monthYear = remember { today.format(DateTimeFormatter.ofPattern("MMMM yyyy", idLocale)) }

    val interaction = remember { MutableInteractionSource() }
    val t = rememberPressMorph(interaction)

    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spin.animateTo(
            targetValue = 45f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Card(
        onClick = onClick,
        interactionSource = interaction,
        shape = morphShape(t, 32.dp, 32.dp, 32.dp, 32.dp, pressed = 20.dp),
        colors = CardDefaults.cardColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        modifier = modifier.graphicsLayer {
            val s = 1f - 0.02f * t
            scaleX = s
            scaleY = s
        }
    ) {
        Box {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 60.dp, y = (-60).dp)
                    .size(200.dp)
                    .graphicsLayer { rotationZ = spin.value }
                    .background(
                        color = scheme.onPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(24.dp)
                    )
            )

            Column(modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)) {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${today.dayOfMonth}",
                        fontSize = 68.sp,
                        lineHeight = 68.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary
                        )
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }

                if (!jamPelajaran.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = scheme.onPrimary,
                        contentColor = scheme.primary
                    ) {
                        Text(
                            text = jamPelajaran,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = state,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(ExpressiveMotion.size()),
                    transitionSpec = {
                        (fadeIn(ExpressiveMotion.effects()) +
                                scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = ExpressiveMotion.spatial()
                                )) togetherWith
                                fadeOut(ExpressiveMotion.fastEffects())
                    },
                    label = "heroContent"
                ) { s ->
                    when (s) {
                        AgendaState.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = scheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                "Memuat agenda kalender…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        is AgendaState.Error -> Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Error,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    s.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = scheme.onPrimary.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onRetry)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Coba Lagi",
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Coba Lagi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onPrimary
                                    )
                                }
                            }
                        }

                        AgendaState.Empty -> Text(
                            text = "Belum ada agenda terdekat",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        is AgendaState.Data -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = s.today ?: "Tidak ada agenda hari ini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            s.upcoming?.let {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Event,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Mendatang: $it",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Buka Kaldik",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Carousel pintasan ----------

@Composable
private fun ShortcutCarousel(entries: List<MenuEntry>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(
            entries,
            key = { index, entry -> "${entry.tab.key}_${entry.item.title}_$index" }) { _, entry ->
            val interaction = remember { MutableInteractionSource() }
            val t = rememberPressMorph(interaction)
            val style = entry.tab.style()

            Card(
                onClick = entry.item.onClick,
                interactionSource = interaction,
                shape = CircleShape,
                colors = CardDefaults.cardColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                ),
                modifier = Modifier
                    .height(48.dp)
                    .graphicsLayer {
                        val s = 1f - 0.03f * t
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 6.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = style.fill,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = entry.item.iconRes,
                                contentDescription = null,
                                tint = style.onFill,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = entry.item.title.replace("\n", " "),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

// ---------- Bento kategori ----------

@Composable
private fun CategoryBento(
    categories: List<Pair<DashTab, List<MenuItemData>>>,
    onGoTab: (DashTab) -> Unit,
    modifier: Modifier = Modifier
) {
    // bentuk sudut asimetris tiap tile: topStart, topEnd, bottomEnd, bottomStart
    val corners = listOf(
        listOf(32, 32, 32, 32),
        listOf(32, 32, 32, 32),
        listOf(32, 32, 32, 32),
        listOf(32, 32, 32, 32)
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.chunked(2).forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEachIndexed { col, (tab, items) ->
                    val flat = rowIndex * 2 + col
                    BentoTile(
                        tab = tab,
                        count = items.size,
                        corner = corners[flat % corners.size],
                        onClick = { onGoTab(tab) },
                        modifier = Modifier
                            .weight(1f)
                            .staggeredEntrance(6 + flat)
                    )
                }
                if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BentoTile(
    tab: DashTab,
    count: Int,
    corner: List<Int>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = tab.style()
    val interaction = remember { MutableInteractionSource() }
    val t = rememberPressMorph(interaction)

    Card(
        onClick = onClick,
        interactionSource = interaction,
        shape = morphShape(t, corner[0].dp, corner[1].dp, corner[2].dp, corner[3].dp),
        colors = CardDefaults.cardColors(
            containerColor = style.container,
            contentColor = style.onContainer
        ),
        modifier = modifier.height(120.dp)
    ) {

        Box(modifier = Modifier.fillMaxSize()) {

            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = style.onContainer.copy(alpha = 0.12f), // Warna sangat samar
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 8.dp) // Geser ke kanan bawah
                    .size(90.dp) // Ukuran besar
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = style.fill,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = style.onFill,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$count menu",
                        style = MaterialTheme.typography.labelMedium,
                        color = style.onContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

// ---------- Hasil pencarian ----------

@Composable
private fun SearchResults(query: String, entries: List<MenuEntry>) {
    val results = remember(query, entries) {
        entries.filter {
            it.item.title.contains(query, ignoreCase = true) ||
                    menuDescription(it.item.title).contains(query, ignoreCase = true)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (results.isEmpty()) {
            Text(
                text = "Menu tidak ditemukan",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp)
            )
        } else {
            results.forEachIndexed { i, entry ->
                val style = entry.tab.style()
                MenuListRow(
                    item = entry.item,
                    index = i,
                    count = results.size,
                    style = style,
                    trailing = {
                        Surface(shape = CircleShape, color = style.container) {
                            Text(
                                text = entry.tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = style.onContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}

// =====================================================================
//  HALAMAN KATEGORI
// =====================================================================

@Composable
private fun CategoryPage(
    tab: DashTab,
    items: List<MenuItemData>,
    onBack: () -> Unit
) {
    val style = tab.style()
    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spin.animateTo(
            targetValue = 45f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Surface(
            shape = RoundedCornerShape(bottomStart = 44.dp, bottomEnd = 44.dp),
            color = style.fill,
            contentColor = style.onFill,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 70.dp, y = (-40).dp)
                        .size(220.dp)
                        .graphicsLayer { rotationZ = spin.value }
                        .background(
                            color = style.onFill.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(32.dp)
                        )
                )
                Column(
                    // PERUBAHAN: Padding diperbesar agar header tidak terasa kosong
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .padding(end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            modifier = Modifier.size(24.dp) // PERUBAHAN: Ukuran ikon disamakan
                        )
                        Text(
                            "Beranda",
                            // PERUBAHAN: Diperbesar dari labelLarge menjadi titleMedium
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = tab.title,
                        // PERUBAHAN: Menggunakan displaySmall agar judul kategori lebih tegas
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(shape = CircleShape, color = style.onFill, contentColor = style.fill) {
                        Text(
                            text = "${items.size} Menu Tersedia", // PERUBAHAN: Teks diperpanjang agar lebih proporsional
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items.forEachIndexed { i, item ->
                MenuListRow(
                    item = item,
                    index = i,
                    count = items.size,
                    style = style,
                    modifier = Modifier.staggeredEntrance(i + 1)
                )
            }
        }

        BottomToolbarSpace()
    }
}

@Composable
private fun MenuListRow(
    item: MenuItemData,
    index: Int,
    count: Int,
    style: CategoryStyle,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val t = rememberPressMorph(interaction)
    val top = if (index == 0) 28.dp else 4.dp
    val bottom = if (index == count - 1) 28.dp else 4.dp

    Card(
        onClick = item.onClick,
        interactionSource = interaction,
        shape = morphShape(t, top, top, bottom, bottom),
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f - 0.03f * t
                scaleX = s
                scaleY = s
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = expressiveShape(index),
                color = style.fill,
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = item.iconRes,
                        contentDescription = null,
                        tint = style.onFill,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title.replace("\n", " "),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val desc = menuDescription(item.title)
                if (desc.isNotEmpty()) {
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHighest,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowOutward,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// =====================================================================
//  MOTION — token gerak Material 3 Expressive (spring-based)
// =====================================================================
private object ExpressiveMotion {
    fun <T> fastSpatial() = spring<T>(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> spatial() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> effects() = spring<T>(dampingRatio = 1f, stiffness = 1600f)
    fun <T> fastEffects() = spring<T>(dampingRatio = 1f, stiffness = 3800f)

    /** Untuk animasi ukuran layout: critically damped agar tidak pernah negatif. */
    fun <T> size() = spring<T>(dampingRatio = 1f, stiffness = 380f)
}

/** Muncul bertahap: fade + naik + membesar dengan spring, tertunda per indeks. */
@Composable
private fun Modifier.staggeredEntrance(index: Int, delayPerItemMs: Long = 45L): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.toLong() * delayPerItemMs).milliseconds)
        progress.animateTo(1f, ExpressiveMotion.spatial())
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 40.dp.toPx()
        val s = 0.94f + 0.06f * p
        scaleX = s
        scaleY = s
    }
}


@Composable
private fun expressiveShape(index: Int): Shape {
    return CircleShape
}

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { word -> word.firstOrNull { it.isLetter() }?.uppercaseChar() }
        .joinToString("")

// =====================================================================
//  APP BAR AVATAR + CHIP IDENTITAS
// =====================================================================

@Composable
private fun ProfileAvatarButton(
    namaLengkap: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = ExpressiveMotion.fastSpatial(),
        label = "avatarScale"
    )
    val initials = remember(namaLengkap) { initialsOf(namaLengkap) }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (initials.isNotEmpty()) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = "Profil",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

// =====================================================================
//  BOTTOM SHEET PROFIL
// =====================================================================

private data class InfoRowSpec(val icon: ImageVector, val label: String, val value: String)

/** Daftar "grouped": item pertama/terakhir bersudut besar, di tengah bersudut kecil. */
private fun groupedShape(index: Int, count: Int): Shape {
    val big = 28.dp
    val small = 4.dp
    return when {
        count == 1 -> RoundedCornerShape(big)
        index == 0 -> RoundedCornerShape(big, big, small, small)
        index == count - 1 -> RoundedCornerShape(small, small, big, big)
        else -> RoundedCornerShape(small)
    }
}

@Composable
fun ProfileBottomSheet(
    namaLengkap: String,
    nip: String,
    role: String,
    jenis: String,
    username: String,
    status: String,
    walikelas: String,
    onDismiss: () -> Unit,
    onEditProfile: () -> Unit,
    onPromptLogout: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initials = remember(namaLengkap) { initialsOf(namaLengkap) }

    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spin.animateTo(
            targetValue = 45f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    val rows = buildList {
        val jabatan =
            listOf(status, jenis).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "-" }
        add(InfoRowSpec(Icons.Rounded.Work, "Jabatan / Profesi", jabatan))
        if (username.isNotBlank()) add(
            InfoRowSpec(
                Icons.Rounded.AlternateEmail,
                "Username",
                "@$username"
            )
        )
        if (walikelas.isNotBlank() && walikelas != "XXXX") add(
            InfoRowSpec(
                Icons.Rounded.Class,
                "Wali Kelas",
                walikelas
            )
        )
        if (role.isNotBlank()) {
            add(
                InfoRowSpec(
                    Icons.Rounded.VerifiedUser,
                    "Hak Akses",
                    role.replaceFirstChar { it.uppercase() })
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = scheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(108.dp)
                    .staggeredEntrance(0)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = spin.value }
                        .background(scheme.primaryContainer, RoundedCornerShape(32.dp))
                )
                if (initials.isNotEmpty()) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onPrimaryContainer
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.icm_person),
                        contentDescription = "Avatar",
                        tint = scheme.onPrimaryContainer,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = namaLengkap.ifBlank { "Pegawai E-Smansa" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.staggeredEntrance(1)
            )

            if (nip.isNotBlank() && nip != "-") {
                Text(
                    text = "NIP. $nip",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.staggeredEntrance(2)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                rows.forEachIndexed { index, row ->
                    Surface(
                        shape = groupedShape(index, rows.size),
                        color = scheme.surfaceContainerHighest.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(3 + index)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = row.icon,
                                        contentDescription = null,
                                        tint = scheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = row.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                                Text(
                                    text = row.value,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(3 + rows.size),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                FilledTonalButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Edit Profil", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onPromptLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// =====================================================================
//  DIALOG LOGOUT + FOOTER
// =====================================================================

@Composable
fun LogoutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        icon = {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = scheme.errorContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = scheme.onErrorContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "Keluar dari Akun?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "Sesi Anda akan diakhiri dan data sesi login pada perangkat ini akan dihapus. Anda perlu memasukkan kredensial login kembali.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.error,
                    contentColor = scheme.onError
                )
            ) { Text(text = "Ya, Logout") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp)
            ) { Text(text = "Batal") }
        }
    )
}

@Composable
fun ExpressiveFooter(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Text(
                text = stringResource(id = R.string.versiapp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShortcutEditorSheet(
    allEntries: List<MenuEntry>,
    currentShortcuts: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Simpan pilihan sementara dalam Set
    var selectedItems by remember { mutableStateOf(currentShortcuts.toSet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = scheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Atur Pintasan Beranda",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Pilih maksimal 4 menu favorit (${selectedItems.size}/4)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selectedItems.size == 4) scheme.primary else scheme.onSurfaceVariant
                    )
                }
                if (selectedItems.isNotEmpty()) {
                    TextButton(onClick = { selectedItems = emptySet() }) {
                        Text("Reset", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Daftar pilihan menu format Grid 3-Kolom
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                items(allEntries) { entry ->
                    val isSelected = selectedItems.contains(entry.item.title)

                    Surface(
                        onClick = {
                            val newSet = selectedItems.toMutableSet()
                            if (isSelected) {
                                newSet.remove(entry.item.title)
                            } else if (newSet.size < 4) {
                                newSet.add(entry.item.title)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Maksimal 4 pintasan sudah dipilih",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            selectedItems = newSet
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHigh,
                        contentColor = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                        border = if (isSelected) BorderStroke(2.dp, scheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (isSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = scheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Terpilih",
                                            tint = scheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = entry.item.iconRes,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = entry.item.title.replace("\n", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { onSave(selectedItems.toList()) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Simpan Pintasan (${selectedItems.size}/4)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==================== COMPOSE PREVIEWS ====================

@Preview(name = "Dashboard Guru (Light)", showBackground = true, showSystemUi = true)
@Composable
fun MainDashboardGuruPreview() {
    AppTheme {
        MainDashboardScreen(
            namaLengkap = "Rudi Setiawan S.P., S.Pd",
            role = "admin",
            jenis = "Guru",
            nip = "199208052019021004",
            username = "rudissp",
            status = "ASN",
            jamPelajaran = "XX",
            walikelas = "XII 1",
            eventHariIni = "Penilaian Akhir Semester (PAS)",
            eventMendatang = "Classmeeting (20 Oktober 2026)",
            isEventLoading = false,
            eventError = null,
            prefs = null,
            onOpenKaldik = {},
            onEditProfile = {},
            onLogout = {},
            savedShortcuts = listOf("Jadwal", "LMS"),
            onSaveShortcuts = {},
            onUjianClick = {}
        )
    }
}