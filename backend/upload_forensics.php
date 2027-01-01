<?php
require "config.php";

if (
    !isset($_POST['user_id'], $_POST['tool_type']) ||
    !isset($_FILES['file'])
) {
    echo json_encode(["success" => false, "message" => "Required fields missing"]);
    exit;
}

$user_id = $_POST['user_id'];
$case_id = $_POST['case_id'] ?? null;
$tool_type = $_POST['tool_type'];

$uploadDir = "uploads/forensics/";
if (!is_dir($uploadDir)) mkdir($uploadDir, 0777, true);

$fileName = time() . "_" . basename($_FILES["file"]["name"]);
$filePath = $uploadDir . $fileName;

if (!move_uploaded_file($_FILES["file"]["tmp_name"], $filePath)) {
    echo json_encode(["success" => false, "message" => "File upload failed"]);
    exit;
}

/* 🔍 MOCK ANALYSIS (Replace with AI later) */
if ($tool_type === "metadata") {
    $analysis = json_encode([
        "camera" => "Unknown",
        "location" => "Not Available",
        "created_date" => "N/A"
    ]);
    $confidence = null;
} else {
    $analysis = json_encode([
        "is_deepfake" => false,
        "reason" => "No manipulation patterns detected"
    ]);
    $confidence = 92.45;
}

$stmt = $conn->prepare(
    "INSERT INTO forensics_analysis 
    (user_id, case_id, tool_type, file_path, analysis_result, confidence_score)
    VALUES (?, ?, ?, ?, ?, ?)"
);

$stmt->bind_param(
    "iisssd",
    $user_id,
    $case_id,
    $tool_type,
    $filePath,
    $analysis,
    $confidence
);

$stmt->execute();

echo json_encode([
    "success" => true,
    "message" => "Analysis completed",
    "tool_type" => $tool_type,
    "result" => json_decode($analysis),
    "confidence" => $confidence
]);
