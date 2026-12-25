package com.cie.rental.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.dto.OrderCreateRequest;
import com.cie.rental.entity.Car;
import com.cie.rental.entity.RentalOrder;
import com.cie.rental.mapper.CarMapper;
import com.cie.rental.mapper.RentalOrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * 订单服务。
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private final RentalOrderMapper orderMapper;
    private final CarMapper carMapper;

    public Page<RentalOrder> page(long current, long size, String keyword, String status, Long userId) {
        return orderMapper.selectOrderPage(new Page<>(current, size), keyword, status, userId);
    }

    public RentalOrder getById(Long id) {
        return orderMapper.selectById(id);
    }

    public RentalOrder create(Long userId, OrderCreateRequest req) {
        Car car = carMapper.selectById(req.getCarId());
        if (car == null) {
            throw new BizException(404, "车辆不存在");
        }
        if (!"可租".equals(car.getStatus())) {
            throw new BizException(400, "该车辆当前不可租");
        }
        if (!req.getStartDate().isBefore(req.getEndDate())) {
            throw new BizException(400, "结束日期必须晚于开始日期");
        }
        if (req.getStartDate().isBefore(LocalDate.now())) {
            throw new BizException(400, "开始日期不能早于今天");
        }
        long days = ChronoUnit.DAYS.between(req.getStartDate(), req.getEndDate());
        if (days < 1) {
            throw new BizException(400, "租期至少为1天");
        }
        BigDecimal total = car.getDailyPrice().multiply(BigDecimal.valueOf(days));

        RentalOrder order = new RentalOrder();
        order.setOrderNo(generateOrderNo());
        order.setUserId(userId);
        order.setCarId(req.getCarId());
        order.setStartDate(req.getStartDate());
        order.setEndDate(req.getEndDate());
        order.setDays((int) days);
        order.setTotalAmount(total);
        order.setStatus("待确认");
        orderMapper.insert(order);
        return order;
    }

    public void updateStatus(Long id, String status) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        if ("已完成".equals(status)) {
            // 完成后释放车辆
            Car car = carMapper.selectById(order.getCarId());
            if (car != null && !"可租".equals(car.getStatus())) {
                car.setStatus("可租");
                carMapper.updateById(car);
            }
        }
        order.setStatus(status);
        orderMapper.updateById(order);
    }

    public void cancel(Long id, Long userId, String role) {
        RentalOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        if ("USER".equals(role) && !order.getUserId().equals(userId)) {
            throw new BizException(403, "只能取消自己的订单");
        }
        if (!"待确认".equals(order.getStatus()) && !"已确认".equals(order.getStatus())) {
            throw new BizException(400, "当前状态不可取消");
        }
        order.setStatus("已取消");
        orderMapper.updateById(order);
    }

    public void delete(Long id) {
        orderMapper.deleteById(id);
    }

    private String generateOrderNo() {
        return "RO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + (int) (Math.random() * 90 + 10);
    }
}
