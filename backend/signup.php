<?php
header("Content-Type: application/json");
require "config.php";

/* Read JSON input */
$data = json_decode(file_get_contents("php://input"), true);

/* Validate input */
if (
    empty($data['full_name']) ||
    empty($data['email']) ||
    empty($data['password'])
) {
    echo json_encode([
        "success" => false,
        "message" => "All fields are required"
    ]);
    exit;
}

$full_name = trim($data['full_name']);
$email = trim($data['email']);
$password = password_hash($data['password'], PASSWORD_DEFAULT);

/* Check if email exists */
$check = $conn->prepare("SELECT id FROM users WHERE email = ?");
$check->bind_param("s", $email);
$check->execute();
$check->store_result();

if ($check->num_rows > 0) {
    echo json_encode([
        "success" => false,
        "message" => "Email already registered"
    ]);
    exit;
}

/* Insert user */
$stmt = $conn->prepare(
    "INSERT INTO users (full_name, email, password) VALUES (?, ?, ?)"
);
$stmt->bind_param("sss", $full_name, $email, $password);

if ($stmt->execute()) {
    echo json_encode([
        "success" => true,
        "message" => "Account created successfully"
    ]);
} else {
    echo json_encode([
        "success" => false,
        "message" => "Signup failed"
    ]);
}

$stmt->close();
$conn->close();
?>
