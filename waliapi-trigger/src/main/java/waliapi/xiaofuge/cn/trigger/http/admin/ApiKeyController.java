package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.IChannelService;
import waliapi.xiaofuge.cn.api.dto.ApiKeyDTO;
import waliapi.xiaofuge.cn.api.response.Response;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/api-keys")
public class ApiKeyController {

    private final IChannelService channelService;

    public ApiKeyController(IChannelService channelService) {
        this.channelService = channelService;
    }

    @GetMapping
    public Response<List<ApiKeyDTO>> list() {
        return Response.<List<ApiKeyDTO>>builder()
                .code("0000").info("成功")
                .data(channelService.listApiKeys())
                .build();
    }

    @GetMapping("/{id}")
    public Response<ApiKeyDTO> get(@PathVariable String id) {
        return Response.<ApiKeyDTO>builder()
                .code("0000").info("成功")
                .data(channelService.getApiKey(id))
                .build();
    }

    @PostMapping
    public Response<ApiKeyDTO> create(@RequestBody ApiKeyDTO apiKey) {
        return Response.<ApiKeyDTO>builder()
                .code("0000").info("成功")
                .data(channelService.createApiKey(apiKey))
                .build();
    }

    @PutMapping
    public Response<Boolean> update(@RequestBody ApiKeyDTO apiKey) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(channelService.updateApiKey(apiKey))
                .build();
    }

    @DeleteMapping("/{id}")
    public Response<Boolean> delete(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(channelService.deleteApiKey(id))
                .build();
    }
}
