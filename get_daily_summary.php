<?php

    include 'dbconfig.php';
    
    if($_SERVER['REQUEST_METHOD'] === 'GET') {
        exit();
    }

    if(!isset($_GET['user_id'])) {
        echo json_encode([
                "status" => false,
                "message" => "User ID is required."
            ]);
            exit();
    }

        $user_id = $_GET['user_id'];

        // Fetch daily summary for the user
        $stmt = $conn -> prepare("SELECT SUM(steps) as total_steps FROM activity_logs WHERE user_id = ? AND DATE(log_date) = CURDATE()");
        $stmt -> bind_param("i", $user_id);
        $stmt -> execute();
        $result = $stmt -> get_result();
        $data = $result -> fetch_assoc();

        // If total steps is null, set it to 0
        $total_steps = $data['total_steps'] ?? 0;
        echo json_encode([
            "status" => true,
            "total-steps" => (int)$total_steps
        ]);

    $stmt -> close();
    $conn -> close();


    

?>