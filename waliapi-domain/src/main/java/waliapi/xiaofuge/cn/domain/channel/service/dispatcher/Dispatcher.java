package waliapi.xiaofuge.cn.domain.channel.service.dispatcher;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.channel.adapter.port.IChannelRepository;
import waliapi.xiaofuge.cn.domain.channel.service.IDispatcher;
import waliapi.xiaofuge.cn.domain.channel.model.entity.ChannelEntity;
import waliapi.xiaofuge.cn.domain.channel.model.valobj.DispatchResultVO;
import waliapi.xiaofuge.cn.types.exception.AppException;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
/**
 * @author xiaofuge bugstack.cn @小傅哥
 */

@Slf4j
@Component
public class Dispatcher implements IDispatcher {

    private final IChannelRepository channelRepository;

    public Dispatcher(IChannelRepository channelRepository) {
        this.channelRepository = channelRepository;
    }

    /**
     * Select a channel for the given model.
     * Algorithm: priority group (highest first) → weighted random within group.
     */
    public DispatchResultVO dispatch(String model) {
        List<ChannelEntity> channels = channelRepository.getEnabledChannels();
        if (channels == null || channels.isEmpty()) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "No enabled channels");
        }

        // Filter channels that support this model
        List<ChannelEntity> candidates = channels.stream()
                .filter(ch -> supportsModel(ch, model))
                .collect(Collectors.toList());

        if (candidates.isEmpty()) {
            throw new AppException(ResponseCode.UN_ERROR.getCode(),
                    "No channel supports model: " + model);
        }

        // Group by priority (descending)
        Map<Integer, List<ChannelEntity>> byPriority = candidates.stream()
                .collect(Collectors.groupingBy(
                        ch -> ch.getPriority() == null ? 0 : ch.getPriority(),
                        () -> new TreeMap<>(Collections.reverseOrder()),
                        Collectors.toList()));

        // Take highest priority group
        List<ChannelEntity> topGroup = byPriority.values().iterator().next();

        // Weighted random selection within the group
        ChannelEntity selected = weightedRandom(topGroup);

        // Resolve upstream model via model_mapping
        String upstreamModel = resolveModel(selected, model);

        log.info("Dispatched model={} to channel={} upstream={}", model, selected.getName(), upstreamModel);

        return DispatchResultVO.builder()
                .channel(selected)
                .upstreamModel(upstreamModel)
                .success(true)
                .build();
    }

    private boolean supportsModel(ChannelEntity channel, String model) {
        if (channel.getModels() == null || channel.getModels().isEmpty()) {
            return true; // empty list = supports all
        }
        // Check direct match
        if (channel.getModels().contains(model)) {
            return true;
        }
        // Check model_mapping keys
        if (channel.getModelMapping() != null) {
            return channel.getModelMapping().containsKey(model);
        }
        return false;
    }

    private String resolveModel(ChannelEntity channel, String model) {
        if (channel.getModelMapping() != null && channel.getModelMapping().containsKey(model)) {
            return channel.getModelMapping().get(model);
        }
        return model;
    }

    private ChannelEntity weightedRandom(List<ChannelEntity> channels) {
        int totalWeight = channels.stream()
                .mapToInt(ch -> ch.getWeight() == null ? 1 : Math.max(1, ch.getWeight()))
                .sum();

        int r = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (ChannelEntity ch : channels) {
            cumulative += Math.max(1, ch.getWeight() == null ? 1 : ch.getWeight());
            if (r < cumulative) {
                return ch;
            }
        }
        return channels.get(channels.size() - 1);
    }
}
