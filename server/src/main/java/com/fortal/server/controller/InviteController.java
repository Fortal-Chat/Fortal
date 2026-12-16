package com.fortal.server.controller;

import com.fortal.server.dto.InviteResponse;
import com.fortal.server.service.InviteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/invites")
public class InviteController {
    private final InviteService inviteService;

    public InviteController(InviteService inviteService){
        this.inviteService = inviteService;
    }

    @GetMapping("/{code}")
    public ResponseEntity<InviteResponse> getByCode(
            @PathVariable String code
    ) {
        return ResponseEntity.ok(
                inviteService.getByCode(code)
        );
    }
}
