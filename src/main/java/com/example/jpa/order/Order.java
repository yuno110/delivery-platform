package com.example.jpa.order;

import com.example.jpa.common.Address;
import com.example.jpa.common.BaseTimeEntity;
import com.example.jpa.common.Money;
import com.example.jpa.member.Customer;
import com.example.jpa.store.Store;
import com.example.jpa.store.StoreOperationStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Getter
@Table(name = "orders") // order는 MySQL 예약어
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Customer 의 PK 컬럼이 member_id 라서 기본 FK 이름은 customer_member_id -> customer_id 로 지정(Store.owner 와 같은 이유)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_customer"))
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false, foreignKey = @ForeignKey(name = "fk_orders_store"))
    private Store store;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    // 주문 시점 배달 주소를 "복사"해 준다. 고객이 나중에 주소를 고치거나 지워도 이 주문은 그대로.
    // Address 는 불변 값 객체라 CustomerAddress 의 것을 그대로 넘겨도 안전하다(값이 컬럼에 복사될 뿐 공유되는 게 아니다
    @Embedded
    private Address deliveryAddress;

    @Column(length = 200)
    private String requestMemo;

    // Money 가 4개 → 전부 amount 컬럼이 되려 하니 이름을 각각 바꾼다. nullable = false 도 다시 적는다(Store 와 같은 이유)
    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "menu_amount", nullable = false))
    private Money menuAmount;       // 메뉴 합계

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "delivery_fee", nullable = false))
    private Money deliveryFee;      // 주문 시점 가게 배달비 복사

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "discount_amount", nullable = false))
    private Money discountAmount;   // 쿠폰 할인 (Step 4 전까지는 0)

    // 계산 값이지만 저장한다: 결제 금액 대조(Step 2), 정산(3단계). 나중에 배달비 정책이 바뀌어도 "그때 낸 돈"이 남는다
    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "pay_amount", nullable = false))
    private Money payAmount;

    // created_at 과 따로 둔다: 시드에서 과거 날짜 주문을 넣기 위해 (created_at 은 Auditing 이 지금 시각으로 덮는다)
    @Column(nullable = false)
    private LocalDateTime orderedAt;

    // 주문 항목은 주문에 완전히 딸린 것 → 저장 · 삭제를 함께
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    private Order(Customer customer, Store store, Address deliveryAddress, String requestMemo, LocalDateTime orderedAt) {
        this.customer = customer;
        this.store = store;
        this.deliveryAddress = deliveryAddress;
        this.requestMemo = StringUtils.trimToNull(requestMemo);
        this.orderedAt = orderedAt;
        this.status = OrderStatus.PAYMENT_WAITING;   // 주문은 결제 대기로 시작
        this.deliveryFee = store.getDeliveryFee();   // 주문 시점 값 복사
        this.discountAmount = Money.ZERO;
    }

    // 항목까지 다 만든 뒤에 주문을 만든다 → "항목 없는 주문", "금액이 덜 계산된 주문"이 잠깐이라도 존재하지 않는다
    public static Order create(
            Customer customer, Store store, Address deliveryAddress,
            String requestMemo, List<OrderItem> items, LocalDateTime orderedAt
    ) {
        if (customer == null || store == null) {
            throw new IllegalArgumentException("고객과 가게는 필수입니다.");
        }
        if (deliveryAddress == null) {
            throw new IllegalArgumentException("배달 주소는 필수입니다.");
        }
        if (orderedAt == null) {
            throw new IllegalArgumentException("주문 시각은 필수입니다.");
        }
        // "지금 영업시간 안인가"는 4단계(영업중 가게 쿼리)에서. 여기선 운영 상태만 본다
        if (store.getOperationStatus() != StoreOperationStatus.OPERATING) {
            throw new IllegalStateException("주문할 수 없는 가게입니다: " + store.getOperationStatus());
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("주문 항목이 없습니다.");
        }

        Order order = new Order(customer, store, deliveryAddress, requestMemo, orderedAt);
        for (OrderItem item : items) {
            item.assignOrder(order);   // 주인(FK) 쪽을 채운다. 안 하면 order_id = null 로 INSERT → NOT NULL 위반
            order.items.add(item);     // 컬렉션 쪽도 채운다. 안 하면 cascade 가 항목을 못 찾는다
        }

        order.menuAmount = items.stream()
                .map(OrderItem::getLineAmount)
                .reduce(Money.ZERO, Money::plus);
        if (order.menuAmount.isLessThan(store.getMinOrderAmount())) {
            throw new IllegalArgumentException("최소 주문 금액은 " + store.getMinOrderAmount() + " 입니다.");
        }
        order.payAmount = order.menuAmount.plus(order.deliveryFee).minus(order.discountAmount);
        return order;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }





}
