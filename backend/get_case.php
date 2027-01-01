<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (empty($data['case_id'])) {
    echo json_encode(["success" => false, "message" => "Case ID required"]);
    exit;
}

$case_id = intval($data['case_id']);
$user_id = isset($data['user_id']) ? intval($data['user_id']) : null;

$sql = "SELECT id, user_id, case_title, suspect_name, victim_name, priority, description, status, created_at FROM cases WHERE id = ?";
if ($user_id) {
    $sql .= " AND user_id = ?";
}

$stmt = $conn->prepare($sql);
if ($user_id) {
    $stmt->bind_param("ii", $case_id, $user_id);
} else {
    $stmt->bind_param("i", $case_id);
}

$stmt->execute();
$result = $stmt->get_result();

if ($row = $result->fetch_assoc()) {
    echo json_encode(["success" => true, "case" => $row]);
} else {
    echo json_encode(["success" => false, "message" => "Case not found"]);
}

$stmt->close();
$conn->close();
?>
