<?php

    // ini_set('display_errors', 1);
    // error_reporting(E_ALL);
    
    include 'dbconfig.php';

    // Ensure the request method is POST
    if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
        echo json_encode([
            "status" => false,
            "message" => "Invalid request method."
        ]);
        exit();
    }

    // Get the posted JSON data
    $data = json_decode(file_get_contents('php://input'), true);

    // Validate input
    if (empty($data['identifier']) || empty($data['password'])) {
        echo json_encode([
            "status" => false,
            "message" => "Email and password are required."
        ]);
        exit();
    }

    $identifier = $data['identifier'];
    $password = $data['password'];

    // Prepare a statement to fetch the user by their email
    $stmt = $conn->prepare("SELECT id, username, email, password_hash FROM users WHERE email = ? OR username = ?");
    $stmt->bind_param("ss", $identifier, $identifier);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result -> num_rows === 1) {
        $user = $result -> fetch_assoc();
        $password_hash_from_db = $user['password_hash'];

        // Verify the password
        if (password_verify($password, $password_hash_from_db)) {
            $userData = [
                'id' => $user['id'],
                'username' => $user['username'],
                'email' => $user['email']
            ];
            echo json_encode([
                "status" => true,
                "message" => "Login successful.",
                "user" => $userData
            ]);
        } else {
            echo json_encode([
                "status" => false,
                "message" => "Invalid email or password."
            ]);
        }
    } else {
        echo json_encode([
            "status" => false,
            "message" => "Invalid email or password."
        ]);
    }

    $stmt -> close();
    $conn -> close();
?>