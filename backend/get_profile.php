<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (empty($data['user_id'])) {
    echo json_encode([
        "success" => false,
        "message" => "User ID required"
    ]);
    exit;
}

$user_id = intval($data['user_id']);

$stmt = $conn->prepare(
    "SELECT full_name, email, created_at 
     FROM users 
     WHERE id = ?"
);
$stmt->bind_param("i", $user_id);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows === 0) {
    echo json_encode([
        "success" => false,
        "message" => "User not found"
    ]);
    exit;
}

$user = $result->fetch_assoc();

echo json_encode([
    "success" => true,
    "profile" => [
        "full_name" => $user['full_name'],
        "email" => $user['email'],
        "member_since" => date("d/m/Y", strtotime($user['created_at']))
    ]
]);

$stmt->close();
$conn->close();
