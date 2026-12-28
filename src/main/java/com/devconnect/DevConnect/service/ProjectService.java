package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;

import java.util.List;

public interface ProjectService {

    PageResponseDTO<ProjectResponseDTO> getAllProjects(
            int page,
            int size,
            String sort,
            String order
    );

    ProjectResponseDTO getProjectById(Long projectId);

    PageResponseDTO<ProjectResponseDTO> getProjectsBySkill(
            String skill,
            int page,
            int size,
            String sort,
            String order
    );

    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO);

    ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO);

    ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO);
}
