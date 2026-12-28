package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // ─── Derived Query Methods ────────────────────────────────────
    boolean existsByTitleIgnoreCaseAndOwner_DeveloperId(String title, Long ownerId);

    boolean existsByTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
            String title,
            Long ownerId,
            Long projectId
    );

    List<Project> findByOwner_DeveloperId(Long ownerId);

    // ─── Custom JPQL Queries ──────────────────────────────────────
    /**
     * Finds distinct projects associated with the given skill name (case-insensitive)
     * through the project's actual entity relationships:
     *   - owner -> skills -> name
     *   - members -> developer -> skills -> name
     */
    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN p.owner o " +
            "LEFT JOIN o.skills os " +
            "LEFT JOIN p.members m " +
            "LEFT JOIN m.developer md " +
            "LEFT JOIN md.skills mds " +
            "WHERE LOWER(os.name) = LOWER(:skillName) " +
            "OR LOWER(mds.name) = LOWER(:skillName)")
    List<Project> findProjectsBySkill(@Param("skillName") String skill);

    /**
     * Paginated skill-based project search across owner skills and member skills.
     */
    @Query(
            value = "SELECT DISTINCT p FROM Project p " +
                    "LEFT JOIN p.owner o " +
                    "LEFT JOIN o.skills os " +
                    "LEFT JOIN p.members m " +
                    "LEFT JOIN m.developer md " +
                    "LEFT JOIN md.skills mds " +
                    "WHERE LOWER(os.name) = LOWER(:skillName) " +
                    "OR LOWER(mds.name) = LOWER(:skillName)",
            countQuery = "SELECT COUNT(DISTINCT p) FROM Project p " +
                    "LEFT JOIN p.owner o " +
                    "LEFT JOIN o.skills os " +
                    "LEFT JOIN p.members m " +
                    "LEFT JOIN m.developer md " +
                    "LEFT JOIN md.skills mds " +
                    "WHERE LOWER(os.name) = LOWER(:skillName) " +
                    "OR LOWER(mds.name) = LOWER(:skillName)"
    )
    Page<Project> findProjectsBySkill(@Param("skillName") String skill, Pageable pageable);

    /**
     * Finds all distinct projects where the given developer is either the owner
     * or listed as a project member.
     */
    @Query("SELECT DISTINCT p FROM Project p " +
            "LEFT JOIN p.members m " +
            "WHERE p.owner.developerId = :developerId " +
            "OR m.developer.developerId = :developerId " +
            "ORDER BY p.projectId ASC")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}
