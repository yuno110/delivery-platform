package com.example.jpa.order;

import com.example.jpa.common.Money;
import com.example.jpa.menu.*;
import com.example.jpa.store.Store;
import jakarta.persistence.*;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Getter
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, foreignKey = @ForeignKey(name = "fk_order_item_order"))
    private Order order;

    // 연관관계가 아니라 그냥 값이다(FK 없음).
    // 1) Menu 는 @SoftDelete -> 그쪽으로 가는 to-one은 LAZY가 안 된다. 주문 조회마다 menu SELECT 가 따라온다.
    // 2) 주문에 필요한 메뉴 정보는 아래 스냅샷에 다 있다. id 는 "어떤 메뉴였는지" 추적용(통계, 재주문)
    @Column(nullable = false)
    private Long menuId;

    @Column(length = 100, nullable = false)
    private String menuName; // 스냅샷 : 메뉴 이름이 바뀌어도 주문 내역은 그때 이름

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "unit_price", nullable = false))
    private Money unitPrice; // 스냅샷 : 주문 시점 메뉴 가격

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "option_price", nullable = false))
    private Money optionPrice; // 고른 옵션 추가금 합 (1개 기준)

    private int quantity;

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(name = "line_amount", nullable = false))
    private Money lineAmount; // (unitPrice + optionPrice) * quantity

    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItemOption> options = new ArrayList<>();

    protected OrderItem() {
    }

    // 검증 + 스냅샷 복사를 한 곳에서. 만들어진 OrderItem 은 항상 "규칙을 통과한" 항목이다
    public static OrderItem create(Store store, Menu menu, int quantity, List<OptionItem> selectedOptions) {
        if (store == null || menu == null) {
            throw new IllegalArgumentException("가게와 메뉴는 필수입니다.");
        }
        if (selectedOptions == null) {
            throw new IllegalArgumentException("옵션 목록은 필수입니다. 없으면 빈 목록");
        }
        // getId() 는 프록시에서도 SQL 없음. menuGroup 은 프록시라 getStore() 에서 menu_group SELECT 가 나갈 수 있다
        if (!menu.getMenuGroup().getStore().getId().equals(store.getId())) {
            throw new IllegalArgumentException("이 가게의 메뉴가 아닙니다: " + menu.getId());
        }
        if (menu.getSaleStatus() != MenuSaleStatus.ON_SALE) {
            throw new IllegalStateException("주문할 수 없는 메뉴입니다: " + menu.getName() + " (" + menu.getSaleStatus() + ")");
        }
        if (quantity < 1) {
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
        }

        validateOptions(menu, selectedOptions);

        OrderItem item = new OrderItem();
        item.menuId = menu.getId();
        item.menuName = menu.getName();
        item.unitPrice = menu.getPrice();
        item.quantity = quantity;
        for (OptionItem option : selectedOptions) {
            item.options.add(OrderItemOption.of(item, option));
        }
        item.optionPrice = item.options.stream()
                .map(OrderItemOption::getExtraPrice)
                .reduce(Money.ZERO, Money::plus);
        item.lineAmount = item.unitPrice.plus(item.optionPrice).times(quantity);
        return item;
    }

    // 옵션 규칙 두 가지
    private static void validateOptions(Menu menu, List<OptionItem> selectedOptions) {
        // 이 메뉴에 연결된 옵션 그룹들 (메뉴마다 다르다: 라면엔 맵기 · 토핑, 김밥엔 없음)
        List<OptionGroup> groups = menu.getMenuOptionGroups().stream()
                .map(MenuOptionGroup::getOptionGroup)
                .toList();

        // 규칙 1: 고른 옵션이 전부 "이 메뉴의" 옵션 그룹 소속이고 판매중인가
        // 같은 가게의 다른 메뉴 옵션(피자 도우 선택)을 라면에 붙이는 요청을 막는다
        for (OptionItem option : selectedOptions) {
            Long groupId = option.getOptionGroup().getId();
            boolean belongs = groups.stream().anyMatch(g -> g.getId().equals(groupId));
            if (!belongs) {
                throw new IllegalArgumentException("이 메뉴에서 고를 수 없는 옵션입니다: " + option.getId());
            }
            if (option.getSaleStatus() != OptionSaleStatus.ON_SALE) {
                throw new IllegalStateException("품절된 옵션입니다: " + option.getName());
            }
        }

        // 규칙 2: 그룹마다 고른 개수가 min ~ max 안인가 (맵기 min 1 · max 1 → 꼭 하나만, 토핑 min 0 · max 2 → 없어도 되고 둘까지)
        for (OptionGroup group : groups) {
            long count = selectedOptions.stream()
                    .filter(o -> o.getOptionGroup().getId().equals(group.getId()))
                    .count();
            if (count < group.getMinSelect() || count > group.getMaxSelect()) {
                throw new IllegalArgumentException(
                        group.getName() + " 은(는) " + group.getMinSelect() + " ~ " + group.getMaxSelect() + "개 골라야 합니다. (고른 수: " + count + ")"
                );
            }
        }
    }

    // Order.create 에서만 부른다 (같은 패키지). public 이면 밖에서 항목을 다른 주문으로 옮길 수 있다
    void assignOrder(Order order) {
        this.order = order;
    }

    public List<OrderItemOption> getOptions() {
        return Collections.unmodifiableList(options);
    }


}