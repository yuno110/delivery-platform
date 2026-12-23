package com.example.jpa.store;

import com.example.jpa.store.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/stores")
public class StoreController {

    private final StoreService storeService;

    /**
     * 가게 목록 조회(가게 + 점주 + 메뉴그룹)
     * - 일반 : 지연 로딩
     */
    @GetMapping
    public List<StoreSummaryResponse> findStores() {
        return storeService.findStores();
    }

    /**
     * 가게 목록 조회(가게 + 점주 + 메뉴그룹)
     * - 패치 조인 : SQL 1번
     */
    @GetMapping("/fetch-join")
    public List<StoreSummaryResponse> findStoresWithFetchJoin() {
        return storeService.findStoresWithFetchJoin();
    }

    /**
     * 가게 목록 조회(가게 + 점주 + 메뉴그룹)
     * - 엔티티 그래프 : SQL 1번
     */
    @GetMapping("/entity-graph")
    public List<StoreSummaryResponse> findStoresWithEntityGraph() {
        return storeService.findStoresWithEntityGraph();
    }

    /**
     * 가게 메뉴판 조회 (가게 + 메뉴 목록 + 메뉴)
     * - 컬렉션 두 개(menuGroups, menus)를 동시에 페치 조인 -> 실패
     */
    @GetMapping("/{storeId}/menus/two-bags")
    public StoreMenuResponse findMenusWithTwoBags(@PathVariable Long storeId) {
        return storeService.findMenusWithTwoBags(storeId);
    }

    /**
     * 가게 메뉴판 조회 (가게 + 메뉴 목록 + 메뉴)
     * - 쿼리2개로 나눠서 조회
     *  1.가게 + 메뉴 그룹
     *  2.메뉴 그룹 + 메뉴
     */
    @GetMapping("/{storeId}/menus/split")
    public StoreMenuResponse findMenusWithSplitQuery(@PathVariable Long storeId) {
        return storeService.findMenusWithSplitQuery(storeId);
    }

    /**
     * 가게 메뉴판 조회 (가게 + 메뉴 목록 + 메뉴)
     * - 지연 로딩 + batch size
     */
    @GetMapping("/{storeId}/menus")
    public StoreMenuResponse findMenus(@PathVariable Long storeId) {
        return storeService.findMenus(storeId);
    }

    /**
     * 가게 상세 조회
     * - 지연 로딩 + batch size
     */
    @GetMapping("/{storeId}/detail")
    public StoreDetailResponse findStoreDetail(@PathVariable Long storeId) {
        return storeService.findStoreDetail(storeId);
    }

    /**
     * 가게 상세 조회
     * - 단계별 쿼리 분리
     *  1.가게 +메뉴그룹
     *  2.메뉴그룹 + 메뉴
     *  3.메뉴 + 메뉴옵션그룹 + 옵션그룹
     *  4.옵션그룹 + 옵션
     */
    @GetMapping("/{storeId}/detail/split")
    public StoreDetailResponse findStoreDetailWithSplitQuery(@PathVariable Long storeId) {
        return storeService.findStoreDetailWithSplitQuery(storeId);
    }

    /**
     * 가게별 메뉴 수 조회
     * - 자바로 세기(나쁜 예)
     */
    @GetMapping("/menu-counts/java")
    public List<StoreMenuCountResponse> findMenuCountsInJava() {
        return storeService.findMenuCountsInJava();
    }

    /**
     * 가게별 메뉴 수 조회
     * - DB로 세기(group by)
     */
    // minMenuCount 를 안 주면 0 → 모든 가게
    @GetMapping("/menu-counts")
    public List<StoreMenuCountResponse> findMenuCounts(@RequestParam(defaultValue = "0") long minMenuCount) {
        return storeService.findMenuCounts(minMenuCount);
    }

    /**
     * 메뉴 그룹별 가격 통계
     */
    @GetMapping("/{storeId}/menu-groups/price-stats")
    public List<MenuGroupPriceResponse> findPriceStats(@PathVariable Long storeId) {
        return storeService.findPriceStats(storeId);
    }

    /**
     * 한식(31) 하위 트리의 가게
     * - 조인
     */
    @GetMapping("/by-category/{categoryId}/join")
    public List<StoreSimpleResponse> findStoresInCategoryWithJoin(@PathVariable Long categoryId) {
        return storeService.findStoresInCategoryWithJoin(categoryId);
    }

    /**
     * 한식(31) 하위 트리의 가게
     * - exists
     */
    @GetMapping("/by-category/{categoryId}")
    public List<StoreSimpleResponse> findStoresInCategory(@PathVariable Long categoryId) {
        return storeService.findStoresInCategory(categoryId);
    }


}
