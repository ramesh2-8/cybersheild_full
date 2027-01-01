<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

$user_id = intval($data['user_id'] ?? 0);
$case_id = isset($data['case_id']) ? intval($data['case_id']) : null;

if ($user_id <= 0) {
    echo json_encode(["success" => false, "message" => "User ID required"]);
    exit;
}

$report = [];

// Fetch tasks for the user (global)
$tasks = [];
$taskStmt = $conn->prepare("SELECT id, title, status, created_at FROM tasks WHERE user_id = ?");
$taskStmt->bind_param("i", $user_id);
$taskStmt->execute();
$taskRes = $taskStmt->get_result();
while ($r = $taskRes->fetch_assoc()) {
    $tasks[] = $r;
}

if ($case_id) {
    // single case mode (backwards compatible)
    $caseStmt = $conn->prepare("SELECT id, case_title, status, created_at FROM cases WHERE id = ? AND user_id = ?");
    $caseStmt->bind_param("ii", $case_id, $user_id);
    $caseStmt->execute();
    $case = $caseStmt->get_result()->fetch_assoc();
    if (!$case) {
        echo json_encode(["success" => false, "message" => "Case not found"]);
        exit;
    }

    // evidence for this case
    $evidence = [];
    $evStmt = $conn->prepare("SELECT id, evidence_name, evidence_type, file_path, description, uploaded_at FROM evidence WHERE case_id = ?");
    $evStmt->bind_param("i", $case_id);
    $evStmt->execute();
    $evRes = $evStmt->get_result();
    while ($er = $evRes->fetch_assoc()) {
        $evidence[] = $er;
    }

    // forensics associated with this case
    $forensics = [];
    $fStmt = $conn->prepare("SELECT id, tool_type, file_path, analysis_result, confidence_score, created_at FROM forensics_analysis WHERE case_id = ?");
    $fStmt->bind_param("i", $case_id);
    $fStmt->execute();
    $fRes = $fStmt->get_result();
    while ($fr = $fRes->fetch_assoc()) {
        $fr['analysis_result'] = json_decode($fr['analysis_result'], true);
        $forensics[] = $fr;
    }

    $report = [
        "case" => $case,
        "evidence" => $evidence,
        "forensics" => $forensics,
        "tasks" => $tasks
    ];

    echo json_encode(["success" => true, "report" => $report]);
    $conn->close();
    exit;
} else {
    // all-cases mode
    $cases = [];
    $cStmt = $conn->prepare("SELECT id, case_title, status, created_at FROM cases WHERE user_id = ? ORDER BY created_at DESC");
    $cStmt->bind_param("i", $user_id);
    $cStmt->execute();
    $cRes = $cStmt->get_result();
    while ($c = $cRes->fetch_assoc()) {
        $cid = intval($c['id']);

        // evidence
        $evidence = [];
        $evStmt = $conn->prepare("SELECT id, evidence_name, evidence_type, file_path, description, uploaded_at FROM evidence WHERE case_id = ?");
        $evStmt->bind_param("i", $cid);
        $evStmt->execute();
        $evRes = $evStmt->get_result();
        while ($er = $evRes->fetch_assoc()) {
            $evidence[] = $er;
        }

        // forensics
        $forensics = [];
        $fStmt = $conn->prepare("SELECT id, tool_type, file_path, analysis_result, confidence_score, created_at FROM forensics_analysis WHERE case_id = ?");
        $fStmt->bind_param("i", $cid);
        $fStmt->execute();
        $fRes = $fStmt->get_result();
        while ($fr = $fRes->fetch_assoc()) {
            $fr['analysis_result'] = json_decode($fr['analysis_result'], true);
            $forensics[] = $fr;
        }

        $cases[] = [
            "case" => $c,
            "evidence" => $evidence,
            "forensics" => $forensics
        ];
    }

    $report = [
        "cases" => $cases,
        "tasks" => $tasks
    ];

    echo json_encode(["success" => true, "report" => $report]);
    $conn->close();
    exit;
}
