package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private DeveloperRepository developerRepository;

    @InjectMocks
    private ProjectServiceImpl projectService;

    private Developer owner;
    private Developer memberDev;
    private Project existingProject;

    @BeforeEach
    void setUp() {
        owner = new Developer();
        owner.setDeveloperId(1L);
        owner.setName("Owner Dev");
        owner.setEmail("owner@example.com");

        memberDev = new Developer();
        memberDev.setDeveloperId(2L);
        memberDev.setName("Member Dev");
        memberDev.setEmail("member@example.com");

        existingProject = new Project();
        existingProject.setProjectId(100L);
        existingProject.setTitle("DevConnect");
        existingProject.setDescription("Initial description");
        existingProject.setStatus(ProjectStatus.OPEN);
        existingProject.setOwner(owner);

        ProjectMember existingMember = new ProjectMember();
        existingMember.setId(50L);
        existingMember.setProject(existingProject);
        existingMember.setDeveloper(memberDev);
        existingMember.setMemberRole(MemberRole.CONTRIBUTOR);
        existingProject.setMembers(new ArrayList<>(List.of(existingMember)));
    }

    @Test
    void createProjectResolvesOwnerAndMembersAndDefaultsStatus() {
        CreateProjectRequestDTO req = new CreateProjectRequestDTO();
        req.setTitle("New Project");
        req.setDescription("Project desc");
        req.setOwnerId(1L);
        req.setMembers(List.of(new ProjectMemberRequestDTO(2L, null)));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(developerRepository.findById(2L)).thenReturn(Optional.of(memberDev));
        when(projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperId("New Project", 1L)).thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            p.setProjectId(101L);
            return p;
        });

        ProjectResponseDTO response = projectService.createProject(req);

        assertThat(response.getId()).isEqualTo(101L);
        assertThat(response.getStatus()).isEqualTo(ProjectStatus.OPEN);
        assertThat(response.getOwner().getId()).isEqualTo(1L);
        assertThat(response.getMembers()).hasSize(1);
        assertThat(response.getMembers().get(0).getMemberRole()).isEqualTo(MemberRole.CONTRIBUTOR);
    }

    @Test
    void createProjectRejectsDuplicateMemberDeveloperId() {
        CreateProjectRequestDTO req = new CreateProjectRequestDTO();
        req.setTitle("Conflict Project");
        req.setDescription("Desc");
        req.setOwnerId(1L);
        req.setMembers(List.of(
                new ProjectMemberRequestDTO(2L, MemberRole.CONTRIBUTOR),
                new ProjectMemberRequestDTO(2L, MemberRole.ADMIN)
        ));

        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperId("Conflict Project", 1L)).thenReturn(false);

        assertThatThrownBy(() -> projectService.createProject(req))
                .isInstanceOf(DuplicateResourceException.class);
        verify(projectRepository, never()).save(any());
    }

    @Test
    void replaceProjectUpdatesExistingMemberRoleInPlace() {
        ProjectMember originalRef = existingProject.getMembers().get(0);

        UpdateProjectRequestDTO req = new UpdateProjectRequestDTO();
        req.setTitle("DevConnect v2");
        req.setDescription("Updated description");
        req.setStatus(ProjectStatus.IN_PROGRESS);
        req.setOwnerId(1L);
        req.setMembers(List.of(new ProjectMemberRequestDTO(2L, MemberRole.MENTOR)));

        when(projectRepository.findById(100L)).thenReturn(Optional.of(existingProject));
        when(developerRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot("DevConnect v2", 1L, 100L))
                .thenReturn(false);
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.replaceProject(100L, req);

        assertThat(existingProject.getMembers().get(0)).isSameAs(originalRef);
        assertThat(response.getMembers().get(0).getMemberRole()).isEqualTo(MemberRole.MENTOR);
        assertThat(response.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
    }

    @Test
    void updateProjectPatchPreservesOmittedFieldsAndMembers() {
        PatchProjectRequestDTO req = new PatchProjectRequestDTO();
        req.setStatus(ProjectStatus.COMPLETED);

        when(projectRepository.findById(100L)).thenReturn(Optional.of(existingProject));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(100L, req);

        assertThat(response.getStatus()).isEqualTo(ProjectStatus.COMPLETED);
        assertThat(response.getTitle()).isEqualTo("DevConnect");
        assertThat(response.getDescription()).isEqualTo("Initial description");
        assertThat(response.getMembers()).hasSize(1);
    }

    @Test
    void updateProjectPatchClearsMembersWhenEmptyListProvided() {
        PatchProjectRequestDTO req = new PatchProjectRequestDTO();
        req.setMembers(List.of());

        when(projectRepository.findById(100L)).thenReturn(Optional.of(existingProject));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponseDTO response = projectService.updateProject(100L, req);

        assertThat(response.getMembers()).isEmpty();
    }

    @Test
    void getProjectsBySkillReturnsPagedResults() {
        when(projectRepository.findProjectsBySkill(eq("react"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingProject)));

        PageResponseDTO<ProjectResponseDTO> result =
                projectService.getProjectsBySkill("react", 0, 20, "title", "asc");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTitle()).isEqualTo("DevConnect");
    }

    @Test
    void getProjectByIdThrowsWhenMissing() {
        when(projectRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.getProjectById(404L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
