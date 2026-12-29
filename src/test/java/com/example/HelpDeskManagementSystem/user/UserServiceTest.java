package com.example.HelpDeskManagementSystem.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.HelpDeskManagementSystem.audit.service.AuditLogService;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.supportteam.entity.SupportTeamEntity;
import com.example.HelpDeskManagementSystem.supportteammember.entity.SupportTeamMemberEntity;
import com.example.HelpDeskManagementSystem.supportteammember.repository.SupportTeamMemberRepository;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;
import com.example.HelpDeskManagementSystem.user.repository.UserRepository;
import com.example.HelpDeskManagementSystem.user.security.CurrentUserService;
import com.example.HelpDeskManagementSystem.user.service.UserService;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private SupportTeamMemberRepository supportTeamMemberRepository;
    @InjectMocks
    private UserService userService;

    @Test
    void findAdminUserIncludesAccountAndActiveSupportTeamDetails() {
        RoleEntity role = new RoleEntity();
        role.setCode("AGENT");
        UserEntity user = new UserEntity();
        user.setId(12L);
        user.setUsername("bayu");
        user.setEmployeeNumber("EMP-103");
        user.setFullName("Bayu");
        user.setEmail("bayu@example.test");
        user.setActive(true);
        user.setRoles(Set.of(role));
        SupportTeamEntity team = new SupportTeamEntity();
        team.setName("IT Support");
        SupportTeamMemberEntity membership = new SupportTeamMemberEntity();
        membership.setSupportTeam(team);

        when(userRepository.findWithRolesById(12L)).thenReturn(Optional.of(user));
        when(supportTeamMemberRepository.findFirstByUser_IdAndActiveTrueOrderByJoinedAtDesc(12L))
                .thenReturn(Optional.of(membership));

        var result = userService.findAdminUser(12L);

        assertEquals(12L, result.id());
        assertEquals("Bayu", result.fullName());
        assertEquals("EMP-103", result.employeeNumber());
        assertEquals(Set.of("AGENT"), result.roles());
        assertEquals("IT Support", result.supportTeamName());
    }
}
