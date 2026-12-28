package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;

import java.util.List;

public interface DeveloperService {

    PageResponseDTO<DeveloperResponseDTO> getAllDevelopers(
            int page,
            int size,
            String sort,
            String order
    );

    DeveloperResponseDTO getDeveloperByID(Long developerId);

    PageResponseDTO<DeveloperResponseDTO> getDevelopersBySkill(
            String skill,
            int page,
            int size,
            String sort,
            String order
    );

    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO);

    DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO);

    DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO);
}
