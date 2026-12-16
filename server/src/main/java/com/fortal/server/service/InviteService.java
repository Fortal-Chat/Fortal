package com.fortal.server.service;

import com.fortal.server.dto.CommunityResponse;
import com.fortal.server.dto.InviteResponse;
import com.fortal.server.exception.AlreadyMemberException;
import com.fortal.server.exception.InviteNotFoundException;
import com.fortal.server.repository.CommunityRepository;
import com.fortal.server.repository.InviteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class InviteService {
    private static final String ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
                    "abcdefghijklmnopqrstuvwxyz" +
                    "0123456789";

    private static final int CODE_LENGTH = 8;
    private static final int MAX_ATTEMPTS = 5;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final InviteRepository inviteRepository;
    private final CommunityService communityService;
    private final CommunityRepository communityRepository;

    public InviteService(
            InviteRepository inviteRepository,
            CommunityService communityService,
            CommunityRepository communityRepository) {
        this.inviteRepository = inviteRepository;
        this.communityService = communityService;
        this.communityRepository = communityRepository;
    }

    @Transactional
    public InviteResponse create(
            UUID communityId,
            UUID userId
    ){
        CommunityResponse community = communityService.getById(communityId, userId);
        Instant expiresAt = Instant.now()
                .truncatedTo(ChronoUnit.MICROS)
                .plus(7, ChronoUnit.DAYS);

        for(int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String code = generateCode();

            boolean saved = inviteRepository.save(
                    code,
                    communityId,
                    userId,
                    expiresAt
            );
            if(saved) {
                return new InviteResponse(
                        code,
                        new InviteResponse.InviteCommunity(
                                community.id(),
                                community.name()
                        ),
                        expiresAt
                );
            }
        }
        throw new IllegalStateException(
                "Failed to generate unique invite code"
        );
    }

    @Transactional(readOnly = true)
    public InviteResponse getByCode(String code) {
        return inviteRepository.findActiveByCode(code)
                .orElseThrow(InviteNotFoundException::new);
    }

    @Transactional
    public CommunityResponse accept(
            String code,
            UUID userId
    ) {
        // Проверяем существование и срок действия
        InviteResponse invite = getByCode(code);

        UUID communityId = invite.community().id();

        boolean added = communityRepository.addMember(
                communityId,
                userId
        );

        if(!added) {
            throw new AlreadyMemberException();
        }

        return communityService.getById(
                communityId,
                userId
        );
    }

    private String generateCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);

        for(int i = 0; i < CODE_LENGTH; i++) {
            int index = RANDOM.nextInt(
                    ALPHABET.length()
            );
            builder.append(
                    ALPHABET.charAt(index)
            );
        }
        return builder.toString();
    }
}
