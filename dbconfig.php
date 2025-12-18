<?php
    header("Content-Type: application/json");
    $host = "localhost:3307";
    $db_user = "root";
    $db_password = "";
    $db_name = "fitness_tracker_db";

    $conn = new mysqli($host, $db_user, $db_password, $db_name);

    if ($conn -> connect_error) {
        die(json_encode([
            "status" => false,
            "message" => "Database connection failed: " . $conn -> connect_error
        ]));
    }
?>