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
    "SELECT id, case_title FROM cases WHERE user_id = ?"
);
$stmt->bind_param("i", $user_id);
$stmt->execute();
$result = $stmt->get_result();

$cases = [];
while ($row = $result->fetch_assoc()) {
    $cases[] = $row;
}

echo json_encode([
    "success" => true,
    "cases" => $cases
]);

$stmt->close();
$conn->close();
