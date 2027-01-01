<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

/* Validate required fields */
if (
    empty($data['user_id']) ||
    empty($data['case_title']) ||
    empty($data['priority']) ||
    empty($data['description'])
) {
    echo json_encode([
        "success" => false,
        "message" => "Required fields missing"
    ]);
    exit;
}

$user_id = intval($data['user_id']);
$case_title = trim($data['case_title']);
$suspect_name = $data['suspect_name'] ?? null;
$victim_name = $data['victim_name'] ?? null;
$priority = $data['priority'];
$description = trim($data['description']);
$status = "open";

/* Validate priority */
if (!in_array($priority, ['Low', 'Medium', 'High'])) {
    echo json_encode([
        "success" => false,
        "message" => "Invalid priority value"
    ]);
    exit;
}

$stmt = $conn->prepare(
    "INSERT INTO cases 
    (user_id, case_title, suspect_name, victim_name, priority, description, status)
    VALUES (?, ?, ?, ?, ?, ?, ?)"
);

$stmt->bind_param(
    "issssss",
    $user_id,
    $case_title,
    $suspect_name,
    $victim_name,
    $priority,
    $description,
    $status
);

if ($stmt->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Case created successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Failed to create case"
    ]);
}

$stmt->close();
$conn->close();
?>
