package com.example.jpa.order;

import com.example.jpa.common.Money;
import com.example.jpa.menu.OptionItem;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItemOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_option_order_item"))
    private OrderItem orderItem;

    // FK 없음: OptionItem 은 하드 삭제다. FK 가 있으면 한 번이라도 주문된 옵션은 영원히 못 지운다
    @Column(nullable = false)
    private Long optionItemId;

    @Column(length = 50, nullable = false)
    private String optionGroupName;     // 스냅샷: "맵기 선택"

    @Column(length = 50, nullable = false)
    private String optionItemName;      // 스냅샷: "아주 매운맛"

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "extra_price", nullable = false))
    private Money extraPrice;           // 스냅샷: 주문 시점 추가금

    private OrderItemOption(OrderItem orderItem, OptionItem optionItem) {
        this.orderItem = orderItem;
        this.optionItemId = optionItem.getId();
        this.optionGroupName = optionItem.getOptionGroup().getName();   // 그룹이 프록시면 여기서 초기화 SQL
        this.optionItemName = optionItem.getName();
        this.extraPrice = optionItem.getExtraPrice();
    }

    // OrderItem.create 에서만 부른다
    static OrderItemOption of(OrderItem orderItem, OptionItem optionItem) {
        return new OrderItemOption(orderItem, optionItem);
    }
}
