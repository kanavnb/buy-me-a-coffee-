package kg.coffee.repository;

import kg.coffee.entity.Support;
import kg.coffee.entity.SupportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SupportRepository extends JpaRepository<Support, Long> {

    @EntityGraph(attributePaths = "creator")
    Optional<Support> findByCheckoutToken(String checkoutToken);

    /** Public feed: paid supports, private messages hidden. */
    List<Support> findTop20ByCreatorIdAndStatusOrderByPaidAtDesc(Long creatorId, SupportStatus status);

    Page<Support> findByCreatorIdAndStatus(Long creatorId, SupportStatus status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(s.amount), 0) FROM Support s WHERE s.creator.id = :creatorId AND s.status = 'PAID'")
    BigDecimal totalEarned(@Param("creatorId") Long creatorId);

    @Query("""
            SELECT COALESCE(SUM(s.amount), 0) FROM Support s
            WHERE s.creator.id = :creatorId AND s.status = 'PAID' AND s.paidAt >= :since
            """)
    BigDecimal earnedSince(@Param("creatorId") Long creatorId, @Param("since") Instant since);

    @Query("SELECT COALESCE(SUM(s.coffees), 0) FROM Support s WHERE s.creator.id = :creatorId AND s.status = 'PAID'")
    long totalCoffees(@Param("creatorId") Long creatorId);

    long countByCreatorIdAndStatus(Long creatorId, SupportStatus status);
}
