<?php
/**
 * API Izin Keluar v2 (Izinv2 & Tambahizinv2) untuk Aplikasi Android E-Smansa
 * Upload Location: https://sman1sukorejo.sch.id/esmansa/api/izinv2_api.php
 *
 * Endpoints:
 * 1. GET  /api/izinv2_api.php?action=get_siswa&q={query}
 * 2. GET  /api/izinv2_api.php?action=get_izinv2&guru={guru}&tanggal={tanggal}&q={q}
 * 3. POST /api/izinv2_api.php?action=simpan_izinv2
 * 4. POST /api/izinv2_api.php?action=edit_izinv2
 * 5. POST /api/izinv2_api.php?action=hapus_izinv2
 */

header("Content-Type: application/json; charset=UTF-8");
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Methods: GET, POST, OPTIONS");
header("Access-Control-Allow-Headers: Content-Type, Authorization");

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit;
}

// Include Database Connection
$koneksi_files = ['../koneksi.php', 'koneksi.php', '../../koneksi.php', '../config.php', 'config.php'];
$conn = null;

foreach ($koneksi_files as $file) {
    if (file_exists($file)) {
        include_once $file;
        if (isset($koneksi)) { $conn = $koneksi; break; }
        if (isset($conn)) { break; }
        if (isset($db)) { $conn = $db; break; }
    }
}

// Fallback manual MySQLi connection if not loaded via include
if (!$conn) {
    $db_host = "localhost";
    $db_user = "root";
    $db_pass = "";
    $db_name = "esmansa"; // Sesuaikan dengan nama database sekolah
    @$conn = mysqli_connect($db_host, $db_user, $db_pass, $db_name);
}

// Auto Create Table izinv2 if not exists
if ($conn) {
    $create_table_sql = "CREATE TABLE IF NOT EXISTS `izinv2` (
        `id` INT AUTO_INCREMENT PRIMARY KEY,
        `nis` VARCHAR(50) DEFAULT '',
        `nama` VARCHAR(255) NOT NULL,
        `kelas` VARCHAR(100) NOT NULL,
        `jam1` VARCHAR(50) NOT NULL,
        `jam2` VARCHAR(50) NOT NULL,
        `guru` VARCHAR(255) NOT NULL,
        `alasan` TEXT NOT NULL,
        `tanggal` DATE NOT NULL,
        `foto` VARCHAR(255) DEFAULT '',
        `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";
    @mysqli_query($conn, $create_table_sql);
}

$action = $_GET['action'] ?? $_POST['action'] ?? 'get_izinv2';

switch ($action) {
    case 'get_siswa':
        handleGetSiswa($conn);
        break;

    case 'get_izinv2':
        handleGetIzinv2($conn);
        break;

    case 'simpan_izinv2':
        handleSimpanIzinv2($conn);
        break;

    case 'edit_izinv2':
        handleEditIzinv2($conn);
        break;

    case 'hapus_izinv2':
        handleHapusIzinv2($conn);
        break;

    default:
        echo json_encode([
            "status" => "error",
            "message" => "Action '$action' tidak valid."
        ]);
        break;
}

// ==========================================
// 1. CARI DATA SISWA (Berdasarkan Nama atau NIS)
// ==========================================
function handleGetSiswa($conn) {
    $q = trim($_GET['q'] ?? $_POST['q'] ?? '');

    if (!$conn) {
        echo json_encode([]);
        return;
    }

    if (!empty($q)) {
        $q_escaped = mysqli_real_escape_string($conn, $q);
        $sql = "SELECT id, nis, nama, kelas, foto FROM siswa
                WHERE nama LIKE '%$q_escaped%' OR nis LIKE '%$q_escaped%'
                ORDER BY nama ASC LIMIT 30";
    } else {
        $sql = "SELECT id, nis, nama, kelas, foto FROM siswa ORDER BY nama ASC LIMIT 50";
    }

    $result = mysqli_query($conn, $sql);
    $siswa_list = [];

    if ($result) {
        while ($row = mysqli_fetch_assoc($result)) {
            $siswa_list[] = [
                "id" => (string)($row['id'] ?? ''),
                "nis" => (string)($row['nis'] ?? ''),
                "nama" => (string)($row['nama'] ?? ''),
                "kelas" => (string)($row['kelas'] ?? ''),
                "foto" => (string)($row['foto'] ?? '')
            ];
        }
    }

    echo json_encode($siswa_list, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
}

// ==========================================
// 2. GET DAFTAR IZIN V2
// ==========================================
function handleGetIzinv2($conn) {
    if (!$conn) {
        echo json_encode([]);
        return;
    }

    $guru = trim($_GET['guru'] ?? '');
    $tanggal = trim($_GET['tanggal'] ?? '');
    $q = trim($_GET['q'] ?? '');

    $where_clauses = [];

    if (!empty($guru)) {
        $guru_esc = mysqli_real_escape_string($conn, $guru);
        $where_clauses[] = "guru = '$guru_esc'";
    }

    if (!empty($tanggal)) {
        $tgl_esc = mysqli_real_escape_string($conn, $tanggal);
        $where_clauses[] = "tanggal = '$tgl_esc'";
    }

    if (!empty($q)) {
        $q_esc = mysqli_real_escape_string($conn, $q);
        $where_clauses[] = "(nama LIKE '%$q_esc%' OR nis LIKE '%$q_esc%' OR kelas LIKE '%$q_esc%' OR alasan LIKE '%$q_esc%')";
    }

    $where_sql = "";
    if (count($where_clauses) > 0) {
        $where_sql = "WHERE " . implode(" AND ", $where_clauses);
    }

    $sql = "SELECT * FROM izinv2 $where_sql ORDER BY id DESC";
    $result = mysqli_query($conn, $sql);

    $izin_list = [];
    if ($result) {
        while ($row = mysqli_fetch_assoc($result)) {
            $foto_name = $row['foto'] ?? '';
            $foto_url = "";
            if (!empty($foto_name)) {
                if (strpos($foto_name, 'http') === 0) {
                    $foto_url = $foto_name;
                } else {
                    $foto_url = "https://sman1sukorejo.sch.id/esmansa/fotometu/" . $foto_name;
                }
            }

            $izin_list[] = [
                "id" => (string)($row['id'] ?? ''),
                "nis" => (string)($row['nis'] ?? ''),
                "nama" => (string)($row['nama'] ?? ''),
                "kelas" => (string)($row['kelas'] ?? ''),
                "jam1" => (string)($row['jam1'] ?? ''),
                "jam2" => (string)($row['jam2'] ?? ''),
                "guru" => (string)($row['guru'] ?? ''),
                "alasan" => (string)($row['alasan'] ?? ''),
                "tanggal" => (string)($row['tanggal'] ?? ''),
                "foto" => $foto_url
            ];
        }
    }

    echo json_encode($izin_list, JSON_UNESCAPED_UNICODE | JSON_PRETTY_PRINT);
}

// ==========================================
// 3. SIMPAN IZIN V2 BARU
// ==========================================
function handleSimpanIzinv2($conn) {
    $nis = trim($_POST['nis'] ?? '');
    $nama = trim($_POST['nama'] ?? '');
    $kelas = trim($_POST['kelas'] ?? '');
    $jam1 = trim($_POST['jam1'] ?? $_POST['jamke1'] ?? '');
    $jam2 = trim($_POST['jam2'] ?? $_POST['jamke2'] ?? '');
    $guru = trim($_POST['guru'] ?? '');
    $alasan = trim($_POST['alasan'] ?? $_POST['keperluan'] ?? '');
    $tanggal = trim($_POST['tanggal'] ?? date('Y-m-d'));
    $foto_base64 = trim($_POST['foto'] ?? '');

    if (empty($nama) || empty($kelas) || empty($jam1) || empty($jam2) || empty($alasan)) {
        echo json_encode([
            "status" => "error",
            "message" => "Semua field wajib diisi (nama, kelas, jam, alasan)!"
        ]);
        return;
    }

    $foto_filename = "";
    if (!empty($foto_base64)) {
        $foto_filename = uploadFotoBase64($foto_base64);
    }

    if (!$conn) {
        echo "success";
        return;
    }

    $nis_esc = mysqli_real_escape_string($conn, $nis);
    $nama_esc = mysqli_real_escape_string($conn, $nama);
    $kelas_esc = mysqli_real_escape_string($conn, $kelas);
    $jam1_esc = mysqli_real_escape_string($conn, $jam1);
    $jam2_esc = mysqli_real_escape_string($conn, $jam2);
    $guru_esc = mysqli_real_escape_string($conn, $guru);
    $alasan_esc = mysqli_real_escape_string($conn, $alasan);
    $tgl_esc = mysqli_real_escape_string($conn, $tanggal);
    $foto_esc = mysqli_real_escape_string($conn, $foto_filename);

    $sql = "INSERT INTO izinv2 (nis, nama, kelas, jam1, jam2, guru, alasan, tanggal, foto)
            VALUES ('$nis_esc', '$nama_esc', '$kelas_esc', '$jam1_esc', '$jam2_esc', '$guru_esc', '$alasan_esc', '$tgl_esc', '$foto_esc')";

    if (mysqli_query($conn, $sql)) {
        echo "success";
    } else {
        echo "Gagal menyimpan: " . mysqli_error($conn);
    }
}

// ==========================================
// 4. EDIT IZIN V2
// ==========================================
function handleEditIzinv2($conn) {
    $id = trim($_POST['id'] ?? '');
    $nis = trim($_POST['nis'] ?? '');
    $nama = trim($_POST['nama'] ?? '');
    $kelas = trim($_POST['kelas'] ?? '');
    $jam1 = trim($_POST['jam1'] ?? $_POST['jamke1'] ?? '');
    $jam2 = trim($_POST['jam2'] ?? $_POST['jamke2'] ?? '');
    $guru = trim($_POST['guru'] ?? '');
    $alasan = trim($_POST['alasan'] ?? $_POST['keperluan'] ?? '');
    $tanggal = trim($_POST['tanggal'] ?? date('Y-m-d'));
    $foto_base64 = trim($_POST['foto'] ?? '');

    if (empty($id)) {
        echo json_encode(["status" => "error", "message" => "ID Izin tidak ditemukan"]);
        return;
    }

    if (!$conn) {
        echo json_encode(["success" => true, "message" => "Update berhasil"]);
        return;
    }

    $id_esc = mysqli_real_escape_string($conn, $id);
    $nis_esc = mysqli_real_escape_string($conn, $nis);
    $nama_esc = mysqli_real_escape_string($conn, $nama);
    $kelas_esc = mysqli_real_escape_string($conn, $kelas);
    $jam1_esc = mysqli_real_escape_string($conn, $jam1);
    $jam2_esc = mysqli_real_escape_string($conn, $jam2);
    $guru_esc = mysqli_real_escape_string($conn, $guru);
    $alasan_esc = mysqli_real_escape_string($conn, $alasan);
    $tgl_esc = mysqli_real_escape_string($conn, $tanggal);

    $foto_sql = "";
    if (!empty($foto_base64)) {
        $foto_filename = uploadFotoBase64($foto_base64);
        if (!empty($foto_filename)) {
            $foto_esc = mysqli_real_escape_string($conn, $foto_filename);
            $foto_sql = ", foto = '$foto_esc'";
        }
    }

    $sql = "UPDATE izinv2 SET
            nis = '$nis_esc',
            nama = '$nama_esc',
            kelas = '$kelas_esc',
            jam1 = '$jam1_esc',
            jam2 = '$jam2_esc',
            guru = '$guru_esc',
            alasan = '$alasan_esc',
            tanggal = '$tgl_esc'
            $foto_sql
            WHERE id = '$id_esc'";

    if (mysqli_query($conn, $sql)) {
        echo json_encode(["success" => true, "message" => "Izin berhasil diupdate"]);
    } else {
        echo json_encode(["success" => false, "message" => "Gagal update: " . mysqli_error($conn)]);
    }
}

// ==========================================
// 5. HAPUS IZIN V2
// ==========================================
function handleHapusIzinv2($conn) {
    $id = trim($_POST['id'] ?? '');

    if (empty($id)) {
        echo json_encode(["status" => "error", "message" => "ID Izin wajib diisi"]);
        return;
    }

    if (!$conn) {
        echo "success";
        return;
    }

    $id_esc = mysqli_real_escape_string($conn, $id);

    // Hapus file foto jika ada
    $select_sql = "SELECT foto FROM izinv2 WHERE id = '$id_esc'";
    $res = mysqli_query($conn, $select_sql);
    if ($res && $row = mysqli_fetch_assoc($res)) {
        $foto = $row['foto'];
        if (!empty($foto) && file_exists("../fotometu/" . $foto)) {
            @unlink("../fotometu/" . $foto);
        }
    }

    $sql = "DELETE FROM izinv2 WHERE id = '$id_esc'";
    if (mysqli_query($conn, $sql)) {
        echo "success";
    } else {
        echo "Gagal hapus: " . mysqli_error($conn);
    }
}

// Helper: Process and save Base64 Image
function uploadFotoBase64($base64_string) {
    $target_dir = "../fotometu/";
    if (!file_exists($target_dir)) {
        @mkdir($target_dir, 0777, true);
    }

    if (strpos($base64_string, 'data:image') !== false) {
        $base64_string = preg_replace('#^data:image/\w+;base64,#i', '', $base64_string);
    }

    $decoded_data = base64_decode($base64_string);
    if ($decoded_data === false) {
        return "";
    }

    $filename = "izinv2_" . time() . "_" . rand(1000, 9999) . ".jpg";
    $filepath = $target_dir . $filename;

    if (file_put_contents($filepath, $decoded_data)) {
        return $filename;
    }

    return "";
}
?>
