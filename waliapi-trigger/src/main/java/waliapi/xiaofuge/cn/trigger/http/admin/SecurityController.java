package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.ISecurityService;
import waliapi.xiaofuge.cn.api.dto.SecurityBuiltinRuleDTO;
import waliapi.xiaofuge.cn.api.dto.SecurityCustomRuleDTO;
import waliapi.xiaofuge.cn.api.dto.SecurityFindingDTO;
import waliapi.xiaofuge.cn.api.response.Response;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/security")
public class SecurityController {

    private final ISecurityService securityService;

    public SecurityController(ISecurityService securityService) {
        this.securityService = securityService;
    }

    // ==================== 内置规则 ====================

    @GetMapping("/rules/builtin")
    public Response<List<SecurityBuiltinRuleDTO>> listBuiltinRules() {
        return Response.<List<SecurityBuiltinRuleDTO>>builder()
                .code("0000").info("成功")
                .data(securityService.listBuiltinRules())
                .build();
    }

    @PutMapping("/rules/builtin/{id}")
    public Response<Boolean> updateBuiltinRule(@PathVariable String id,
                                                @RequestBody java.util.Map<String, Object> body) {
        Integer enabled = body.get("enabled") != null ? ((Number) body.get("enabled")).intValue() : null;
        String severity = (String) body.get("severity");
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(securityService.updateBuiltinRule(id, enabled, severity))
                .build();
    }

    // ==================== 自定义规则 ====================

    @GetMapping("/rules/custom")
    public Response<List<SecurityCustomRuleDTO>> listCustomRules() {
        return Response.<List<SecurityCustomRuleDTO>>builder()
                .code("0000").info("成功")
                .data(securityService.listCustomRules())
                .build();
    }

    @PostMapping("/rules/custom")
    public Response<SecurityCustomRuleDTO> createCustomRule(@RequestBody SecurityCustomRuleDTO rule) {
        return Response.<SecurityCustomRuleDTO>builder()
                .code("0000").info("成功")
                .data(securityService.createCustomRule(rule))
                .build();
    }

    @PutMapping("/rules/custom/{id}")
    public Response<Boolean> updateCustomRule(@PathVariable String id, @RequestBody SecurityCustomRuleDTO rule) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(securityService.updateCustomRule(id, rule))
                .build();
    }

    @DeleteMapping("/rules/custom/{id}")
    public Response<Boolean> deleteCustomRule(@PathVariable String id) {
        return Response.<Boolean>builder()
                .code("0000").info("成功")
                .data(securityService.deleteCustomRule(id))
                .build();
    }

    // ==================== 安全发现 ====================

    @GetMapping("/findings")
    public Response<List<SecurityFindingDTO>> listFindings(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Response.<List<SecurityFindingDTO>>builder()
                .code("0000").info("成功")
                .data(securityService.listFindings(page, size))
                .build();
    }

    @GetMapping("/findings/by-log/{logId}")
    public Response<List<SecurityFindingDTO>> getFindingsByLogId(@PathVariable String logId) {
        return Response.<List<SecurityFindingDTO>>builder()
                .code("0000").info("成功")
                .data(securityService.getFindingsByLogId(logId))
                .build();
    }
}
