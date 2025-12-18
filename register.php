<?php
    include "dbconfig.php";

    // Check if the request method is POST
    if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
        echo json_encode([
            "status" => false,
            "message" => "Invalid request method."
        ]);
        exit;
    }

    // Get the posted data JSON format
    $data = json_decode(file_get_contents('php://input'), true);

    $username = $data['username'] ?? '';
    $email = $data['email'] ?? '';
    $password = $data['password'] ?? '';

    // Basic Validation
    if (empty($username) || empty($email) || empty($password)) {
        echo json_encode([
            "status" => false,
            "message" => "All fields are required."
        ]);
        exit;
    }

    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
        echo json_encode([
            "status" => false,
            "message" => "Invalid email format."
        ]);
        exit;
    }

    if (strlen($password) < 6) {
        echo json_encode([
            "status" => false,
            "message" => "Password must be at least 6 characters long."
        ]);
        exit;
    }

    // Check if username or email already exists using prepared statements
    $stmt = $conn -> prepare("SELECT id FROM users WHERE username = ? OR email = ?");
    $stmt -> bind_param("ss", $username, $email);
    $stmt -> execute();
    $stmt -> store_result();

    if ($stmt -> num_rows > 0) {
        echo json_encode([
            "status" => false,
            "message" => "Username or email already exists."
        ]);
        $stmt -> close();
        $conn -> close();
        exit;
    }

    $stmt -> close();

    // Password Hashing for the security
    $password_hash = password_hash($password, PASSWORD_BCRYPT);

    // Insert new user using prepared statements
    $stmt = $conn -> prepare("INSERT INTO users (username, email, password_hash) VALUES (?, ?, ?)");
    $stmt -> bind_param("sss", $username, $email, $password_hash);

    if ($stmt -> execute()) {
        echo json_encode([
            "status" => true,
            "message" => "User registered successfully."
        ]);
    } else {
        echo json_encode([
            "status" => false,
            "message" => "Registration failed. Please try again."
        ]);
    }

    $stmt -> close();
    $conn -> close();
?>