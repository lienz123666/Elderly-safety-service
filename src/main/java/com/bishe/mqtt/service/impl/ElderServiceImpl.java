package com.bishe.mqtt.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bishe.mqtt.domain.dto.ElderRegisterReq;
import com.bishe.mqtt.domain.entity.Elder;
import com.bishe.mqtt.mapper.ElderMapper;
import com.bishe.mqtt.service.ElderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * @Describe 老人服务实现
 * @CreateTime 2025-12-20
 * @Author Lez
 */
@Service
@RequiredArgsConstructor
public class ElderServiceImpl implements ElderService {

    private final ElderMapper elderMapper;

    @Override
    public Elder register(ElderRegisterReq req) {
        // 关键逻辑：bind_key 唯一绑定
        Elder exist = findByBindKey(req.getBindKey());
        if (exist != null) return exist;

        Elder e = new Elder();
        e.setName(req.getName());
        e.setAge(req.getAge());
        e.setGender(req.getGender());
        e.setBindKey(req.getBindKey());
        e.setCreatedAt(LocalDateTime.now());
        e.setUpdatedAt(LocalDateTime.now());
        elderMapper.insert(e);
        return e;
    }

    @Override
    public Elder findByBindKey(String bindKey) {
        return elderMapper.selectOne(new LambdaQueryWrapper<Elder>()
                .eq(Elder::getBindKey, bindKey)
                .last("limit 1"));
    }

    @Override
    public Elder findById(Long id) {
        return elderMapper.selectById(id);
    }
}
