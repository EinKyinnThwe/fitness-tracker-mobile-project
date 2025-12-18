<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['user_id'])) {
    echo json_encode(['status' => false, 'data' => []]);
    exit();
}
$user_id = $_GET['user_id'];
$activity_type_filter = $_GET['filter'] ?? 'All';

$sql = "";
$params = [];
$types = "";

if ($activity_type_filter == 'All') {
    $sql = "(SELECT log_id, 'Walking' as activity_type, log_date, duration_minutes, NULL as distance_km, steps, 
                    NULL as pool_length_m, NULL as laps, NULL as stroke_type 
             FROM walking_logs WHERE user_id = ?)
            UNION ALL
            (SELECT log_id, activity_type, log_date, duration_minutes, distance_km, NULL as steps, 
                    NULL as pool_length_m, NULL as laps, NULL as stroke_type 
             FROM running_cycling_logs WHERE user_id = ?)
            UNION ALL
            (SELECT log_id, 'Swimming' as activity_type, log_date, duration_minutes, distance_km, NULL as steps, 
                    pool_length_m, laps, stroke_type 
             FROM swimming_logs WHERE user_id = ?)
            ORDER BY log_date DESC";

    $params = [$user_id, $user_id, $user_id];
    $types = "iii";

} elseif ($activity_type_filter == 'Walking') {
    $sql = "SELECT log_id, 'Walking' as activity_type, log_date, duration_minutes, distance_km, steps 
            FROM walking_logs WHERE user_id = ? ORDER BY log_date DESC";
    $params = [$user_id];
    $types = "i";

} elseif ($activity_type_filter == 'Running' || $activity_type_filter == 'Cycling') {
    $sql = "SELECT log_id, activity_type, log_date, duration_minutes, distance_km 
            FROM running_cycling_logs WHERE user_id = ? AND activity_type = ? ORDER BY log_date DESC";
    $params = [$user_id, $activity_type_filter];
    $types = "is";

} elseif ($activity_type_filter == 'Swimming') {
    $sql = "SELECT log_id, 'Swimming' as activity_type, log_date, duration_minutes, distance_km, 
                   pool_length_m, laps, stroke_type 
            FROM swimming_logs WHERE user_id = ? ORDER BY log_date DESC";
    $params = [$user_id];
    $types = "i";

} else {
    echo json_encode(['status' => true, 'data' => []]);
    $conn->close();
    exit();
}

$stmt = $conn->prepare($sql);
$stmt->bind_param($types, ...$params);
$stmt->execute();
$result = $stmt->get_result();

$history = [];
while ($row = $result->fetch_assoc()) {
    $history[] = $row;
}

echo json_encode(['status' => true, 'data' => $history]);

$stmt->close();
$conn->close();
?>