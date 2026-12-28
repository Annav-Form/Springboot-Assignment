package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;
    private static final int DEFAULT_PAGE = 0;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "projectId", "title", "status", "createdAt", "updatedAt"
    );

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<ProjectResponseDTO> getAllProjects(
            int page,
            int size,
            String sort,
            String order
    ) {
        Pageable pageable = buildPageable(page, size, sort, order);
        Page<Project> projectPage = projectRepository.findAll(pageable);
        Page<ProjectResponseDTO> responsePage = projectPage.map(ProjectResponseDTO::from);
        return PageResponseDTO.of(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = findProjectOrThrow(projectId);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<ProjectResponseDTO> getProjectsBySkill(
            String skill,
            int page,
            int size,
            String sort,
            String order
    ) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill query parameter must not be blank");
        }

        Pageable pageable = buildPageable(page, size, sort, order);
        Page<Project> projectPage = projectRepository.findProjectsBySkill(skill.trim(), pageable);
        Page<ProjectResponseDTO> responsePage = projectPage.map(ProjectResponseDTO::from);
        return PageResponseDTO.of(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "developerId", developerId);
        }

        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        String title = requestDTO.getTitle().trim();
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        if (projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperId(title, owner.getDeveloperId())) {
            throw new DuplicateResourceException("Project", "title for owner " + owner.getDeveloperId(), title);
        }

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);

        if (requestDTO.getMembers() != null && !requestDTO.getMembers().isEmpty()) {
            reconcileMembers(project, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);
        String title = requestDTO.getTitle().trim();
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        if (projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), projectId
        )) {
            throw new DuplicateResourceException("Project", "title for owner " + owner.getDeveloperId(), title);
        }

        // Preserve server-controlled fields (projectId, createdAt) and retained members' joinedAt.
        existing.setTitle(title);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);

        List<ProjectMemberRequestDTO> requestedMembers =
                requestDTO.getMembers() != null ? requestDTO.getMembers() : List.of();
        reconcileMembers(existing, requestedMembers);

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        String nextTitle = existing.getTitle();
        Long nextOwnerId = existing.getOwner().getDeveloperId();
        boolean identityChanged = false;

        if (requestDTO.getTitle() != null) {
            if (requestDTO.getTitle().isBlank()) {
                throw new IllegalArgumentException("Title must not be blank");
            }
            nextTitle = requestDTO.getTitle().trim();
            identityChanged = true;
        }

        if (requestDTO.getOwnerId() != null) {
            Developer nextOwner = findDeveloperOrThrow(requestDTO.getOwnerId());
            existing.setOwner(nextOwner);
            nextOwnerId = nextOwner.getDeveloperId();
            identityChanged = true;
        }

        if (identityChanged && projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                nextTitle, nextOwnerId, projectId
        )) {
            throw new DuplicateResourceException("Project", "title for owner " + nextOwnerId, nextTitle);
        }

        existing.setTitle(nextTitle);

        if (requestDTO.getDescription() != null) {
            if (requestDTO.getDescription().isBlank()) {
                throw new IllegalArgumentException("Description must not be blank");
            }
            existing.setDescription(requestDTO.getDescription().trim());
        }

        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }

        if (requestDTO.getMembers() != null) {
            reconcileMembers(existing, requestDTO.getMembers());
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    /**
     * Reconciles a project's member collection against the requested list in place:
     *   - Rejects duplicate developer IDs (409 Conflict).
     *   - Updates memberRole in place for retained members (preserving joinedAt and row ID).
     *   - Adds newly requested members after resolving Developer entities.
     *   - Removes omitted members (orphanRemoval deletes the row).
     */
    private void reconcileMembers(Project project, List<ProjectMemberRequestDTO> requestedMembers) {
        Map<Long, MemberRole> requestedRoleByDevId = new LinkedHashMap<>();
        for (ProjectMemberRequestDTO memberRequest : requestedMembers) {
            if (memberRequest == null || memberRequest.getDeveloperId() == null) {
                throw new IllegalArgumentException("Each project member must include a non-null developerId");
            }
            Long devId = memberRequest.getDeveloperId();
            if (requestedRoleByDevId.containsKey(devId)) {
                throw new DuplicateResourceException("ProjectMember", "developerId", devId);
            }
            MemberRole role = memberRequest.getMemberRole() != null
                    ? memberRequest.getMemberRole()
                    : MemberRole.CONTRIBUTOR;
            requestedRoleByDevId.put(devId, role);
        }

        Map<Long, ProjectMember> existingByDevId = new HashMap<>();
        for (ProjectMember member : project.getMembers()) {
            existingByDevId.put(member.getDeveloper().getDeveloperId(), member);
        }

        // Remove dropped members
        project.getMembers().removeIf(
                member -> !requestedRoleByDevId.containsKey(member.getDeveloper().getDeveloperId())
        );

        // Update existing members or add new ones
        for (Map.Entry<Long, MemberRole> entry : requestedRoleByDevId.entrySet()) {
            Long devId = entry.getKey();
            MemberRole role = entry.getValue();

            ProjectMember existingMember = existingByDevId.get(devId);
            if (existingMember != null) {
                existingMember.setMemberRole(role);
            } else {
                Developer developer = findDeveloperOrThrow(devId);
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(developer);
                newMember.setMemberRole(role);
                project.getMembers().add(newMember);
            }
        }
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "projectId", projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
    }

    private Pageable buildPageable(int page, int size, String sort, String order) {
        int safePage = Math.max(page, DEFAULT_PAGE);
        int safeSize = size;
        if (safeSize > MAX_SIZE) {
            safeSize = MAX_SIZE;
        }
        if (safeSize < 1) {
            safeSize = DEFAULT_SIZE;
        }

        String sortField = (sort != null && ALLOWED_SORT_FIELDS.contains(sort)) ? sort : "title";
        Sort.Direction direction = "desc".equalsIgnoreCase(order)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        return PageRequest.of(safePage, safeSize, Sort.by(direction, sortField));
    }
}
