package com.cie.rental.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.PageResult;
import com.cie.rental.common.Result;
import com.cie.rental.entity.Car;
import com.cie.rental.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/car")
@RequiredArgsConstructor
public class CarController {

    private final CarService carService;

    @GetMapping("/page")
    public Result<PageResult<Car>> page(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "10") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) Long categoryId,
                                        @RequestParam(required = false) String status) {
        Page<Car> p = carService.page(current, size, keyword, categoryId, status);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/list")
    public Result<List<Car>> list(@RequestParam(defaultValue = "false") boolean onlyAvailable) {
        return Result.ok(onlyAvailable ? carService.listAvailable() : carService.listAll());
    }

    @GetMapping("/{id}")
    public Result<Car> get(@PathVariable Long id) {
        return Result.ok(carService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> save(@RequestBody Car car) {
        carService.save(car);
        return Result.ok();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> update(@RequestBody Car car) {
        carService.update(car);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        carService.delete(id);
        return Result.ok();
    }
}
