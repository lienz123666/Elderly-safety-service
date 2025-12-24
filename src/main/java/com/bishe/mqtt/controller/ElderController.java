package com.bishe.mqtt.controller;

import com.bishe.mqtt.common.Result; // 假设 Result 类在此包下
import com.bishe.mqtt.domain.dto.ElderRegisterReq;
import com.bishe.mqtt.domain.entity.Elder;
import com.bishe.mqtt.service.ElderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * @Describe 老人登记接口（绑定设备clientId）
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@RestController
@RequestMapping("/elder")
@RequiredArgsConstructor
public class ElderController {

    private final ElderService elderService;

    @PostMapping("/register")
    public Result<Elder> register(@RequestBody ElderRegisterReq req) {
        Elder elder = elderService.register(req);
        return Result.success(elder);
    }
    
    @GetMapping("/byBindKey")
    public Result<Elder> byBindKey(@RequestParam("bindKey") String bindKey) {
        return Result.success(elderService.findByBindKey(bindKey));
    }
    
}
