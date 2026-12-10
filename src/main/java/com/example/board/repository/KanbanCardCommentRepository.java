package com.example.board.repository;

import com.example.board.entity.KanbanCardComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KanbanCardCommentRepository extends JpaRepository<KanbanCardComment, Long> {

    /**
     * 카드 ID로 댓글 조회
     */
    List<KanbanCardComment> findByCard_IdOrderByCreatedAtAsc(Long cardId);

    /**
     * 카드 ID로 댓글 개수 조회
     */
    int countByCard_Id(Long cardId);

    /**
     * 댓글이 그 카드에 속할 때만 조회 (다른 카드의 댓글 id로 조작하는 것 방지)
     */
    Optional<KanbanCardComment> findByIdAndCard_Id(Long id, Long cardId);
}