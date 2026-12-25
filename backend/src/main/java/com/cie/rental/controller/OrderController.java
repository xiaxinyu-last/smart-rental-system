package com.cie.rental.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.common.PageResult;
import com.cie.rental.common.Result;
import com.cie.rental.dto.OrderCreateRequest;
import com.cie.rental.entity.RentalOrder;
import com.cie.rental.entity.SysUser;
import com.cie.rental.security.SecurityUtils;
import com.cie.rental.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @GetMapping("/page")
    public Result<PageResult<RentalOrder>> page(@RequestParam(defaultValue = "1") long current,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String status) {
        SysUser user = SecurityUtils.currentUser();
        Long userId = null;
        if ("USER".equals(user.getRole())) {
            userId = user.getId();
        }
        Page<RentalOrder> p = orderService.page(current, size, keyword, status, userId);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/{id}")
    public Result<RentalOrder> get(@PathVariable Long id) {
        SysUser user = SecurityUtils.currentUser();
        RentalOrder order = orderService.getById(id);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        if ("USER".equals(user.getRole()) && !order.getUserId().equals(user.getId())) {
            throw new BizException(403, "无权查看该订单");
        }
        return Result.ok(order);
    }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public Result<RentalOrder> create(@Valid @RequestBody OrderCreateRequest req) {
        return Result.ok(orderService.create(SecurityUtils.currentUserId(), req));
    }

    @PutMapping("/{id}/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    public Result<Void> updateStatus(@PathVariable Long id, @PathVariable String status) {
        orderService.updateStatus(id, status);
        return Result.ok();
    }

    @PutMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        SysUser user = SecurityUtils.currentUser();
        orderService.cancel(id, user.getId(), user.getRole());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        orderService.delete(id);
        return Result.ok();
    }
}
