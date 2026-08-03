package waliapi.xiaofuge.cn.trigger.http.admin;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import waliapi.xiaofuge.cn.api.IDashboardService;
import waliapi.xiaofuge.cn.api.dto.DashboardStatsDTO;
import waliapi.xiaofuge.cn.api.dto.RequestLogDTO;
import waliapi.xiaofuge.cn.api.response.Response;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import java.util.List;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final IDashboardService dashboardService;

    public DashboardController(IDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public Response<DashboardStatsDTO> dashboard() {
        return Response.success(dashboardService.dashboard());
    }

    @GetMapping("/logs")
    public Response<List<RequestLogDTO>> logs(
            @RequestParam(required = false) String apiKeyId,
            @RequestParam(required = false) String channelId,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size,
            @RequestParam(required = false) Integer limit) {
        return Response.success(dashboardService.logs(apiKeyId, channelId, model, riskLevel,
                startTime, endTime, keyword, page, size, limit));
    }

    @GetMapping("/logs/{id}")
    public Response<RequestLogDTO> getLog(@PathVariable String id) {
        return Response.success(dashboardService.getLog(id));
    }

    @DeleteMapping("/logs/{id}")
    public Response<Boolean> deleteLog(@PathVariable String id) {
        return Response.success(dashboardService.deleteLog(id));
    }

    @DeleteMapping("/logs")
    public Response<Boolean> deleteAllLogs() {
        return Response.success(dashboardService.deleteAllLogs());
    }
}
