package com.cie.rental.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.PageResult;
import com.cie.rental.common.Result;
import com.cie.rental.entity.Review;
import com.cie.rental.security.SecurityUtils;
import com.cie.rental.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/page")
    public Result<PageResult<Review>> page(@RequestParam(defaultValue = "1") long current,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) Long carId) {
        Page<Review> p = reviewService.page(current, size, carId);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/avg/{carId}")
    public Result<Double> avg(@PathVariable Long carId) {
        return Result.ok(reviewService.avgRating(carId));
    }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public Result<Void> save(@RequestBody Review review) {
        reviewService.save(SecurityUtils.currentUserId(), review);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        reviewService.delete(id);
        return Result.ok();
    }
}
