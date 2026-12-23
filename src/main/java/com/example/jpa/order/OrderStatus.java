package com.example.jpa.order;

// 주문 상태. 전이 규칙은 Order의 메서드 안에만 둔다
public enum OrderStatus {
    PAYMENT_WAITING, // 결제 대기 (주문 생성 직후)
    PENDING, // 접수 대기 (결제 완료, 점주가 아직 안봄)
    ACCEPTED, // 점주 수락
    COOKED, // 조리 완료 (픽업 대기)
    DELIVERING, // 배달 중
    DELIVERED, // 배달 완료
    REJECTED, // 점주 거절
    CANCELED // 취소 (고객 / 결제 실패)
}
