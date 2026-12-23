package com.example.jpa.member;

import org.springframework.data.jpa.repository.JpaRepository;

// MemberRepository 를 쓰지 않는 이유 : memberRepository.getReferenceById 는 Member프록시를 준다
// Customer 의 형제라 Customer 로 캐스팅이 안 된다.
// 자식 타입 리포지토리는 Customer 프록시를 준다.
public interface CustomerRepository extends JpaRepository<Customer, Long> {






}
