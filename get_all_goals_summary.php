<?php
ini_set('display_errors', 1);
error_reporting(E_ALL);

include 'dbconfig.php';

if (!isset($_GET['user_id'])) {
    echo json_encode(['status' => false, 'message' => 'User ID is required.']);
    exit();
}
$user_id = $_GET['user_id'];

$goals = [
    'daily_steps' => 10000,
    'weekly_running_distance' => 20,
    'monthly_cycling_distance' => 100,
    'monthly_swimming_duration' => 240
];
$stmt_goals = $conn->prepare("SELECT goal_type, goal_value FROM user_goals WHERE user_id = ?");
$stmt_goals->bind_param("i", $user_id);
$stmt_goals->execute();
$result = $stmt_goals->get_result();
while ($row = $result->fetch_assoc()) {
    $goals[$row['goal_type']] = (float)$row['goal_value'];
}
$stmt_goals->close();

$progress = [];

$stmt_steps = $conn->prepare("SELECT SUM(steps) as total_steps FROM walking_logs WHERE user_id = ? AND DATE(log_date) = CURDATE()");
$stmt_steps->bind_param("i", $user_id);
$stmt_steps->execute();
$progress['daily_steps'] = $stmt_steps->get_result()->fetch_assoc()['total_steps'] ?? 0;
$stmt_steps->close();

$stmt_running = $conn->prepare("SELECT SUM(distance_km) as weekly_distance FROM running_cycling_logs WHERE user_id = ? AND activity_type = 'Running' AND log_date >= CURDATE() - INTERVAL 6 DAY");
$stmt_running->bind_param("i", $user_id);
$stmt_running->execute();
$progress['weekly_running_distance'] = $stmt_running->get_result()->fetch_assoc()['weekly_distance'] ?? 0;
$stmt_running->close();

$stmt_cycling = $conn->prepare("SELECT SUM(distance_km) as monthly_distance FROM running_cycling_logs WHERE user_id = ? AND activity_type = 'Cycling' AND log_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01')");
$stmt_cycling->bind_param("i", $user_id);
$stmt_cycling->execute();
$progress['monthly_cycling_distance'] = $stmt_cycling->get_result()->fetch_assoc()['monthly_distance'] ?? 0;
$stmt_cycling->close();

$stmt_swimming = $conn->prepare("SELECT SUM(duration_minutes) as monthly_duration FROM swimming_logs WHERE user_id = ? AND log_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01')");
$stmt_swimming->bind_param("i", $user_id);
$stmt_swimming->execute();
$progress['monthly_swimming_duration'] = $stmt_swimming->get_result()->fetch_assoc()['monthly_duration'] ?? 0;
$stmt_swimming->close();

echo json_encode([
    'status' => true,
    'goals' => $goals,
    'progress' => $progress
]);

$conn->close();
?>