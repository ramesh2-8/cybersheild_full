<?php
header("Content-Type: application/json");
require "config.php";

$sql = "SELECT id, title, description, category, created_at 
        FROM awareness 
        ORDER BY created_at DESC";

$result = $conn->query($sql);

$data = [];

while ($row = $result->fetch_assoc()) {
    $data[] = $row;
}

echo json_encode([
    "success" => true,
    "data" => $data
]);

$conn->close();
