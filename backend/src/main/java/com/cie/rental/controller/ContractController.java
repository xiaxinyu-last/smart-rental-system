package com.cie.rental.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.PageResult;
import com.cie.rental.common.Result;
import com.cie.rental.entity.Contract;
import com.cie.rental.entity.SysUser;
import com.cie.rental.security.SecurityUtils;
import com.cie.rental.service.ContractService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contract")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    /**
     * 合同分页：普通用户仅能查看自己的合同；管理员 / 客服可查看全部。
     */
    @GetMapping("/page")
    public Result<PageResult<Contract>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size) {
        SysUser user = SecurityUtils.currentUser();
        Long userId = "USER".equals(user.getRole()) ? user.getId() : null;
        Page<Contract> p = contractService.page(current, size, userId);
        return Result.ok(PageResult.of(p));
    }

    /**
     * 普通用户为本人订单生成合同（合同须在订单经客服确认后生成）。
     */
    @PostMapping("/generate/{orderId}")
    @PreAuthorize("hasRole('USER')")
    public Result<Contract> generate(@PathVariable Long orderId) {
        return Result.ok(contractService.generateForUser(orderId, SecurityUtils.currentUserId()));
    }

    /**
     * 管理员 / 客服：按最新规范模板重新生成合同正文（用于修正历史合同）。
     */
    @PostMapping("/{id}/regenerate")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICE')")
    public Result<Contract> regenerate(@PathVariable Long id) {
        return Result.ok(contractService.regenerate(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        contractService.delete(id);
        return Result.ok();
    }
}
