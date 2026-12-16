package com.fortal.server.service;

import com.fortal.server.dto.ChannelResponse;
import com.fortal.server.exception.NotFoundException;
import com.fortal.server.repository.ChannelRepository;
import com.fortal.server.repository.CommunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ChannelService {
    private final ChannelRepository channelRepository;
    private final CommunityService communityService;

    public ChannelService(
            ChannelRepository channelRepository,
            CommunityService communityService
    ){
        this.channelRepository = channelRepository;
        this.communityService = communityService;
    }

    @Transactional(readOnly = true)
    public List<ChannelResponse> list(
            UUID communityId,
            UUID userId
    ) {
        communityService.requireMember(communityId, userId);
        return channelRepository.findAllByCommunity(
                communityId
        );
    }


    @Transactional
    public ChannelResponse create(
            UUID communityId,
            UUID userId,
            String name
    ) {
        communityService.requireOwner(
                communityId,
                userId
        );

        if (!channelRepository.lockCommunity(communityId)) {
            throw new NotFoundException();
        }

        int position = channelRepository.nextPosition(
                communityId
        );

        UUID channelId = UUID.randomUUID();

        channelRepository.save(
                channelId,
                communityId,
                name,
                position
        );

        return channelRepository.findById(channelId)
                .orElseThrow(() -> new IllegalStateException(
                        "Created channel not found"
                ));
    }


    @Transactional
    public ChannelResponse rename(
            UUID channelId,
            UUID userId,
            String name
    ) {
        ChannelResponse channel = channelRepository
                .findById(channelId)
                .orElseThrow(NotFoundException::new);

        UUID communityId = channel.communityId();

        communityService.requireOwner(
                communityId,
                userId
        );

        if (!channelRepository.lockCommunity(communityId)) {
            throw new NotFoundException();
        }

        int updated = channelRepository.updateName(
                channelId,
                name
        );

        if (updated == 0) {
            throw new NotFoundException();
        }

        return channelRepository.findById(channelId)
                .orElseThrow(NotFoundException::new);
    }

    @Transactional
    public void delete(
            UUID channelId,
            UUID userId
    ) {
        ChannelResponse channel = channelRepository
                .findById(channelId)
                .orElseThrow(NotFoundException::new);

        UUID communityId = channel.communityId();

        communityService.requireOwner(
                communityId,
                userId
        );

        if (!channelRepository.lockCommunity(communityId)) {
            throw new NotFoundException();
        }

        int deleted = channelRepository.deleteById(channelId);

        if (deleted == 0) {
            throw new NotFoundException();
        }

        List<Integer> positions = channelRepository.findPositionsAfter(
                communityId,
                channel.position()
        );

        for (int position : positions) {
            int updated = channelRepository.decrementPosition(
                    communityId,
                    position
            );

            if (updated != 1) {
                throw new IllegalStateException(
                        "Failed to update channel positions"
                );
            }
        }
    }

}
