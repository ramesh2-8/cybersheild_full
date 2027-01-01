<?php
header("Content-Type: application/json");
require "config.php";

/* Read JSON */
$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['user_id'])) {
    echo json_encode([
        "success" => false,
        "message" => "User ID required"
    ]);
    exit;
}

$user_id = intval($data['user_id']);

/* Log incoming request for debugging */
error_log("dashboard.php: received user_id=" . $user_id);

/* If user_id == 0, return global totals for all users */
$isGlobal = ($user_id === 0);

/* Get user name (skip when global) */
if ($isGlobal) {
    $user = ['full_name' => 'All Users'];
} else {
    $userQuery = $conn->prepare(
        "SELECT full_name FROM users WHERE id = ?"
    );
    $userQuery->bind_param("i", $user_id);
    $userQuery->execute();
    $userResult = $userQuery->get_result();

    if ($userResult->num_rows === 0) {
        echo json_encode([
            "success" => false,
            "message" => "User not found"
        ]);
        exit;
    }

    $user = $userResult->fetch_assoc();
}

/* Helper to run count prepared statements and return integer (0 on error) */
function run_count($conn, $sql, $types = null, $params = []) {
    $stmt = $conn->prepare($sql);
    if ($stmt === false) {
        error_log("dashboard: prepare failed: " . $conn->error);
        return 0;
    }
    if ($types !== null && !empty($params)) {
        $stmt->bind_param($types, ...$params);
    }
    if (!$stmt->execute()) {
        error_log("dashboard: execute failed: " . $stmt->error);
        $stmt->close();
        return 0;
    }
    $res = $stmt->get_result();
    if ($res === false) {
        error_log("dashboard: get_result failed: " . $stmt->error);
        $stmt->close();
        return 0;
    }
    $row = $res->fetch_assoc();
    $stmt->close();
    return isset($row['total']) ? intval($row['total']) : 0;
}

/* Total cases */
$totalCases = 0;
if ($isGlobal) {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases");
} else {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases WHERE user_id = " . intval($user_id));
}
if ($res) {
    $row = $res->fetch_assoc();
    $totalCases = isset($row['total']) ? intval($row['total']) : 0;
} else {
    error_log("dashboard.php: totalCases query failed: " . $conn->error);
}
error_log("dashboard.php: totalCases=" . $totalCases);

/* Open cases */
$openCases = 0;
if ($isGlobal) {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases WHERE status = 'open'");
} else {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases WHERE user_id = " . intval($user_id) . " AND status = 'open'");
}
if ($res) {
    $row = $res->fetch_assoc();
    $openCases = isset($row['total']) ? intval($row['total']) : 0;
} else {
    error_log("dashboard.php: openCases query failed: " . $conn->error);
}
error_log("dashboard.php: openCases=" . $openCases);

/* Evidence items */
$evidenceCount = 0;
if ($isGlobal) {
    $res = $conn->query("SELECT COUNT(e.id) AS total FROM evidence e JOIN cases c ON e.case_id = c.id");
} else {
    $res = $conn->query("SELECT COUNT(e.id) AS total FROM evidence e JOIN cases c ON e.case_id = c.id WHERE c.user_id = " . intval($user_id));
}
if ($res) {
    $row = $res->fetch_assoc();
    $evidenceCount = isset($row['total']) ? intval($row['total']) : 0;
} else {
    error_log("dashboard.php: evidenceCount query failed: " . $conn->error);
}
error_log("dashboard.php: evidenceCount=" . $evidenceCount);

/* Pending tasks */
$pendingTasks = 0;
if ($isGlobal) {
    $res = $conn->query("SELECT COUNT(*) AS total FROM tasks WHERE status = 'pending'");
} else {
    $res = $conn->query("SELECT COUNT(*) AS total FROM tasks WHERE user_id = " . intval($user_id) . " AND status = 'pending'");
}
if ($res) {
    $row = $res->fetch_assoc();
    $pendingTasks = isset($row['total']) ? intval($row['total']) : 0;
} else {
    error_log("dashboard.php: pendingTasks query failed: " . $conn->error);
}
error_log("dashboard.php: pendingTasks=" . $pendingTasks);

/* Pending cases (cases with status 'pending') */
$pendingCases = 0;
if ($isGlobal) {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases WHERE status = 'pending'");
} else {
    $res = $conn->query("SELECT COUNT(*) AS total FROM cases WHERE user_id = " . intval($user_id) . " AND status = 'pending'");
}
if ($res) {
    $row = $res->fetch_assoc();
    $pendingCases = isset($row['total']) ? intval($row['total']) : 0;
} else {
    error_log("dashboard.php: pendingCases query failed: " . $conn->error);
}
error_log("dashboard.php: pendingCases=" . $pendingCases);

/* Response */
echo json_encode([
    "success" => true,
    "user_name" => $user['full_name'],
    "dashboard" => [
        "total_cases" => $totalCases,
        "open_cases" => $openCases,
        "evidence_items" => $evidenceCount,
        "pending_tasks" => $pendingTasks,
        "pending_cases" => $pendingCases
    ]
]);

$conn->close();
?>
