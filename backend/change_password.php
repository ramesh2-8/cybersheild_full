<?php
header("Content-Type: application/json");
require "config.php";

$data = json_decode(file_get_contents("php://input"), true);

if (
    empty($data['user_id']) ||
    empty($data['current_password']) ||
    empty($data['new_password']) ||
    empty($data['confirm_password'])
) {
    echo json_encode([
        "success" => false,
        "message" => "All fields required"
    ]);
    exit;
}

$user_id = intval($data['user_id']);
$current_password = $data['current_password'];
$new_password = $data['new_password'];
$confirm_password = $data['confirm_password'];

if ($new_password !== $confirm_password) {
    echo json_encode([
        "success" => false,
        "message" => "Passwords do not match"
    ]);
    exit;
}

if (strlen($new_password) < 6) {
    echo json_encode([
        "success" => false,
        "message" => "Password must be at least 6 characters"
    ]);
    exit;
}

/* Fetch current password hash */
$stmt = $conn->prepare("SELECT password FROM users WHERE id = ?");
$stmt->bind_param("i", $user_id);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows === 0) {
    echo json_encode([
        "success" => false,
        "message" => "User not found"
    ]);
    exit;
}

$user = $result->fetch_assoc();

/* Verify old password */
if (!password_verify($current_password, $user['password'])) {
    echo json_encode([
        "success" => false,
        "message" => "Current password is incorrect"
    ]);
    exit;
}

/* Hash & update new password */
$new_hash = password_hash($new_password, PASSWORD_BCRYPT);

$update = $conn->prepare(
    "UPDATE users SET password = ? WHERE id = ?"
);
$update->bind_param("si", $new_hash, $user_id);

if ($update->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Password updated successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Password update failed"
    ]);
}

$conn->close();
?>
