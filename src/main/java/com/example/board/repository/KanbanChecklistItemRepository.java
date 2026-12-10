package com.example.board.repository;

import com.example.board.entity.KanbanChecklistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KanbanChecklistItemRepository extends JpaRepository<KanbanChecklistItem, Long> {

    List<KanbanChecklistItem> findByCard_IdOrderByPositionAsc(Long cardId);

    void deleteByCard_Id(Long cardId);

    // 항목이 그 카드에 속할 때만 조회 (다른 보드의 항목 id로 조작하는 것 방지)
    Optional<KanbanChecklistItem> findByIdAndCard_Id(Long id, Long cardId);
}