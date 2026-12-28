package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Bounded summary representation of a Developer used inside related DTOs
 * (e.g. ProjectResponseDTO.owner) to avoid exposing full entity graphs.
 */
public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;
    private List<String> skills;

    public DeveloperSummaryDTO() {
    }

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        DeveloperSummaryDTO dto = new DeveloperSummaryDTO();
        dto.id = developer.getDeveloperId();
        dto.name = developer.getName();
        dto.email = developer.getEmail();
        if (developer.getSkills() != null) {
            dto.skills = developer.getSkills()
                    .stream()
                    .map(Skill::getName)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
        } else {
            dto.skills = List.of();
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public List<String> getSkills() {
        return skills;
    }
}
