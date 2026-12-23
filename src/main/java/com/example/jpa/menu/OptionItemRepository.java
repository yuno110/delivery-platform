package com.example.jpa.menu;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OptionItemRepository extends JpaRepository<OptionItem, Long> {

    // 고른 옵션들 + 옵션그룹. 그룹을 진짜 엔티티로 올려 두면 두 가지 SQL 이 사라진다
    //  1) OrderItemOption 생성자의 getOptionGroup().getName()
    //  2) 메뉴의 menuOptionGroups 를 읽을 때 같은 id 의 옵션그룹은 프록시 대신
    // 이 객체가 연결된다(5-3 에서 본 것)
    @Query(
              """                                                                   
              select o                                                             
              from OptionItem o                                                    
              join fetch o.optionGroup                                             
              where o.id in :ids                                                   
              """
    )
    List<OptionItem> findAllWithOptionGroupByIdIn(@Param("ids") Collection<Long> ids);



}
