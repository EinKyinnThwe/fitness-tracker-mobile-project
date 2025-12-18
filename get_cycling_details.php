<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['user_id'])) {
    echo json_encode(['status' => false, 'message' => 'User ID is required.']);
    exit();
}
$user_id = $_GET['user_id'];

$stmt_goal = $conn->prepare("SELECT goal_value FROM user_goals WHERE user_id = ? AND goal_type = 'monthly_cycling_distance'");
$stmt_goal->bind_param("i", $user_id);
$stmt_goal->execute();
$result_goal = $stmt_goal->get_result()->fetch_assoc();
$cycling_goal = $result_goal['goal_value'] ?? 100.0;
$stmt_goal->close();

$stmt_progress = $conn->prepare("SELECT SUM(distance_km) as monthly_distance FROM running_cycling_logs WHERE user_id = ? AND activity_type = 'Cycling' AND MONTH(log_date) = MONTH(CURDATE()) AND YEAR(log_date) = YEAR(CURDATE())");
$stmt_progress->bind_param("i", $user_id);
$stmt_progress->execute();
$result_progress = $stmt_progress->get_result()->fetch_assoc();
$monthly_distance = $result_progress['monthly_distance'] ?? 0;
$stmt_progress->close();

echo json_encode([
    'status' => true, 
    'monthly_distance' => (float)$monthly_distance,
    'cycling_goal' => (float)$cycling_goal
]);

$conn->close();
?>