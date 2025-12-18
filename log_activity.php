<?php
include 'dbconfig.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    exit();
}

$data = json_decode(file_get_contents('php://input'), true);

if (empty($data['user_id']) || empty($data['activity_type']) || !isset($data['duration_minutes'])) {
    echo json_encode(['status' => false, 'message' => 'Required fields missing.']);
    exit();
}

$user_id = $data['user_id'];
$activity_type = $data['activity_type'];
$duration_minutes = $data['duration_minutes'];
$distance_km = $data['distance_km'] ?? NULL;
$calories_burned = $data['calories_burned'] ?? NULL;
$steps = $data['steps'] ?? NULL;
$path_polyline = $data['path_polyline'] ?? NULL;
$pool_length_m = $data['pool_length_m'] ?? NULL;
$laps = $data['laps'] ?? NULL;
$stroke_type = $data['stroke_type'] ?? NULL;

$sql = "";
$types = "";
$params = [];

switch ($activity_type) {
    case 'Walking':
        $sql = "INSERT INTO walking_logs (user_id, duration_minutes, calories_burned, steps, path_polyline) VALUES (?, ?, ?, ?, ?)";
        $types = "iidis";
        $params = [$user_id, $duration_minutes, $calories_burned, $steps, $path_polyline];
        break;
    case 'Running':
    case 'Cycling':
        $sql = "INSERT INTO running_cycling_logs (user_id, activity_type, duration_minutes, distance_km, calories_burned, path_polyline) VALUES (?, ?, ?, ?, ?, ?)";
        $types = "isidis";
        $params = [$user_id, $activity_type, $duration_minutes, $distance_km, $calories_burned, $path_polyline];
        break;
    case 'Swimming':
        $sql = "INSERT INTO swimming_logs (user_id, duration_minutes, distance_km, calories_burned, pool_length_m, laps, stroke_type) VALUES (?, ?, ?, ?, ?, ?, ?)";
        $types = "iidiiis";
        $params = [$user_id, $duration_minutes, $distance_km, $calories_burned, $pool_length_m, $laps, $stroke_type];
        break;
    default:
        echo json_encode(['status' => false, 'message' => 'Unsupported activity type.']);
        exit();
}

$stmt = $conn->prepare($sql);
$stmt->bind_param($types, ...$params);

if ($stmt->execute()) {
    echo json_encode([
        'status' => true, 
        'message' => 'Activity logged successfully!'  
    ]);
} else {
    echo json_encode([
        'status' => false, 
        'message' => 'Failed to log activity: ' . $stmt->error
    ]);
}

$stmt->close();
$conn->close();
?>