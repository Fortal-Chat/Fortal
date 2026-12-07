package com.fortal.server.service;

import com.fortal.server.dto.CommunityResponse;
import com.fortal.server.exception.ForbiddenException;
import com.fortal.server.exception.NotFoundException;
import com.fortal.server.repository.CommunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CommunityService {
    private final CommunityRepository communityRepository;

    public CommunityService(
            CommunityRepository communityRepository
    ) {
        this.communityRepository = communityRepository;
    }

    @Transactional
    public CommunityResponse create(
            UUID userId,
            String name
    ) {
        String normalizedName = normalizeName(name);

        UUID communityId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        communityRepository.saveCommunity(
                communityId,
                normalizedName,
                userId
        );

        communityRepository.saveOwner(
                communityId,
                userId
        );

        communityRepository.saveDefaultChannel(
                channelId,
                communityId
        );

        return communityRepository.findById(communityId)
                .orElseThrow(()-> new IllegalStateException(
                        "Created community not found"
                        ));
    }

    @Transactional(readOnly = true)
    public List<CommunityResponse> listForUser(UUID userId) {
        return communityRepository.findAllByMember(userId);
    }

    public void requireMember(
            UUID communityId,
            UUID userId
    ) {
        communityRepository.findRole(communityId, userId)
                .orElseThrow(NotFoundException::new);
    }

    public void requireOwner(
            UUID communityId,
            UUID userId
    ) {
        String role = communityRepository.findRole(communityId, userId)
                .orElseThrow(NotFoundException::new);
        if(!"owner".equals(role)){
            throw new ForbiddenException();
        }
    }

    @Transactional(readOnly = true)
    public CommunityResponse getById(
            UUID communityId,
            UUID userId
    ) {
        requireMember(communityId, userId);

        return communityRepository.findById(communityId)
                .orElseThrow(NotFoundException::new);
    }

    @Transactional
    public CommunityResponse rename(
            UUID communityId,
            UUID userId,
            String name
    ) {
        requireOwner(communityId, userId);

        String normalizedName = normalizeName(name);

        int updated = communityRepository.updateName(
                communityId,
                normalizedName
        );
        if(updated == 0) {
            throw new NotFoundException();
        }
        return communityRepository.findById(communityId)
                .orElseThrow(NotFoundException::new);
    }

    @Transactional
    public void delete(
            UUID communityId,
            UUID userId
    ) {
        requireOwner(communityId, userId);

        int deleted = communityRepository.deleteById(
                communityId
        );

        if(deleted == 0) {
            throw new NotFoundException();
        }
    }

    private String normalizeName(String name) {
        if (name == null) {
            throw new IllegalArgumentException(
                    "Community name is required"
            );
        }

        String normalizedName = name.trim();

        if (normalizedName.length() < 2 ||
                normalizedName.length() > 100) {
            throw new IllegalArgumentException(
                    "Community name must contain 2 to 100 characters"
            );
        }

        return normalizedName;
    }
}
