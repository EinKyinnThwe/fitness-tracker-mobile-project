<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['user_id'])) {
    echo json_encode(['status' => false, 'message' => 'User ID is required.']);
    exit();
}
$user_id = $_GET['user_id'];

$stmt_goal = $conn -> prepare("SELECT goal_value FROM user_goals WHERE user_id = ? AND goal_type = 'weekly_running_distance'");
$stmt_goal -> bind_param("i", $user_id);
$stmt_goal -> execute();
$result_goal = $stmt_goal -> get_result() -> fetch_assoc();
$running_goal = $result_goal['goal_value'] ?? 20.0;
$stmt_goal -> close();

$stmt_progress = $conn -> prepare("SELECT SUM(distance_km) as weekly_distance FROM running_cycling_logs WHERE user_id = ? AND activity_type = 'Running' AND log_date >= CURDATE() - INTERVAL 6 DAY");
$stmt_progress -> bind_param("i", $user_id);
$stmt_progress -> execute();
$result_progress = $stmt_progress -> get_result() -> fetch_assoc();
$weekly_distance = $result_progress['weekly_distance'] ?? 0;
$stmt_progress -> close();

echo json_encode([
    'status' => true, 
    'weekly_distance' => (float)$weekly_distance,
    'running_goal' => (float)$running_goal
]);

$conn->close();
?>