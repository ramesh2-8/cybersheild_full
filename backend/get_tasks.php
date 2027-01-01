<?php
header("Content-Type: application/json");
require "config.php";

$user_id = $_GET['user_id'] ?? 0;

// Select only known columns to avoid errors if optional columns are missing in the schema
$stmt = $conn->prepare("SELECT id, title, status, created_at, description, priority, due_date FROM tasks WHERE user_id=?");
$stmt->bind_param("i", $user_id);
$stmt->execute();

$result = $stmt->get_result();
$tasks = [];

while ($row = $result->fetch_assoc()) {
    $tasks[] = $row;
}

echo json_encode(["success" => true, "tasks" => $tasks]);

$stmt->close();
$conn->close();
