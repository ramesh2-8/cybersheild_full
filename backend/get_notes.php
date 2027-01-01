<?php
header("Content-Type: application/json");
require "config.php";

$user_id = $_GET['user_id'] ?? 0;

$stmt = $conn->prepare("SELECT id, note, created_at FROM notes WHERE user_id=? ORDER BY created_at DESC");
$stmt->bind_param("i", $user_id);
$stmt->execute();

$result = $stmt->get_result();
$notes = [];

while ($row = $result->fetch_assoc()) {
    $notes[] = $row;
}

echo json_encode(["success" => true, "notes" => $notes]);

$stmt->close();
$conn->close();
