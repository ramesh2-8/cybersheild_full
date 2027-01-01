<?php
header("Content-Type: application/json");

// Replace YOUR_NEWSAPI_KEY with your NewsAPI key
$apiKey = "403eebf57b774eb193ddd8a57fe92276";
$q = urlencode("cybersecurity OR cybercrime OR data breach OR ransomware");
$url = "https://newsapi.org/v2/everything?q=$q&language=en&sortBy=publishedAt&apiKey=$apiKey";

$response = @file_get_contents($url);
if ($response === false) {
    echo json_encode(["status" => "error", "message" => "Unable to fetch live alerts"]);
    exit;
}

echo $response;

?>
