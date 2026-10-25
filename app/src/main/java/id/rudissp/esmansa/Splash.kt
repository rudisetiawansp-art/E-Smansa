package id.rudissp.esmansa

import android.annotation.SuppressLint
import android.content.Intent
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.loading.LoadingInd
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONObject


class Splash : ComponentActivity() {

    private lateinit var prefs: SharedPreferences

    private val _statusMessage = mutableStateOf("Memeriksa pembaruan sistem...")
    private val _isLoading = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)

        setContent {
            AppTheme {
                SplashContent(
                    statusMessage = _statusMessage.value,
                    isLoading = _isLoading.value
                )
            }
        }

        if (!isInternetAvailable()) {
            Toast.makeText(this, "Tidak ada koneksi internet", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        checkDeviceAndVersion()
    }

    private fun checkDeviceAndVersion() {
        val localVersionCode = BuildConfig.VERSION_CODE
        val url = AppConstants.CEK_APP_VERSION

        val username = prefs.getString("username", "") ?: ""
        val isLoggedIn = prefs.getBoolean("is_logged_in", false)
        if (!isLoggedIn || username.isEmpty()) {
            continueToNextScreen()
            return
        }

        _statusMessage.value = "Menghubungkan ke server..."

        val request = object : StringRequest(
            Method.POST, url,
            { response ->
                try {
                    val json = JSONObject(response)

                    if (json.has("status") && json.getString("status") == "error") {
                        val errorMessage = json.getString("message")
                        _isLoading.value = false
                        showErrorDialogAndExit(errorMessage)
                    } else {
                        val serverVersionCode = json.getInt("version_code")
                        val serverMessage = json.getString("message")
                        val downloadUrl = json.getString("url")

                        if (serverVersionCode > localVersionCode) {
                            _isLoading.value = false
                            showUpdateDialog(serverMessage, downloadUrl)
                        } else {
                            _statusMessage.value = "Memuat aplikasi..."
                            continueToNextScreen()
                        }
                    }
                } catch (_: Exception) {
                    _isLoading.value = false
                    showErrorDialogAndExit("Terjadi kesalahan saat memproses data.")
                }
            },
            {
                _isLoading.value = false
                Toast.makeText(
                    this,
                    "Gagal terhubung ke server, periksa koneksi anda.",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            }
        ) {
            @SuppressLint("HardwareIds")
            override fun getParams(): MutableMap<String, String> {
                val deviceId =
                    Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
                val params = HashMap<String, String>()
                params["username"] = username
                params["device_id"] = deviceId
                return params
            }
        }

        Volley.newRequestQueue(this).add(request)
    }

    private fun showUpdateDialog(message: String, downloadUrl: String) {
        AlertDialog.Builder(this)
            .setTitle("Update Tersedia")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Update Sekarang") { _, _ ->
                val intent = Intent(Intent.ACTION_VIEW, downloadUrl.toUri())
                startActivity(intent)
            }
            .setNegativeButton("Keluar") { _, _ ->
                finish()
            }
            .show()
    }

    private fun showErrorDialogAndExit(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setCancelable(false)
            .setPositiveButton("Keluar") { _, _ ->
                finish()
            }
            .show()
    }

    private fun continueToNextScreen() {
        Handler(Looper.getMainLooper()).postDelayed({
            val isLoggedIn = prefs.getBoolean("is_logged_in", false)
            Log.d("SplashActivity", "Status login: $isLoggedIn")
            if (isLoggedIn) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }, 1000)
    }

    private fun isInternetAvailable(): Boolean {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val networkCapabilities =
            connectivityManager.getNetworkCapabilities(network) ?: return false
        return networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

@Composable
fun SplashContent(statusMessage: String, isLoading: Boolean) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                            MaterialTheme.colorScheme.surfaceContainerLow,
                            MaterialTheme.colorScheme.surfaceContainer
                        )
                    )
                )
                .systemBarsPadding()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = ((-16).dp))
            ) {

                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                    contentDescription = "Logo E-Smansa",
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(120.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Selamat datang di",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "ESMANSA",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(40.dp))

                LoadingInd()

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = "Developed by",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Text(
                    text = "Kurikulum SMAN 1 Sukorejo",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}



@Preview(showBackground = true)
@Composable
fun SplashContentPreview() {
    AppTheme {
        SplashContent(
            statusMessage = "Memeriksa pembaruan sistem...",
            isLoading = true
        )
    }
}