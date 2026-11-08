package id.rudissp.esmansa.link

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import id.rudissp.esmansa.AppConstants
import id.rudissp.esmansa.R
import id.rudissp.esmansa.ui.theme.AppTheme
import org.json.JSONException
import org.json.JSONObject

data class LinkItemModel(
    val id: String,
    val judul: String,
    val link: String,
    val platform: String,
    val kategori: String
)

class LInkActivity : ComponentActivity() {

    private lateinit var prefs: SharedPreferences
    private val listDataGabungan = mutableStateListOf<Any>()
    private var isLoading by mutableStateOf(false)
    private var isRefreshing by mutableStateOf(false)
    private var isAdmin by mutableStateOf(false)

    private val urlApiLink = AppConstants.LINK + "?action=tampil"

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("PREFS", MODE_PRIVATE)

        val namalengkap = prefs.getString("namalengkap", "") ?: ""
        isAdmin = (namalengkap == "dd" || namalengkap == "Rudi Setiawan S.P., S.Pd")

        loadDataLink()

        setContent {
            AppTheme {
                LinkScreen(
                    items = listDataGabungan,
                    isLoading = isLoading,
                    isRefreshing = isRefreshing,
                    isAdmin = isAdmin,
                    onBackClick = { finish() },
                    onRefresh = { loadDataLink() },
                    onAddClick = {
                        startActivity(Intent(this, TambahLink::class.java))
                    },
                    onItemClick = { linkModel ->
                        openUrl(linkModel.link)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadDataLink()
    }

    private fun loadDataLink() {
        isLoading = true
        listDataGabungan.clear()

        val stringRequest = StringRequest(
            Request.Method.GET, urlApiLink,
            { response ->
                isLoading = false
                isRefreshing = false
                try {
                    val jsonObject = JSONObject(response)
                    val status = jsonObject.getBoolean("status")

                    if (status) {
                        val jsonArray = jsonObject.getJSONArray("data")
                        val listReguler = ArrayList<LinkItemModel>()
                        val listSosmed = ArrayList<LinkItemModel>()

                        for (i in 0 until jsonArray.length()) {
                            val dataObj = jsonArray.getJSONObject(i)
                            val link = LinkItemModel(
                                id = dataObj.optString("id", ""),
                                judul = dataObj.optString("judul", ""),
                                link = dataObj.optString("link", ""),
                                kategori = dataObj.optString("kategori", ""),
                                platform = dataObj.optString("platform", "")
                            )

                            if (link.kategori.equals("Reguler", ignoreCase = true)) {
                                listReguler.add(link)
                            } else {
                                listSosmed.add(link)
                            }
                        }

                        val dataFinal = ArrayList<Any>()
                        if (listReguler.isNotEmpty()) {
                            dataFinal.add("Link Penting")
                            dataFinal.addAll(listReguler)
                        }
                        if (listSosmed.isNotEmpty()) {
                            dataFinal.add("Sosial Media Resmi")
                            dataFinal.addAll(listSosmed)
                        }

                        listDataGabungan.clear()
                        listDataGabungan.addAll(dataFinal)
                    } else {
                        val pesan = jsonObject.optString("pesan", "Tidak ada data")
                        Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: JSONException) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error parsing data JSON", Toast.LENGTH_SHORT).show()
                }
            },
            { error ->
                isLoading = false
                isRefreshing = false
                Toast.makeText(this, "Error koneksi: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        )

        Volley.newRequestQueue(this).add(stringRequest)
    }

    private fun openUrl(url: String) {
        var urlTujuan = url.trim()
        if (!urlTujuan.startsWith("http://") && !urlTujuan.startsWith("https://")) {
            urlTujuan = "http://$urlTujuan"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlTujuan))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal membuka link. Cek format URL.", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkScreen(
    items: List<Any>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    isAdmin: Boolean,
    onBackClick: () -> Unit,
    onRefresh: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (LinkItemModel) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Link Penting & Media Sosial",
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
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                )
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = onAddClick,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Tambah Link", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = RoundedCornerShape(24.dp)
                )
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading && items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada link yang tersedia",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    items(items) { item ->
                        if (item is String) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else if (item is LinkItemModel) {
                            LinkCardItem(link = item, onClick = { onItemClick(item) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinkCardItem(link: LinkItemModel, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = link.judul,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = link.link,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
