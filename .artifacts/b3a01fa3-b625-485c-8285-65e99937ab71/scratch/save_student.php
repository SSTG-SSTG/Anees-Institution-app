<?php
require 'db.php';
header('Content-Type: application/json');

$data = json_decode(file_get_contents("php://input"), true);

if (!$data) {
    echo json_encode(["status" => "error", "message" => "Invalid data"]);
    exit();
}

try {
    $stmt = $pdo->prepare("INSERT INTO students (name, student_class, school, parent_name, parent_phone, joining_date, gender, medium, board, group_name, admission_date, monthly_fee, is_fee_paid, last_paid_month) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");

    $stmt->execute([
        $data['name'] ?? '',
        $data['student_class'] ?? '',
        $data['school'] ?? '',
        $data['parent_name'] ?? '',
        $data['parent_phone'] ?? '',
        $data['joining_date'] ?? '',
        $data['gender'] ?? 'Male',
        $data['medium'] ?? 'English Medium',
        $data['board'] ?? 'SB',
        $data['group_name'] ?? 'None',
        $data['admission_date'] ?? '',
        $data['monthly_fee'] ?? 500.0,
        $data['is_fee_paid'] ?? 0,
        $data['last_paid_month'] ?? '2026-09'
    ]);

    echo json_encode(["status" => "success", "message" => "Student saved successfully"]);
} catch (Exception $e) {
    echo json_encode(["status" => "error", "message" => $e->getMessage()]);
}
?>
