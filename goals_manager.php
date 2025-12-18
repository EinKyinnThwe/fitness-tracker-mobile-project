<?php
include 'dbconfig.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    exit();
}

$data = json_decode(file_get_contents('php://input'), true);
if (empty($data['user_id']) || empty($data['goal_type']) || !isset($data['goal_value'])) {
    echo json_encode(['status' => false, 'message' => 'Required fields are missing.']);
    exit();
}
$user_id = $data['user_id'];
$goal_type = $data['goal_type'];
$goal_value = $data['goal_value'];

$stmt = $conn->prepare("INSERT INTO user_goals (user_id, goal_type, goal_value) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE goal_value = ?");
$stmt->bind_param("isdd", $user_id, $goal_type, $goal_value, $goal_value);

if ($stmt->execute()) {
    echo json_encode(['status' => true, 'message' => 'Goal saved successfully.']);
} else {
    echo json_encode(['status' => false, 'message' => 'Failed to save goal.']);
}
$stmt->close();
$conn->close();
?>