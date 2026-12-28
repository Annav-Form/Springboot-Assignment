package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeveloperServiceImplTest {

    @Mock
    private DeveloperRepository developerRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DeveloperServiceImpl developerService;

    private Skill javaSkill;
    private Skill springSkill;
    private Developer existingDeveloper;

    @BeforeEach
    void setUp() {
        javaSkill = new Skill("Java", "Backend");
        javaSkill.setSkillId(1L);
        springSkill = new Skill("Spring Boot", "Backend");
        springSkill.setSkillId(2L);

        existingDeveloper = new Developer();
        existingDeveloper.setDeveloperId(10L);
        existingDeveloper.setName("Alice Sharma");
        existingDeveloper.setEmail("alice@example.com");
        existingDeveloper.setPassword("$hashed");
        existingDeveloper.setPhoneNumber("+919876543210");
        existingDeveloper.setBio("Original bio");
        existingDeveloper.setCity("Bengaluru");
        existingDeveloper.setYearsOfExperience(4.0);
        existingDeveloper.setGithubInURL("https://github.com/alice");
        existingDeveloper.setLinkedInURL("https://linkedin.com/in/alice");
        existingDeveloper.setSkills(List.of(javaSkill));
    }

    @Test
    void addDeveloperHashesPasswordAndResolvesSkills() {
        CreateDeveloperRequestDTO req = new CreateDeveloperRequestDTO(
                "Alice Sharma", "alice@example.com", "StrongPass1@",
                "+919876543210", "Backend engineer", "Bengaluru",
                4.5, "https://github.com/alice", "https://linkedin.com/in/alice",
                List.of(1L, 2L, 1L)
        );

        when(developerRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(developerRepository.existsByPhoneNumber("+919876543210")).thenReturn(false);
        when(developerRepository.existsByGithubInURL("https://github.com/alice")).thenReturn(false);
        when(developerRepository.existsByLinkedInURL("https://linkedin.com/in/alice")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass1@")).thenReturn("$encoded");
        when(skillRepository.findAllById(anyCollection())).thenReturn(List.of(javaSkill, springSkill));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> {
            Developer d = inv.getArgument(0);
            d.setDeveloperId(10L);
            return d;
        });

        DeveloperResponseDTO response = developerService.addDeveloper(req);

        ArgumentCaptor<Developer> captor = ArgumentCaptor.forClass(Developer.class);
        verify(developerRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("$encoded");
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getSkills()).containsExactly("Java", "Spring Boot");
    }

    @Test
    void addDeveloperThrowsConflictOnDuplicateEmail() {
        CreateDeveloperRequestDTO req = new CreateDeveloperRequestDTO(
                "Alice", "alice@example.com", "StrongPass1@",
                "+919876543210", "Bio", null, 2.0, null, null, null
        );
        when(developerRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> developerService.addDeveloper(req))
                .isInstanceOf(DuplicateResourceException.class);
        verify(developerRepository, never()).save(any());
    }

    @Test
    void addDeveloperThrowsNotFoundOnUnknownSkillId() {
        CreateDeveloperRequestDTO req = new CreateDeveloperRequestDTO(
                "Alice", "alice@example.com", "StrongPass1@",
                "+919876543210", "Bio", null, 2.0, null, null, List.of(99L)
        );
        when(developerRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(developerRepository.existsByPhoneNumber("+919876543210")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$encoded");
        when(skillRepository.findAllById(anyCollection())).thenReturn(List.of());

        assertThatThrownBy(() -> developerService.addDeveloper(req))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceDeveloperReplacesFieldsAndPreservesPassword() {
        UpdateDeveloperRequestDTO req = new UpdateDeveloperRequestDTO();
        req.setName("Alice Updated");
        req.setEmail("alice.new@example.com");
        req.setPhoneNumber("+919876543210");
        req.setBio("Updated bio");
        req.setCity(null);
        req.setYearsOfExperience(6.0);
        req.setGithubUrl(null);
        req.setLinkedinUrl(null);
        req.setSkillIds(List.of(2L));

        when(developerRepository.findById(10L)).thenReturn(Optional.of(existingDeveloper));
        when(developerRepository.existsByEmailAndDeveloperIdNot("alice.new@example.com", 10L)).thenReturn(false);
        when(developerRepository.existsByPhoneNumberAndDeveloperIdNot("+919876543210", 10L)).thenReturn(false);
        when(skillRepository.findAllById(anyCollection())).thenReturn(List.of(springSkill));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.replaceDeveloper(10L, req);

        assertThat(existingDeveloper.getPassword()).isEqualTo("$hashed");
        assertThat(response.getName()).isEqualTo("Alice Updated");
        assertThat(response.getCity()).isNull();
        assertThat(response.getGithubUrl()).isNull();
        assertThat(response.getSkills()).containsExactly("Spring Boot");
    }

    @Test
    void updateDeveloperPatchPreservesOmittedAndNullFields() {
        PatchDeveloperRequestDTO req = new PatchDeveloperRequestDTO();
        req.setCity("Hyderabad");

        when(developerRepository.findById(10L)).thenReturn(Optional.of(existingDeveloper));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.updateDeveloper(10L, req);

        assertThat(response.getCity()).isEqualTo("Hyderabad");
        assertThat(response.getName()).isEqualTo("Alice Sharma");
        assertThat(response.getBio()).isEqualTo("Original bio");
        assertThat(response.getSkills()).containsExactly("Java");
        assertThat(response.getGithubUrl()).isEqualTo("https://github.com/alice");
    }

    @Test
    void updateDeveloperPatchClearsSkillsOnEmptyArray() {
        PatchDeveloperRequestDTO req = new PatchDeveloperRequestDTO();
        req.setSkillIds(List.of());

        when(developerRepository.findById(10L)).thenReturn(Optional.of(existingDeveloper));
        when(developerRepository.save(any(Developer.class))).thenAnswer(inv -> inv.getArgument(0));

        DeveloperResponseDTO response = developerService.updateDeveloper(10L, req);

        assertThat(response.getSkills()).isEmpty();
        assertThat(response.getName()).isEqualTo("Alice Sharma");
    }

    @Test
    void getDevelopersBySkillReturnsPaginatedDTOs() {
        when(developerRepository.findDevelopersBySkill(eq("java"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existingDeveloper)));

        PageResponseDTO<DeveloperResponseDTO> result =
                developerService.getDevelopersBySkill("java", 0, 10, "name", "ASC");

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.getContent().get(0).getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    void getDevelopersBySkillRejectsBlankSkill() {
        assertThatThrownBy(() -> developerService.getDevelopersBySkill("   ", 0, 10, "name", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getProjectsByDeveloperIdChecksDeveloperExistence() {
        when(developerRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> developerService.getProjectsByDeveloperId(999L))
                .isInstanceOf(ResourceNotFoundException.class);

        Project p = new Project();
        p.setProjectId(1L);
        p.setTitle("DevConnect");
        p.setDescription("API");
        p.setStatus(ProjectStatus.OPEN);
        p.setOwner(existingDeveloper);

        when(developerRepository.existsById(10L)).thenReturn(true);
        when(projectRepository.findProjectsByDeveloperId(10L)).thenReturn(List.of(p));

        List<ProjectResponseDTO> projects = developerService.getProjectsByDeveloperId(10L);
        assertThat(projects).hasSize(1);
        assertThat(projects.get(0).getOwner().getId()).isEqualTo(10L);
    }
}
