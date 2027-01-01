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
$status = $data['status'] ?? "all";
$search = $data['search'] ?? "";

$sql = "SELECT id, case_title, status, created_at
        FROM cases
        WHERE user_id = ?";

$params = [$user_id];
$types = "i";

if ($status !== "all") {
    $sql .= " AND status = ?";
    $params[] = $status;
    $types .= "s";
}

if (!empty($search)) {
    $sql .= " AND case_title LIKE ?";
    $params[] = "%$search%";
    $types .= "s";
}

$sql .= " ORDER BY created_at DESC";

$stmt = $conn->prepare($sql);
$stmt->bind_param($types, ...$params);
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
?>
