package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request contract for partial update of a Project (PATCH /api/v1/projects/{id}).
 *
 * Null / omitted semantics:
 *   - Omitted fields and explicit null values leave the existing value unchanged.
 *   - For members: omitting or passing null leaves existing memberships unchanged;
 *     passing an empty array ([]) clears all memberships; passing a non-empty array
 *     reconciles memberships to match the provided list (preserving joinedAt for retained members).
 *   - Server-managed fields (id, createdAt, updatedAt) cannot be modified here.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private ProjectStatus status;

    private Long ownerId;

    @Valid
    private List<ProjectMemberRequestDTO> members;

    public PatchProjectRequestDTO() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}
