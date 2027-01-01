<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['task_id'], $data['status'])) {
    echo json_encode(["success" => false, "message" => "Missing task_id or status"]);
    exit;
}

$task_id = intval($data['task_id']);
$status = trim($data['status']);

$stmt = $conn->prepare("UPDATE tasks SET status = ? WHERE id = ?");
if (!$stmt) {
    echo json_encode(["success" => false, "message" => "Prepare failed"]);
    exit;
}
$stmt->bind_param("si", $status, $task_id);
if ($stmt->execute()) {
    echo json_encode(["success" => true, "message" => "Status updated"]);
} else {
    echo json_encode(["success" => false, "message" => "Update failed"]);
}

$stmt->close();
$conn->close();
