<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['log_id']) || !isset($_GET['type'])) {
    echo json_encode(['status' => false, 'message' => 'Log ID and Activity Type are required.']);
    exit();
}
$log_id = $_GET['log_id'];
$activity_type = $_GET['type'];

$sql = "";
$table = "";

switch ($activity_type) {
    case 'Walking':
        $table = "walking_logs";
        break;
    case 'Running':
    case 'Cycling':
        $table = "running_cycling_logs";
        break;
    case 'Swimming':
        $table = "swimming_logs";
        break;
    default:
        echo json_encode(['status' => false, 'message' => 'Invalid activity type specified.']);
        exit();
}

$sql = "SELECT * FROM `$table` WHERE log_id = ?";
$stmt = $conn->prepare($sql);
if (!$stmt) {
    echo json_encode(['status' => false, 'message' => 'Database query preparation failed: ' . $conn->error]);
    $conn->close();
    exit();
}
$stmt->bind_param("i", $log_id);
$stmt->execute();
$result = $stmt->get_result();

if ($log = $result->fetch_assoc()) {
    if (!isset($log['activity_type'])) {
         $log['activity_type'] = $activity_type;
    }
    echo json_encode(['status' => true, 'data' => $log]);
} else {
    echo json_encode(['status' => false, 'message' => 'Log not found.']);
}

$stmt->close();
$conn->close();
?>