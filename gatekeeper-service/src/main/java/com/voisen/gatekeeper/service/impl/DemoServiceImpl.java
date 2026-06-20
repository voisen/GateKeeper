package com.voisen.gatekeeper.service.impl;

import com.voisen.gatekeeper.service.IDemoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 演示服务实现类。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DemoServiceImpl implements IDemoService {

    @Override
    public void testMethod() {
        log.info("call test method");
    }
}
