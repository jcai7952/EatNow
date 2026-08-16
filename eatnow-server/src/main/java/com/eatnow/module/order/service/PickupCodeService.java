package com.eatnow.module.order.service;

import com.eatnow.module.order.mapper.DailySeqMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** 当日取餐号：001、002…（在支付事务内调用，行锁串行化避免重号） */
@Service
@RequiredArgsConstructor
public class PickupCodeService {

    private final DailySeqMapper dailySeqMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public String next() {
        LocalDate today = LocalDate.now();
        dailySeqMapper.increment(today);
        Integer seq = dailySeqMapper.current(today);
        return String.format("%03d", seq == null ? 1 : seq);
    }
}
