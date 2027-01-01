<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (empty($data['case_id'])) {
    echo json_encode([
        "success" => false,
        "message" => "case_id is required"
    ]);
    exit;
}

$case_id = intval($data['case_id']);
$search = $data['search'] ?? '';

$sql = "SELECT id, evidence_name, evidence_type, file_path, description, uploaded_at
        FROM evidence
        WHERE case_id = ?";

$params = [$case_id];
$types = "i";

if (!empty($search)) {
    $sql .= " AND evidence_name LIKE ?";
    $params[] = "%$search%";
    $types .= "s";
}

$sql .= " ORDER BY uploaded_at DESC";

$stmt = $conn->prepare($sql);
$stmt->bind_param($types, ...$params);
$stmt->execute();
$result = $stmt->get_result();

$evidence = [];
while ($row = $result->fetch_assoc()) {
    $evidence[] = $row;
}

echo json_encode([
    "success" => true,
    "evidence" => $evidence
]);

$stmt->close();
$conn->close();
?>
