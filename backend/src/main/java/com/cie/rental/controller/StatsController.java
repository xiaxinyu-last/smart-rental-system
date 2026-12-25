package com.cie.rental.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.common.Result;
import com.cie.rental.entity.*;
import com.cie.rental.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 首页统计。
 */
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final CarMapper carMapper;
    private final RentalOrderMapper orderMapper;
    private final SysUserMapper userMapper;
    private final ReviewMapper reviewMapper;
    private final KbEntryMapper kbEntryMapper;
    private final ChatSessionMapper sessionMapper;
    private final StoreMapper storeMapper;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("carCount", carMapper.selectCount(null));
        m.put("orderCount", orderMapper.selectCount(null));
        m.put("userCount", userMapper.selectCount(null));
        m.put("reviewCount", reviewMapper.selectCount(null));
        m.put("storeCount", storeMapper.selectCount(null));
        m.put("kbCount", kbEntryMapper.selectCount(null));
        m.put("sessionCount", sessionMapper.selectCount(null));

        // 订单状态分布
        Map<String, Long> orderStatus = new LinkedHashMap<>();
        for (String s : new String[]{"待确认", "已确认", "进行中", "已完成", "已取消"}) {
            orderStatus.put(s, orderMapper.selectCount(new LambdaQueryWrapper<RentalOrder>()
                    .eq(RentalOrder::getStatus, s)));
        }
        m.put("orderStatus", orderStatus);

        // 车辆状态分布
        Map<String, Long> carStatus = new LinkedHashMap<>();
        for (String s : new String[]{"可租", "维修中", "已下架"}) {
            carStatus.put(s, carMapper.selectCount(new LambdaQueryWrapper<Car>()
                    .eq(Car::getStatus, s)));
        }
        m.put("carStatus", carStatus);
        return Result.ok(m);
    }
}
