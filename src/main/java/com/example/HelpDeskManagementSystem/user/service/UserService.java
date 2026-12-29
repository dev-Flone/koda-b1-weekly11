package com.example.HelpDeskManagementSystem.user.service;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.exceptions.BusinessRuleException;
import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.dto.AdminUserResponse;
import com.example.HelpDeskManagementSystem.user.dto.AdminUserDetailResponse;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final CurrentUserService currentUserService;
    private final SupportTeamMemberRepository supportTeamMemberRepository;

    public Page<AdminUserResponse> search(String search, Boolean active, String role, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String queryText = search == null || search.isBlank() ? null : search.trim().toLowerCase(Locale.ROOT);
        String roleCode = role == null || role.isBlank() ? null : role.trim().toUpperCase(Locale.ROOT);
        Specification<UserEntity> specification = (root, query, builder) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            if (queryText != null) {
                String pattern = "%" + queryText + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("fullName")), pattern),
                        builder.like(builder.lower(root.get("username")), pattern),
                        builder.like(builder.lower(root.get("employeeNumber")), pattern),
                        builder.like(builder.lower(root.get("email")), pattern)));
            }
            if (active != null) predicates.add(builder.equal(root.get("active"), active));
            if (roleCode != null) {
                var roleJoin = root.join("roles");
                predicates.add(builder.equal(builder.upper(roleJoin.get("code")), roleCode));
                query.distinct(true);
            }
            return builder.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        return userRepository.findAll(specification, PageRequest.of(safePage, safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))))
                .map(this::toAdminResponse);
    }

    public AdminUserDetailResponse findAdminUser(Long userId) {
        UserEntity user = findUser(userId);
        String supportTeamName = supportTeamMemberRepository
                .findFirstByUser_IdAndActiveTrueOrderByJoinedAtDesc(userId)
                .map(member -> member.getSupportTeam().getName())
                .orElse(null);
        return new AdminUserDetailResponse(
                user.getId(),
                user.getUsername(),
                user.getEmployeeNumber(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.isActive(),
                user.getRoles().stream().map(role -> role.getCode()).collect(Collectors.toCollection(TreeSet::new)),
                user.getCreatedAt(),
                supportTeamName);
    }

    @Transactional
    public void activate(Long userId) {
        findUser(userId).setActive(true);
        auditLogService.recordInTransaction(currentUserService.getCurrentActor(), "USER_ACTIVATED", "USER", String.valueOf(userId));
    }

    @Transactional
    public void deactivate(Long userId) {
        UserEntity user = findUser(userId);
        boolean administrator = user.getRoles().stream()
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role.getCode()));
        if (administrator && user.isActive() && userRepository.countActiveUserWithRole("ADMIN") <= 1) {
            throw new BusinessRuleException("The last active administrator cannot be deactivated");
        }
        user.setActive(false);
        auditLogService.recordInTransaction(currentUserService.getCurrentActor(), "USER_DEACTIVATED", "USER", String.valueOf(userId));
    }

    private UserEntity findUser(Long userId) {
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
    }

    private AdminUserResponse toAdminResponse(UserEntity user) {
        Set<String> roleCodes = user.getRoles().stream()
                .map(role -> role.getCode())
                .collect(Collectors.toCollection(TreeSet::new));
        return new AdminUserResponse(user.getId(), user.getUsername(), user.getEmployeeNumber(), user.getFullName(),
                user.getEmail(), user.getPhone(), user.isActive(), roleCodes, user.getCreatedAt());
    }
}
