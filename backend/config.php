<?php
$host = "localhost";
$db_name = "cybershield";
$username = "root";
$password = "";

/* Database connection */
$conn = new mysqli($host, $username, $password, $db_name);

/* Check connection */
if ($conn->connect_error) {
    die(json_encode([
        "success" => false,
        "message" => "Database connection failed"
    ]));
}

/* Set charset */
$conn->set_charset("utf8");

