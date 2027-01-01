<?php
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);
$user_id = $data['user_id'];
$case_id = $data['case_id'] ?? null;

$sql = "SELECT * FROM forensics_analysis WHERE user_id = ?";
$params = [$user_id];
$types = "i";

if ($case_id) {
    $sql .= " AND case_id = ?";
    $params[] = $case_id;
    $types .= "i";
}

$sql .= " ORDER BY created_at DESC";

$stmt = $conn->prepare($sql);
$stmt->bind_param($types, ...$params);
$stmt->execute();

$result = $stmt->get_result();
$rows = [];

while ($row = $result->fetch_assoc()) {
    $row['analysis_result'] = json_decode($row['analysis_result']);
    $rows[] = $row;
}

echo json_encode([
    "success" => true,
    "data" => $rows
]);
