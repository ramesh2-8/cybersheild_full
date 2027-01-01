<?php
header("Content-Type: application/json");
require "config.php";

/* Read JSON input */
$data = json_decode(file_get_contents("php://input"), true);

/* Validate input */
if (
    empty($data['email']) ||
    empty($data['new_password'])
) {
    echo json_encode([
        "success" => false,
        "message" => "Email and new password are required"
    ]);
    exit;
}

$email = trim($data['email']);
$newPassword = password_hash($data['new_password'], PASSWORD_DEFAULT);

/* Check if email exists */
$check = $conn->prepare("SELECT id FROM users WHERE email = ?");
$check->bind_param("s", $email);
$check->execute();
$check->store_result();

if ($check->num_rows === 0) {
    echo json_encode([
        "success" => false,
        "message" => "Email not found"
    ]);
    exit;
}

/* Update password */
$update = $conn->prepare(
    "UPDATE users SET password = ? WHERE email = ?"
);
$update->bind_param("ss", $newPassword, $email);

if ($update->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Password reset successful"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Failed to reset password"
    ]);
}

$update->close();
$conn->close();
?>
