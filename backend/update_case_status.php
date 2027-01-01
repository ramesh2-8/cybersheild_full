<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (empty($data['case_id']) || empty($data['status'])) {
    echo json_encode(["success" => false, "message" => "Required fields missing"]);
    exit;
}

$case_id = intval($data['case_id']);
$status = trim($data['status']);
$user_id = isset($data['user_id']) ? intval($data['user_id']) : null;

if (!in_array($status, ['open', 'pending', 'closed'])) {
    echo json_encode(["success" => false, "message" => "Invalid status value"]);
    exit;
}

$sql = "UPDATE cases SET status = ? WHERE id = ?";
if ($user_id) {
    $sql .= " AND user_id = ?";
}

$stmt = $conn->prepare($sql);
if ($user_id) {
    $stmt->bind_param("sii", $status, $case_id, $user_id);
} else {
    $stmt->bind_param("si", $status, $case_id);
}

if ($stmt->execute()) {
    if ($stmt->affected_rows > 0) {
        echo json_encode(["success" => true, "message" => "Status updated"]);
    } else {
        echo json_encode(["success" => false, "message" => "No changes made or case not found"]);
    }
} else {
    echo json_encode(["success" => false, "message" => "Failed to update status"]);
}

$stmt->close();
$conn->close();
?>
