package com.sinz.iot.controller;

import com.sinz.iot.dto.ApiResult;
import com.sinz.iot.dto.CommandCreateRequest;
import com.sinz.iot.dto.CommandReportRequest;
import com.sinz.iot.service.CommandService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 设备命令下发接口。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/commands")
public class CommandController {

    private final CommandService commandService;

    /** 后台创建命令。 */
    @PostMapping
    public ApiResult<?> create(@RequestBody CommandCreateRequest request) {
        return ApiResult.ok(commandService.create(request));
    }

    /** 查询全部命令。 */
    @GetMapping
    public ApiResult<?> list() {
        return ApiResult.ok(commandService.list());
    }

    /** 设备拉取待执行命令。 */
    @GetMapping("/pending/{sn}")
    public ApiResult<?> pending(@PathVariable String sn) {
        return ApiResult.ok(commandService.pending(sn));
    }

    /** 标记命令已发送。 */
    @PostMapping("/{commandId}/sent")
    public ApiResult<?> sent(@PathVariable String commandId) {
        commandService.markSent(commandId);
        return ApiResult.ok(true);
    }

    /** 设备上报命令执行结果。 */
    @PostMapping("/report")
    public ApiResult<?> report(@RequestBody CommandReportRequest request) {
        return ApiResult.ok(commandService.report(request));
    }
}
