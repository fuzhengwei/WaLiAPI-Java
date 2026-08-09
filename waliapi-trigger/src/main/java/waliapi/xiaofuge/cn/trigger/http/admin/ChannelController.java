package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.IChannelService;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.api.response.Response;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/channels")
public class ChannelController {

    private final IChannelService channelService;

    public ChannelController(IChannelService channelService) {
        this.channelService = channelService;
    }

    @GetMapping
    public Response<List<ChannelDTO>> list() {
        return Response.<List<ChannelDTO>>builder()
                .code("0000").info("成功")
                .data(channelService.listChannels())
                .build();
    }

    @GetMapping("/{id}")
    public Response<ChannelDTO> get(@PathVariable String id) {
        return Response.<ChannelDTO>builder()
                .code("0000").info("成功")
                .data(channelService.getChannel(id))
                .build();
    }

    @PostMapping
    public Response<ChannelDTO> create(@RequestBody ChannelDTO channel) {
        return Response.<ChannelDTO>builder()
                .code("0000").info("成功")
                .data(channelService.createChannel(channel))
                .build();
    }

    @PutMapping("/{id}")
    public Response<Boolean> update(@PathVariable String id, @RequestBody ChannelDTO channel) {
        channel.setId(id);
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(channelService.updateChannel(channel))
                .build();
    }

    @PatchMapping("/{id}/status")
    public Response<Boolean> toggleStatus(@PathVariable String id, @RequestParam Integer status) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(channelService.toggleChannelStatus(id, status))
                .build();
    }

    @DeleteMapping("/{id}")
    public Response<Boolean> delete(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(channelService.deleteChannel(id))
                .build();
    }

    @PostMapping("/{id}/test")
    public Response<TestChannelResultDTO> test(@PathVariable String id) {
        return Response.<TestChannelResultDTO>builder()
                .code("0000").info("成功")
                .data(channelService.testChannel(id))
                .build();
    }
}
