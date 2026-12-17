package com.fortal.server.service;

import com.fortal.server.dto.MemberResponse;
import com.fortal.server.exception.NotFoundException;
import com.fortal.server.exception.OwnerCannotLeaveException;
import com.fortal.server.repository.CommunityMemberRepository;
import com.fortal.server.repository.CommunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CommunityMemberService {
    private final CommunityMemberRepository memberRepository;
    private final CommunityService communityService;
    private final CommunityRepository communityRepository;

    public CommunityMemberService(
            CommunityMemberRepository memberRepository,
            CommunityService communityService,
            CommunityRepository communityRepository
    ) {
        this.memberRepository = memberRepository;
        this.communityService = communityService;
        this.communityRepository = communityRepository;
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> list(
            UUID communityId,
            UUID userId
    ) {
        communityService.requireMember(
                communityId,
                userId
        );

        return memberRepository.findAllByCommunity(
                communityId
        );
    }

    @Transactional
    public void leave(
            UUID communityId,
            UUID userId
    ) {
        String role = communityRepository.findRole(
                communityId,
                userId
        ).orElseThrow(NotFoundException::new);

        if("owner".equals(role)){
            throw new OwnerCannotLeaveException();
        }

        int deleted = memberRepository.deleteMember(
                communityId,
                userId
        );

        if(deleted != 1){
            throw new NotFoundException();
        }
    }

    @Transactional
    public void remove(
            UUID communityId,
            UUID requesterId,
            UUID targetUserId
    ) {
        // Только владелец может исключать участников
        communityService.requireOwner(communityId, requesterId);

        // Проверяем состоит ли целевой пользователь в этом сообществе
        String targetRole = communityRepository.findRole(
                communityId,
                targetUserId
        ).orElseThrow(NotFoundException::new);

        if("owner".equals(targetRole)){
            throw new OwnerCannotLeaveException();
        }

        int deleted = memberRepository.deleteMember(
                communityId,
                targetUserId
        );

        if(deleted != 1) {
            throw new NotFoundException();
        }
    }
}
