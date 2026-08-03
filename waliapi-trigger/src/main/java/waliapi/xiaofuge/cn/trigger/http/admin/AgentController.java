package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.IAgentService;
import waliapi.xiaofuge.cn.api.dto.*;
import waliapi.xiaofuge.cn.api.response.Response;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

    private final IAgentService agentService;

    public AgentController(IAgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public Response<List<AgentConfigDTO>> list() {
        return Response.<List<AgentConfigDTO>>builder()
                .code("0000").info("成功")
                .data(agentService.listAgents())
                .build();
    }

    @GetMapping("/{id}")
    public Response<AgentConfigDTO> get(@PathVariable String id) {
        return Response.<AgentConfigDTO>builder()
                .code("0000").info("成功")
                .data(agentService.getAgent(id))
                .build();
    }

    @PostMapping
    public Response<AgentConfigDTO> create(@RequestBody AgentConfigDTO agent) {
        return Response.<AgentConfigDTO>builder()
                .code("0000").info("成功")
                .data(agentService.createAgent(agent))
                .build();
    }

    @PutMapping("/{id}")
    public Response<Boolean> update(@PathVariable String id, @RequestBody AgentConfigDTO agent) {
        agent.setId(id);
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(agentService.updateAgent(agent))
                .build();
    }

    @DeleteMapping("/{id}")
    public Response<Boolean> delete(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(agentService.deleteAgent(id))
                .build();
    }

    @PostMapping("/session")
    public Response<String> createSession(@RequestParam String agentId, @RequestParam String userId) {
        return Response.<String>builder()
                .code("0000").info("成功")
                .data(agentService.createSession(agentId, userId))
                .build();
    }

    @PostMapping("/{id}/chat")
    public Response<AgentChatResponseDTO> chat(@PathVariable String id, @RequestBody AgentChatRequestDTO request) {
        request.setAgentId(id);
        return Response.<AgentChatResponseDTO>builder()
                .code("0000").info("成功")
                .data(agentService.chat(request))
                .build();
    }
}
