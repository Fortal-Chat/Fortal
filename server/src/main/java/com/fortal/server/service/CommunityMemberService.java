package com.fortal.server.service;

import com.fortal.server.dto.MemberResponse;
import com.fortal.server.repository.CommunityMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CommunityMemberService {
    private final CommunityMemberRepository memberRepository;
    private final CommunityService communityService;

    public CommunityMemberService(
            CommunityMemberRepository memberRepository,
            CommunityService communityService
    ) {
        this.memberRepository = memberRepository;
        this.communityService = communityService;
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
}
