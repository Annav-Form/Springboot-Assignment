package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import jakarta.validation.constraints.NotNull;

/**
 * Represents a developer membership entry when creating or updating a Project.
 */
public class ProjectMemberRequestDTO {

    @NotNull(message = "Developer ID is required for each project member")
    private Long developerId;

    /**
     * Optional role for this member. Defaults to CONTRIBUTOR if omitted.
     */
    private MemberRole memberRole;

    public ProjectMemberRequestDTO() {
    }

    public ProjectMemberRequestDTO(Long developerId, MemberRole memberRole) {
        this.developerId = developerId;
        this.memberRole = memberRole;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public MemberRole getMemberRole() {
        return memberRole;
    }

    public void setMemberRole(MemberRole memberRole) {
        this.memberRole = memberRole;
    }
}
