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
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;
    private static final int DEFAULT_PAGE = 0;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "developerId", "name", "email", "city", "yearsOfExperience", "createdAt", "updatedAt"
    );

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            SkillRepository skillRepository,
            ProjectRepository projectRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
        this.projectRepository = projectRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<DeveloperResponseDTO> getAllDevelopers(
            int page,
            int size,
            String sort,
            String order
    ) {
        Pageable pageable = buildPageable(page, size, sort, order);
        Page<Developer> developerPage = developerRepository.findAll(pageable);
        Page<DeveloperResponseDTO> responsePage = developerPage.map(DeveloperResponseDTO::from);
        return PageResponseDTO.of(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<DeveloperResponseDTO> getDevelopersBySkill(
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
        Page<Developer> developerPage = developerRepository.findDevelopersBySkill(skill.trim(), pageable);
        Page<DeveloperResponseDTO> responsePage = developerPage.map(DeveloperResponseDTO::from);
        return PageResponseDTO.of(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "developerId", developerId);
        }

        List<Project> projects = projectRepository.findProjectsByDeveloperId(developerId);
        return projects.stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String email = normalizeRequired(requestDTO.getEmail());
        String phoneNumber = normalizeRequired(requestDTO.getPhoneNumber());
        String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
        String linkedinUrl = normalizeOptional(requestDTO.getLinkedinUrl());

        if (developerRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Developer", "email", email);
        }
        if (developerRepository.existsByPhoneNumber(phoneNumber)) {
            throw new DuplicateResourceException("Developer", "phoneNumber", phoneNumber);
        }
        if (githubUrl != null && developerRepository.existsByGithubInURL(githubUrl)) {
            throw new DuplicateResourceException("Developer", "githubUrl", githubUrl);
        }
        if (linkedinUrl != null && developerRepository.existsByLinkedInURL(linkedinUrl)) {
            throw new DuplicateResourceException("Developer", "linkedinUrl", linkedinUrl);
        }

        Developer newDeveloper = new Developer();
        newDeveloper.setName(normalizeRequired(requestDTO.getName()));
        newDeveloper.setEmail(email);
        newDeveloper.setPassword(passwordEncoder.encode(requestDTO.getPassword()));
        newDeveloper.setPhoneNumber(phoneNumber);
        newDeveloper.setBio(normalizeRequired(requestDTO.getBio()));
        newDeveloper.setCity(normalizeOptional(requestDTO.getCity()));
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(githubUrl);
        newDeveloper.setLinkedInURL(linkedinUrl);

        if (requestDTO.getSkillIds() != null && !requestDTO.getSkillIds().isEmpty()) {
            newDeveloper.setSkills(resolveSkills(requestDTO.getSkillIds()));
        }

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String email = normalizeRequired(requestDTO.getEmail());
        String phoneNumber = normalizeRequired(requestDTO.getPhoneNumber());
        String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
        String linkedinUrl = normalizeOptional(requestDTO.getLinkedinUrl());

        if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
            throw new DuplicateResourceException("Developer", "email", email);
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
            throw new DuplicateResourceException("Developer", "phoneNumber", phoneNumber);
        }
        if (githubUrl != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(githubUrl, developerId)) {
            throw new DuplicateResourceException("Developer", "githubUrl", githubUrl);
        }
        if (linkedinUrl != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedinUrl, developerId)) {
            throw new DuplicateResourceException("Developer", "linkedinUrl", linkedinUrl);
        }

        // Preserve server-controlled fields (developerId, createdAt), password, and project relationships.
        existing.setName(normalizeRequired(requestDTO.getName()));
        existing.setEmail(email);
        existing.setPhoneNumber(phoneNumber);
        existing.setBio(normalizeRequired(requestDTO.getBio()));
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(githubUrl);
        existing.setLinkedInURL(linkedinUrl);

        List<Skill> updatedSkills = (requestDTO.getSkillIds() == null || requestDTO.getSkillIds().isEmpty())
                ? List.of()
                : resolveSkills(requestDTO.getSkillIds());
        existing.setSkills(updatedSkills);

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        // Omitted and explicit null fields leave existing values unchanged.
        if (requestDTO.getName() != null) {
            if (requestDTO.getName().isBlank()) {
                throw new IllegalArgumentException("Name must not be blank");
            }
            existing.setName(requestDTO.getName().trim());
        }

        if (requestDTO.getEmail() != null) {
            String email = requestDTO.getEmail().trim();
            if (email.isEmpty()) {
                throw new IllegalArgumentException("Email must not be blank");
            }
            if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
                throw new DuplicateResourceException("Developer", "email", email);
            }
            existing.setEmail(email);
        }

        if (requestDTO.getPhoneNumber() != null) {
            String phoneNumber = requestDTO.getPhoneNumber().trim();
            if (phoneNumber.isEmpty()) {
                throw new IllegalArgumentException("Phone number must not be blank");
            }
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, developerId)) {
                throw new DuplicateResourceException("Developer", "phoneNumber", phoneNumber);
            }
            existing.setPhoneNumber(phoneNumber);
        }

        if (requestDTO.getBio() != null) {
            if (requestDTO.getBio().isBlank()) {
                throw new IllegalArgumentException("Bio must not be blank");
            }
            existing.setBio(requestDTO.getBio().trim());
        }

        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }

        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }

        if (requestDTO.getGithubUrl() != null) {
            String githubUrl = normalizeOptional(requestDTO.getGithubUrl());
            if (githubUrl != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(githubUrl, developerId)) {
                throw new DuplicateResourceException("Developer", "githubUrl", githubUrl);
            }
            existing.setGithubInURL(githubUrl);
        }

        if (requestDTO.getLinkedinUrl() != null) {
            String linkedinUrl = normalizeOptional(requestDTO.getLinkedinUrl());
            if (linkedinUrl != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedinUrl, developerId)) {
                throw new DuplicateResourceException("Developer", "linkedinUrl", linkedinUrl);
            }
            existing.setLinkedInURL(linkedinUrl);
        }

        if (requestDTO.getSkillIds() != null) {
            List<Skill> updatedSkills = requestDTO.getSkillIds().isEmpty()
                    ? List.of()
                    : resolveSkills(requestDTO.getSkillIds());
            existing.setSkills(updatedSkills);
        }

        Developer savedDeveloper = developerRepository.save(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
    }

    private List<Skill> resolveSkills(List<Long> skillIds) {
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long skillId : skillIds) {
            if (skillId == null) {
                throw new IllegalArgumentException("Skill IDs must not contain null values");
            }
            uniqueIds.add(skillId);
        }

        List<Skill> foundSkills = skillRepository.findAllById(uniqueIds);
        Map<Long, Skill> skillMap = new HashMap<>();
        for (Skill skill : foundSkills) {
            skillMap.put(skill.getSkillId(), skill);
        }

        List<Skill> orderedSkills = new ArrayList<>();
        for (Long id : uniqueIds) {
            Skill skill = skillMap.get(id);
            if (skill == null) {
                throw new ResourceNotFoundException("Skill", "skillId", id);
            }
            orderedSkills.add(skill);
        }
        return orderedSkills;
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

        String sortField = (sort != null && ALLOWED_SORT_FIELDS.contains(sort)) ? sort : "name";
        Sort.Direction direction = "desc".equalsIgnoreCase(order)
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        return PageRequest.of(safePage, safeSize, Sort.by(direction, sortField));
    }

    private String normalizeRequired(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
