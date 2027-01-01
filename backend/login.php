<?php
header("Content-Type: application/json");
require "config.php";

/* Get JSON input */
$data = json_decode(file_get_contents("php://input"), true);

if (
    empty($data['email']) ||
    empty($data['password'])
) {
    echo json_encode([
        "success" => false,
        "message" => "Email and password are required"
    ]);
    exit;
}

$email = trim($data['email']);
$password = $data['password'];

/* Check user */
$stmt = $conn->prepare(
    "SELECT id, full_name, password FROM users WHERE email = ?"
);
$stmt->bind_param("s", $email);
$stmt->execute();
$result = $stmt->get_result();

if ($result->num_rows === 0) {
    echo json_encode([
        "success" => false,
        "message" => "Invalid email or password"
    ]);
    exit;
}

$user = $result->fetch_assoc();

/* Verify password */
if (!password_verify($password, $user['password'])) {
    echo json_encode([
        "success" => false,
        "message" => "Invalid email or password"
    ]);
    exit;
}

/* Success */
echo json_encode([
    "success" => true,
    "message" => "Login successful",
    "user" => [
        "id" => $user['id'],
        "full_name" => $user['full_name'],
        "email" => $email
    ]
]);

$stmt->close();
$conn->close();
?>
