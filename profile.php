<?php

    include 'dbconfig.php';

    // Check if the request method is Get
    if ($_SERVER['REQUEST_METHOD'] === 'GET') {
        if(!isset($_GET['user_id']) || empty($_GET['user_id'])){
            echo json_encode([
                "status" => false,
                "message" => "User ID is required."
            ]);
            exit();
        }

        $user_id = $_GET['user_id'];

        $stmt = $conn->prepare("SELECT username, email, weight, height, profile_image_url FROM users WHERE id = ?");
        $stmt->bind_param("i", $user_id);
        $stmt->execute();
        $result = $stmt->get_result();

        if ($user = $result->fetch_assoc()) {
            echo json_encode([
                "status" => true,
                "data" => $user
            ]);
        } else {
            echo json_encode([
                "status" => false,
                "message" => "User not found."
            ]);
        }
        $stmt -> close();
    } elseif ($_SERVER['REQUEST_METHOD'] === 'POST') {
        // Get the posted data JSON format
        $data = json_decode(file_get_contents('php://input'), true);

        if (empty($data['user_id']) || !isset($data['username']) || !isset($data['weight']) || !isset($data['height'])) {
            echo json_encode([
                "status" => false,
                "message" => "User ID, username, weight, and height are required."
            ]);
            exit;
        }
        
        $user_id = $data['user_id'] ?? '';
        $username = $data['username'] ?? '';
        $weight = $data['weight'] ?? '';
        $height = $data['height'] ?? '';

        // Basic Validation
        if (empty($user_id) || empty($weight) || empty($height)) {
            echo json_encode([
                "status" => false,
                "message" => "All fields are required."
            ]);
            exit;
        }

        // Check if the new username is already taken by another user
        $stmt_check = $conn -> prepare("SELECT id FROM users WHERE username = ? AND id != ?");
        $stmt_check -> bind_param("si", $username, $user_id);
        $stmt_check -> execute();
        $result_check = $stmt_check -> get_result();
        if ($result_check -> num_rows > 0) {
            echo json_encode([
                "status" => false,
                "message" => "Username is already taken."
            ]);
            $stmt_check -> close();
            exit();
        }
        $stmt_check -> close();

        // Update user profile using prepared statements
        $stmt = $conn->prepare("UPDATE users SET username = ?, weight = ?, height = ? WHERE id = ?");
        $stmt->bind_param("sddi", $username, $weight, $height, $user_id);

        if ($stmt->execute()) {
            echo json_encode([
                "status" => true,
                "message" => "Profile updated successfully.",
                'newUsername' => $username
            ]);
        } else {
            echo json_encode([
                "status" => false,
                "message" => "Failed to update profile."
            ]);
        }
        $stmt -> close();
    } else {
        echo json_encode([
            "status" => false,
            "message" => "Invalid request method."
        ]);
    }
    $conn -> close();

?>