<?php
ini_set('display_errors', 1);
ini_set('display_startup_errors', 1);
error_reporting(E_ALL);

error_log("--- DEBUG START: upload_profile_image.php ---");
error_log("POST data: " . print_r($_POST, true));
error_log("FILES data: " . print_r($_FILES, true));

include 'dbconfig.php';

if (!isset($_POST['user_id']) || !isset($_FILES['profile_image'])) {
    error_log("ERROR: Missing user_id or profile_image");
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => 'User ID and profile image are required.']);
    exit();
}

$user_id = $_POST['user_id'];
if (!is_numeric($user_id) || (int)$user_id <= 0) {
    error_log("ERROR: Invalid user_id: $user_id");
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => 'Invalid user ID.']);
    exit();
}
$user_id = (int)$user_id;

$target_dir = "uploads/";

if (!is_dir($target_dir)) {
    if (!mkdir($target_dir, 0755, true)) {
        error_log("ERROR: Failed to create directory $target_dir");
        header('Content-Type: application/json');
        echo json_encode(['status' => false, 'message' => 'Cannot create upload directory.']);
        exit();
    }
}
if (!is_writable($target_dir)) {
    error_log("ERROR: Directory $target_dir is not writable");
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => 'Upload directory is not writable.']);
    exit();
}

if ($_FILES['profile_image']['error'] !== UPLOAD_ERR_OK) {
    $error_codes = [
        UPLOAD_ERR_INI_SIZE => 'File size exceeds server limit.',
        UPLOAD_ERR_FORM_SIZE => 'File size exceeds form limit.',
        UPLOAD_ERR_PARTIAL => 'File was only partially uploaded.',
        UPLOAD_ERR_NO_FILE => 'No file was uploaded.',
        UPLOAD_ERR_NO_TMP_DIR => 'Missing temporary folder.',
        UPLOAD_ERR_CANT_WRITE => 'Failed to write file to disk.',
        UPLOAD_ERR_EXTENSION => 'A PHP extension stopped the upload.'
    ];
    $message = $error_codes[$_FILES['profile_image']['error']] ?? 'Unknown upload error.';
    error_log("ERROR: File upload error code: " . $_FILES['profile_image']['error']);
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => $message]);
    exit();
}

$max_size = 5 * 1024 * 1024; // 5MB
if ($_FILES['profile_image']['size'] > $max_size) {
    error_log("ERROR: File size too large: " . $_FILES['profile_image']['size']);
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => 'File size exceeds 5MB limit.']);
    exit();
}

$image_extension = strtolower(pathinfo($_FILES['profile_image']['name'], PATHINFO_EXTENSION));
$allowed_types = ['jpg', 'png', 'jpeg'];
if (!in_array($image_extension, $allowed_types)) {
    error_log("ERROR: Invalid file type: $image_extension");
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => 'Only JPG, JPEG, and PNG files are allowed.']);
    exit();
}

$unique_filename = $user_id . '_' . time() . '.' . $image_extension;
$target_file = $target_dir . $unique_filename;

error_log("Attempting to move file from: " . $_FILES['profile_image']['tmp_name'] . " to $target_file");

if (move_uploaded_file($_FILES['profile_image']['tmp_name'], $target_file)) {
    $stmt = $conn->prepare("UPDATE users SET profile_image_url = ? WHERE id = ?");
    $stmt->bind_param("si", $target_file, $user_id);

    if ($stmt->execute()) {
        error_log("SUCCESS: File uploaded and database updated: $target_file");
        header('Content-Type: application/json');
        echo json_encode([
            'status' => true,
            'message' => 'Profile image updated.',
            'image_url' => $target_file
        ]);
    } else {
        error_log("ERROR: Database update failed: " . $stmt->error);
        header('Content-Type: application/json');
        echo json_encode(['status' => false, 'message' => 'Failed to update database: ' . $stmt->error]);
    }
    $stmt->close();
} else {
    $message = 'Could not save uploaded file. Check server permissions or disk space.';
    error_log("ERROR: $message");
    header('Content-Type: application/json');
    echo json_encode(['status' => false, 'message' => $message]);
}

$conn->close();
error_log("--- DEBUG END: upload_profile_image.php ---");
?>