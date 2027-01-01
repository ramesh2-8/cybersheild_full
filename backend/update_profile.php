<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (
    empty($data['user_id']) ||
    empty($data['full_name']) ||
    empty($data['email'])
) {
    echo json_encode([
        "success" => false,
        "message" => "All fields required"
    ]);
    exit;
}

$user_id = intval($data['user_id']);
$full_name = trim($data['full_name']);
$email = trim($data['email']);

$stmt = $conn->prepare(
    "UPDATE users 
     SET full_name = ?, email = ? 
     WHERE id = ?"
);
$stmt->bind_param("ssi", $full_name, $email, $user_id);

if ($stmt->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Profile updated successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Update failed"
    ]);
}

$stmt->close();
$conn->close();
