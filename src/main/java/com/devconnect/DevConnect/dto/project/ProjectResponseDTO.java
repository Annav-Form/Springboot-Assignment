package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Response contract for single and list Project endpoints.
 * Related owner and members are represented as bounded summary DTOs rather than nested entity graphs.
 */
public class ProjectResponseDTO {

    private Long id;
    private String title;
    private String description;
    private ProjectStatus status;
    private DeveloperSummaryDTO owner;
    private List<ProjectMemberSummaryDTO> members;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ProjectResponseDTO() {
    }

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.id = project.getProjectId();
        response.title = project.getTitle();
        response.description = project.getDescription();
        response.status = project.getStatus();
        response.owner = DeveloperSummaryDTO.from(project.getOwner());

        if (project.getMembers() != null) {
            response.members = project.getMembers()
                    .stream()
                    .map(ProjectMemberSummaryDTO::from)
                    .sorted(Comparator.comparing(
                            ProjectMemberSummaryDTO::getDeveloperId,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ))
                    .collect(Collectors.toList());
        } else {
            response.members = List.of();
        }

        response.createdAt = project.getCreatedAt();
        response.updatedAt = project.getUpdatedAt();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public DeveloperSummaryDTO getOwner() {
        return owner;
    }

    public List<ProjectMemberSummaryDTO> getMembers() {
        return members;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
