package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    // ─── Derived Query Methods ────────────────────────────────────
    Optional<Developer> findByEmail(String email);

    List<Developer> findByEmailContaining(String domainName);

    Optional<Developer> findByPhoneNumber(String phoneNumber);

    Optional<Developer> findByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmailOrPhoneNumber(String email, String phoneNumber);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByGithubInURL(String githubInURL);

    boolean existsByLinkedInURL(String linkedInURL);

    boolean existsByEmailAndDeveloperIdNot(String email, Long developerId);

    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);

    boolean existsByGithubInURLAndDeveloperIdNot(String githubInURL, Long developerId);

    boolean existsByLinkedInURLAndDeveloperIdNot(String linkedInURL, Long developerId);

    // ─── Custom JPQL Queries ──────────────────────────────────────
    /**
     * Finds distinct developers having a skill matching the given name (case-insensitive).
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
            "WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skill);

    /**
     * Paginated skill-based developer search.
     * Uses JOIN (not JOIN FETCH) with a dedicated countQuery so Hibernate
     * paginates accurately and avoids duplicate developer rows.
     */
    @Query(
            value = "SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
                    "WHERE LOWER(s.name) = LOWER(:skillName)",
            countQuery = "SELECT COUNT(DISTINCT d) FROM Developer d JOIN d.skills s " +
                    "WHERE LOWER(s.name) = LOWER(:skillName)"
    )
    Page<Developer> findDevelopersBySkill(@Param("skillName") String skill, Pageable pageable);
}
