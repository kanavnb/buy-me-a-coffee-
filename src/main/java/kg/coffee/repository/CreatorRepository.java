package kg.coffee.repository;

import kg.coffee.entity.Creator;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreatorRepository extends JpaRepository<Creator, Long> {

    Optional<Creator> findByEmailIgnoreCase(String email);

    Optional<Creator> findBySlug(String slug);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsBySlug(String slug);

    List<Creator> findTop6ByOrderByCreatedAtDesc();
}
