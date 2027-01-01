<?php
header("Content-Type: application/json");
require "config.php";

/* Check required fields */
if (
    empty($_POST['user_id']) ||
    empty($_POST['case_id']) ||
    empty($_POST['evidence_name'])
) {
    echo json_encode([
        "success" => false,
        "message" => "Required fields missing"
    ]);
    exit;
}

$user_id = intval($_POST['user_id']);
$case_id = intval($_POST['case_id']);
$evidence_name = $_POST['evidence_name'];
$evidence_type = $_POST['evidence_type'] ?? '';
$description = $_POST['description'] ?? '';

/* File upload */
$filePath = null;

if (!empty($_FILES['file']['name'])) {
    $uploadDir = "uploads/";
    if (!is_dir($uploadDir)) {
        mkdir($uploadDir, 0777, true);
    }

    $fileName = time() . "_" . basename($_FILES["file"]["name"]);
    $targetFile = $uploadDir . $fileName;

    if (move_uploaded_file($_FILES["file"]["tmp_name"], $targetFile)) {
        $filePath = $targetFile;
    }
}

$stmt = $conn->prepare(
    "INSERT INTO evidence 
    (case_id, user_id, evidence_name, evidence_type, file_path, description)
    VALUES (?, ?, ?, ?, ?, ?)"
);

$stmt->bind_param(
    "iissss",
    $case_id,
    $user_id,
    $evidence_name,
    $evidence_type,
    $filePath,
    $description
);

if ($stmt->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Evidence uploaded successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Failed to upload evidence"
    ]);
}

$stmt->close();
$conn->close();
?>
