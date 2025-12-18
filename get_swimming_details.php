<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['user_id'])) {
    echo json_encode(['status' => false, 'message' => 'User ID is required.']);
    exit();
}
$user_id = $_GET['user_id'];

$stmt_goal = $conn -> prepare("SELECT goal_value FROM user_goals WHERE user_id = ? AND goal_type = 'monthly_swimming_duration'");
$stmt_goal -> bind_param("i", $user_id);
$stmt_goal -> execute();
$result_goal = $stmt_goal -> get_result() -> fetch_assoc();
$swimming_goal = $result_goal['goal_value'] ?? 240;
$stmt_goal -> close();

$stmt_progress = $conn -> prepare("SELECT SUM(duration_minutes) as monthly_duration FROM swimming_logs WHERE user_id = ? AND MONTH(log_date) = MONTH(CURDATE()) AND YEAR(log_date) = YEAR(CURDATE())");
$stmt_progress -> bind_param("i", $user_id);
$stmt_progress -> execute();
$result_progress = $stmt_progress -> get_result() -> fetch_assoc();
$monthly_duration = $result_progress['monthly_duration'] ?? 0;
$stmt_progress -> close();

echo json_encode([
    'status' => true, 
    'monthly_duration' => (int)$monthly_duration,
    'swimming_goal' => (int)$swimming_goal
]);

$conn->close();
?>