<?php
$host = getenv("DB_HOST") ?: "localhost";
$db_name = getenv("DB_NAME") ?: "cybershield";
$username = getenv("DB_USER") ?: "root";
$password = getenv("DB_PASS") !== false ? getenv("DB_PASS") : "";

mysqli_report(MYSQLI_REPORT_OFF);

/* Database connection */
$conn = @new mysqli($host, $username, $password, $db_name);

/* Check connection */
if ($conn->connect_error) {
    die(json_encode([
        "success" => false,
        "message" => "Database connection failed"
    ]));
}

/* Set charset */
$conn->set_charset("utf8");

