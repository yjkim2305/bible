package io.life.bible.controller;

import io.life.bible.application.dto.AdminUserDto;
import io.life.bible.application.dto.CreateInviteRequestDto;
import io.life.bible.application.dto.InviteDto;
import io.life.bible.application.dto.IssuedLinkDto;
import io.life.bible.application.dto.RoleChangeRequestDto;
import io.life.bible.application.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 관리자 전용(/api/admin/** hasRole ADMIN). */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/invites")
    public List<InviteDto> invites() {
        return adminService.invites();
    }

    @PostMapping("/invites")
    public ResponseEntity<IssuedLinkDto> createInvite(Authentication authentication,
                                                      @Valid @RequestBody CreateInviteRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createInvite((Long) authentication.getPrincipal(), dto));
    }

    @DeleteMapping("/invites/{id}")
    public ResponseEntity<Void> revokeInvite(@PathVariable Long id) {
        adminService.revokeInvite(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/users")
    public List<AdminUserDto> users() {
        return adminService.users();
    }

    @PutMapping("/users/{id}/role")
    public AdminUserDto changeRole(@PathVariable String id, @Valid @RequestBody RoleChangeRequestDto dto) {
        return adminService.changeRole(id, dto.role());
    }

    @PostMapping("/users/{id}/reset-link")
    public ResponseEntity<IssuedLinkDto> resetLink(Authentication authentication, @PathVariable String id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createResetLink((Long) authentication.getPrincipal(), id));
    }

    @PostMapping("/users/{id}/logout-all")
    public ResponseEntity<Void> logoutAll(@PathVariable String id) {
        adminService.revokeSessions(id);
        return ResponseEntity.noContent().build();
    }
}
