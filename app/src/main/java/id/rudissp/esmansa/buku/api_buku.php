<?php
/**
 * API Katalog & Detail Buku Archive.org untuk Aplikasi Android (Perpus.kt & DetailBukuActivity.kt)
 * Menggantikan api_sibi.php dengan dukungan penuh buku Indonesia dari Archive.org.
 *
 * Endpoints:
 * 1. GET /api_buku.php/api/katalog?limit=100&q={query}&kategori={kategori}
 * 2. GET /api_buku.php/api/buku/{slug}
 * 
 * Juga mendukung format parameter query biasa:
 * - /api_buku.php?action=katalog&limit=100&q={query}&kategori={kategori}
 * - /api_buku.php?action=buku&slug={slug}
 */

header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type, Authorization");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

// 1. Parsing Path URL
$path = '';
if (isset($_SERVER['PATH_INFO']) && !empty($_SERVER['PATH_INFO'])) {
    $path = trim($_SERVER['PATH_INFO'], '/');
} else {
    $requestUri = parse_url($_SERVER['REQUEST_URI'] ?? '', PHP_URL_PATH);
    $scriptName = $_SERVER['SCRIPT_NAME'] ?? '';
    if (strpos($requestUri, $scriptName) === 0) {
        $path = trim(substr($requestUri, strlen($scriptName)), '/');
    } else {
        $path = trim($requestUri, '/');
    }
}

// Fallback parameter query ?action=...
$action = $_GET['action'] ?? $_GET['endpoint'] ?? '';
if (empty($action) && !empty($path)) {
    $segments = explode('/', $path);
    // misal: ['api', 'katalog'] atau ['api', 'buku', 'slug-123']
    if (count($segments) >= 2 && $segments[0] === 'api') {
        $action = $segments[1];
        if (($action === 'buku' || $action === 'unduh') && isset($segments[2])) {
            $slugParam = $segments[2];
        }
    } else {
        $action = $segments[0] ?? '';
    }
}

// 2. Load Database Buku Lokal (buku_archive_indonesia.json)
$jsonFile = __DIR__ . '/buku_archive_indonesia.json';
$localBooks = [];

if (file_exists($jsonFile)) {
    $rawContent = file_get_contents($jsonFile);
    $decoded = json_decode($rawContent, true);
    if (isset($decoded['hasil']) && is_array($decoded['hasil'])) {
        $localBooks = $decoded['hasil'];
    }
}

// 3. Routing Endpoint
switch ($action) {
    case 'katalog':
        handleKatalog($localBooks);
        break;

    case 'buku':
        $slug = $slugParam ?? $_GET['slug'] ?? '';
        handleDetailBuku($slug, $localBooks);
        break;

    case 'unduh':
        $slug = $slugParam ?? $_GET['slug'] ?? '';
        handleUnduhBuku($slug, $localBooks);
        break;

    default:
        echo json_encode([
            "status" => "ok",
            "message" => "API Katalog Buku Perpustakaan Digital Archive.org Aktif",
            "endpoints" => [
                "katalog" => "/api_buku.php/api/katalog?limit=50&q={query}&kategori={sastra|teks|modul|nonteks}",
                "detail"  => "/api_buku.php/api/buku/{slug}",
                "unduh"   => "/api_buku.php/api/unduh/{slug}"
            ],
            "total_buku_tersedia" => count($localBooks)
        ], JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES);
        break;
}

// ==========================================
// CONTROLLER: KATALOG BUKU
// ==========================================
function handleKatalog($books) {
    $limit = isset($_GET['limit']) ? (int)$_GET['limit'] : 50;
    if ($limit <= 0) $limit = 50;

    $query = isset($_GET['q']) ? trim(mb_strtolower($_GET['q'])) : '';
    $kategori = isset($_GET['kategori']) ? trim(mb_strtolower($_GET['kategori'])) : '';

    $filtered = [];
    foreach ($books as $b) {
        // Filter Kategori
        if (!empty($kategori) && $kategori !== 'terunduh' && $kategori !== 'semua') {
            $itemCat = mb_strtolower($b['kategori'] ?? '');
            if ($itemCat !== $kategori) {
                continue;
            }
        }

        // Filter Pencarian Query (judul, penulis, jenjang)
        if (!empty($query)) {
            $judul = mb_strtolower($b['judul'] ?? '');
            $penulis = mb_strtolower($b['penulis'] ?? '');
            $jenjang = mb_strtolower($b['jenjang'] ?? '');
            $slug = mb_strtolower($b['slug'] ?? '');

            if (strpos($judul, $query) === false && 
                strpos($penulis, $query) === false && 
                strpos($jenjang, $query) === false &&
                strpos($slug, $query) === false) {
                continue;
            }
        }

        $filtered[] = $b;
    }

    // Jika filter lokal tidak menemukan hasil, ambil langsung dari Archive.org
    if (empty($filtered)) {
        $defaultQuery = !empty($query) ? $query : 'indonesia';
        $liveBooks = searchArchiveOrgLive($defaultQuery, $limit);
        if (!empty($liveBooks)) {
            $filtered = $liveBooks;
        }
    }

    $total = count($filtered);
    $sliced = array_slice($filtered, 0, $limit);

    echo json_encode([
        "total" => $total,
        "hasil" => array_values($sliced)
    ], JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
}

// ==========================================
// CONTROLLER: DETAIL BUKU
// ==========================================
function handleDetailBuku($slug, $localBooks) {
    if (empty($slug)) {
        http_response_code(400);
        echo json_encode(["error" => "Slug buku wajib disertakan"]);
        return;
    }

    // Cari di dataset lokal terlebih dahulu
    $found = null;
    foreach ($localBooks as $b) {
        if (($b['slug'] ?? '') === $slug) {
            $found = $b;
            break;
        }
    }

    // Jika ditemukan di database lokal
    if ($found) {
        $detail = [
            "slug"        => $found['slug'] ?? $slug,
            "judul"       => $found['judul'] ?? "Buku Tanpa Judul",
            "penulis"     => $found['penulis'] ?? "Penulis Anonim",
            "penerbit"    => "Archive.org / Komunitas",
            "tahun"       => "2020",
            "isbn"        => "-",
            "jenjang"     => $found['jenjang'] ?? "Umum",
            "kurikulum"   => $found['kurikulum'] ?? "Archive.org",
            "cover_url"   => $found['cover_url'] ?? "https://archive.org/services/img/$slug",
            "unduh_url"   => $found['unduh_url'] ?? "",
            "catatan"     => "Buku digital Bahasa Indonesia yang diarsipkan secara publik dan legal di Internet Archive (Archive.org).",
            "ukuran_byte" => 15000000,
            "url_asal"    => "https://archive.org/details/" . $slug,
            "siap_unduh"  => !empty($found['unduh_url'])
        ];
        echo json_encode($detail, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        return;
    }

    // Jika tidak ada di lokal, ambil detail langsung dari Metadata API Archive.org
    $liveDetail = fetchArchiveOrgMetadataLive($slug);
    if ($liveDetail) {
        echo json_encode($liveDetail, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE);
        return;
    }

    http_response_code(404);
    echo json_encode(["error" => "Buku dengan slug '$slug' tidak ditemukan"]);
}

// ==========================================
// CONTROLLER: UNDUH BUKU (REDIRECT KE PDF ASLI)
// ==========================================
function handleUnduhBuku($slug, $localBooks) {
    if (empty($slug)) {
        http_response_code(400);
        echo json_encode(["error" => "Slug buku wajib disertakan"]);
        return;
    }

    // 1. Cek di dataset lokal
    foreach ($localBooks as $b) {
        if (($b['slug'] ?? '') === $slug && !empty($b['unduh_url'])) {
            header("Location: " . $b['unduh_url'], true, 302);
            exit;
        }
    }

    // 2. Ambil dari metadata Archive.org untuk mendapatkan nama file PDF asli
    $liveDetail = fetchArchiveOrgMetadataLive($slug);
    if ($liveDetail && !empty($liveDetail['unduh_url'])) {
        header("Location: " . $liveDetail['unduh_url'], true, 302);
        exit;
    }

    http_response_code(404);
    echo json_encode(["error" => "File PDF untuk buku '$slug' tidak ditemukan"]);
}

// ==========================================
// HELPER: PENCARIAN LIVE KE ARCHIVE.ORG
// ==========================================
function searchArchiveOrgLive($query, $limit = 20) {
    $qEsc = urlencode($query);
    $url = "https://archive.org/advancedsearch.php?q=mediatype%3Atexts+AND+%28language%3Aind+OR+language%3Aindonesian%29+AND+format%3A%28pdf%29+AND+($qEsc)&fl[]=identifier,title,creator,year,subject&sort[]=downloads+desc&rows=$limit&output=json";

    $opts = [
        "http" => [
            "header" => "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AndroidBukuScraper/1.0\r\n",
            "timeout" => 5
        ]
    ];
    $ctx = stream_context_create($opts);
    $resp = @file_get_contents($url, false, $ctx);
    if (!$resp) return [];

    $data = json_decode($resp, true);
    $docs = $data['response']['docs'] ?? [];
    $results = [];

    $scheme = (isset($_SERVER['HTTPS']) && $_SERVER['HTTPS'] === 'on') ? 'https' : 'http';
    $host = $_SERVER['HTTP_HOST'] ?? 'sman1sukorejo.sch.id';
    $script = $_SERVER['SCRIPT_NAME'] ?? '/esmansa/buku/api_buku.php';
    $baseApiUrl = "$scheme://$host$script";

    foreach ($docs as $d) {
        $id = $d['identifier'] ?? '';
        if (!$id) continue;
        $title = $d['title'] ?? $id;
        $author = $d['creator'] ?? 'Penulis Anonim';
        if (is_array($author)) $author = implode(', ', $author);

        $results[] = [
            "slug"      => $id,
            "judul"     => $title,
            "kategori"  => "nonteks",
            "kurikulum" => "Archive.org",
            "jenjang"   => "Umum",
            "penulis"   => $author,
            "cover_url" => "https://archive.org/services/img/" . $id,
            "unduh_url" => $baseApiUrl . "/api/unduh/" . $id
        ];
    }
    return $results;
}

// ==========================================
// HELPER: DETAIL LIVE DARI ARCHIVE.ORG
// ==========================================
function fetchArchiveOrgMetadataLive($slug) {
    $url = "https://archive.org/metadata/" . urlencode($slug);
    $opts = [
        "http" => [
            "header" => "User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AndroidBukuScraper/1.0\r\n",
            "timeout" => 6
        ]
    ];
    $ctx = stream_context_create($opts);
    $raw = @file_get_contents($url, false, $ctx);
    if (!$raw) return null;

    $data = json_decode($raw, true);
    if (!isset($data['metadata'])) return null;

    $meta = $data['metadata'];
    $files = $data['files'] ?? [];

    $pdfFile = null;
    $pdfSize = 0;
    foreach ($files as $f) {
        $name = $f['name'] ?? '';
        if (strtolower(substr($name, -4)) === '.pdf') {
            $pdfFile = $name;
            $pdfSize = (int)($f['size'] ?? 0);
            break;
        }
    }

    $title = $meta['title'] ?? $slug;
    $creator = $meta['creator'] ?? 'Penulis Anonim';
    if (is_array($creator)) $creator = implode(', ', $creator);

    return [
        "slug"        => $slug,
        "judul"       => $title,
        "penulis"     => $creator,
        "penerbit"    => "Archive.org / " . ($meta['uploader'] ?? 'Komunitas'),
        "tahun"       => (string)($meta['year'] ?? $meta['date'] ?? '2020'),
        "isbn"        => "-",
        "jenjang"     => "Umum",
        "kurikulum"   => "Archive.org",
        "cover_url"   => "https://archive.org/services/img/" . $slug,
        "unduh_url"   => $pdfFile ? ("https://archive.org/download/" . $slug . "/" . rawurlencode($pdfFile)) : "",
        "catatan"     => strip_tags((string)($meta['description'] ?? 'Tersedia di Archive.org')),
        "ukuran_byte" => $pdfSize,
        "url_asal"    => "https://archive.org/details/" . $slug,
        "siap_unduh"  => !empty($pdfFile)
    ];
}
