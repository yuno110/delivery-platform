package com.example.jpa.member;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {

    // 이 고객의 주소인지까지 한 번에 확인한다.
    // 남의 주소 id 를 넣으면 빈 Optional
    // 메서드 이름 CustomerId -> customer.id 로 해석. FK 컬럼(customer_id)을 바로 비교해서 조인 없음
    Optional<CustomerAddress> findByIdAndCustomerId(Long id, Long customerId);

}

