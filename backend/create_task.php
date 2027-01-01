<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (!isset($data['user_id'], $data['title'])) {
    echo json_encode([
        "success" => false,
        "message" => "Missing user_id or title"
    ]);
    exit;
}

$user_id = intval($data['user_id']);
$title = trim($data['title']);
$description = isset($data['description']) ? trim($data['description']) : null;
$priority = isset($data['priority']) ? trim($data['priority']) : null;
$due_date = isset($data['due_date']) ? trim($data['due_date']) : null;

// Detect which optional columns actually exist in the `tasks` table so we only insert into those.
$availableCols = [];
$resCols = $conn->query("SHOW COLUMNS FROM tasks");
if ($resCols) {
    while ($r = $resCols->fetch_assoc()) {
        $availableCols[] = $r['Field'];
    }
}

$cols = ['user_id', 'title'];
$values = ['?', '?'];
// user_id => integer, title => string
$bind_types = 'is';
$bind_values = [$user_id, $title];

if (in_array('description', $availableCols)) {
    $cols[] = 'description';
    $values[] = '?';
    $bind_types .= 's';
    $bind_values[] = $description;
}
if (in_array('priority', $availableCols)) {
    $cols[] = 'priority';
    $values[] = '?';
    $bind_types .= 's';
    $bind_values[] = $priority;
}
if (in_array('due_date', $availableCols)) {
    $cols[] = 'due_date';
    $values[] = '?';
    $bind_types .= 's';
    $bind_values[] = $due_date;
}

$query = "INSERT INTO tasks (" . implode(", ", $cols) . ") VALUES (" . implode(", ", $values) . ")";
$stmt = $conn->prepare($query);
// bind params dynamically
if ($stmt) {
    // Build params array with types first, then values. Need references for call_user_func_array.
    $params = array_merge([$bind_types], $bind_values);
    $refs = [];
    foreach ($params as $k => $v) {
        $refs[$k] = &$params[$k];
    }
    call_user_func_array([$stmt, 'bind_param'], $refs);
} else {
    // As a last fallback, try minimal insert (shouldn't usually be needed)
    $stmt = $conn->prepare("INSERT INTO tasks (user_id, title) VALUES (?, ?)");
    $stmt->bind_param("is", $user_id, $title);
}

if ($stmt->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Task created successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Task creation failed"
    ]);
}

$stmt->close();
$conn->close();
