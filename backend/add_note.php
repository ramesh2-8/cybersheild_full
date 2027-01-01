<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['user_id'], $data['note'])) {
    echo json_encode(["success" => false, "message" => "Missing fields"]);
    exit;
}

$stmt = $conn->prepare("INSERT INTO notes (user_id, note) VALUES (?, ?)");
$stmt->bind_param("is", $data['user_id'], $data['note']);

if ($stmt->execute()) {
    echo json_encode(["success" => true, "message" => "Note added"]);
} else {
    echo json_encode(["success" => false, "message" => "Failed"]);
}

$stmt->close();
$conn->close();
