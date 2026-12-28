package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.ProjectMember;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO for a ProjectMember returned inside ProjectResponseDTO.
 */
public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String developerName;
    private String developerEmail;
    private MemberRole memberRole;
    private LocalDateTime joinedAt;

    public ProjectMemberSummaryDTO() {
    }

    public static ProjectMemberSummaryDTO from(ProjectMember projectMember) {
        ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
        if (projectMember.getDeveloper() != null) {
            dto.developerId = projectMember.getDeveloper().getDeveloperId();
            dto.developerName = projectMember.getDeveloper().getName();
            dto.developerEmail = projectMember.getDeveloper().getEmail();
        }
        dto.memberRole = projectMember.getMemberRole();
        dto.joinedAt = projectMember.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public String getDeveloperEmail() {
        return developerEmail;
    }

    public MemberRole getMemberRole() {
        return memberRole;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
