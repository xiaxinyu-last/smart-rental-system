package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.entity.Car;
import com.cie.rental.mapper.CarMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

/**
 * 车辆服务（热点车辆列表/详情使用 Redis 缓存，写操作主动失效）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CarService {

    private static final String HOT_AVAILABLE_KEY = "rental:car:available";
    private static final String CAR_DETAIL_KEY_PREFIX = "rental:car:detail:";

    private final CarMapper carMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Value("${rental.hot-car-cache-ttl-seconds:300}")
    private long cacheTtlSeconds;

    public Page<Car> page(long current, long size, String keyword, Long categoryId, String status) {
        return carMapper.selectCarPage(new Page<>(current, size), keyword, categoryId, status);
    }

    /**
     * 热门可租车辆列表：先读 Redis，未命中则查询 MySQL 并回写缓存。
     */
    public List<Car> listAvailable() {
        try {
            String cached = redisTemplate.opsForValue().get(HOT_AVAILABLE_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, new TypeReference<List<Car>>() {});
            }
        } catch (Exception e) {
            log.warn("读取车辆列表缓存失败，降级查询数据库: {}", e.getMessage());
        }
        List<Car> cars = carMapper.selectList(new LambdaQueryWrapper<Car>()
                .eq(Car::getStatus, "可租")
                .orderByDesc(Car::getId));
        try {
            redisTemplate.opsForValue().set(HOT_AVAILABLE_KEY,
                    objectMapper.writeValueAsString(cars), Duration.ofSeconds(cacheTtlSeconds));
        } catch (Exception e) {
            log.warn("写入车辆列表缓存失败: {}", e.getMessage());
        }
        return cars;
    }

    public List<Car> listAll() {
        return carMapper.selectList(new LambdaQueryWrapper<Car>().orderByDesc(Car::getId));
    }

    public Car getById(Long id) {
        String detailKey = CAR_DETAIL_KEY_PREFIX + id;
        try {
            String cached = redisTemplate.opsForValue().get(detailKey);
            if (cached != null) {
                return objectMapper.readValue(cached, Car.class);
            }
        } catch (Exception e) {
            log.warn("读取车辆详情缓存失败，降级查询数据库: {}", e.getMessage());
        }
        Car car = carMapper.selectById(id);
        if (car == null) {
            throw new BizException(404, "车辆不存在");
        }
        try {
            redisTemplate.opsForValue().set(detailKey,
                    objectMapper.writeValueAsString(car), Duration.ofSeconds(cacheTtlSeconds));
        } catch (Exception e) {
            log.warn("写入车辆详情缓存失败: {}", e.getMessage());
        }
        return car;
    }

    public void save(Car car) {
        if (car.getStatus() == null) {
            car.setStatus("可租");
        }
        carMapper.insert(car);
        evictCarCache(car.getId());
    }

    public void update(Car car) {
        if (car.getId() == null) {
            throw new BizException(400, "缺少车辆ID");
        }
        carMapper.updateById(car);
        evictCarCache(car.getId());
    }

    public void delete(Long id) {
        carMapper.deleteById(id);
        evictCarCache(id);
    }

    /**
     * 车辆变更后清理热点列表与对应详情缓存，保证缓存一致性。
     */
    private void evictCarCache(Long id) {
        try {
            redisTemplate.delete(HOT_AVAILABLE_KEY);
            if (id != null) {
                redisTemplate.delete(CAR_DETAIL_KEY_PREFIX + id);
            }
        } catch (Exception e) {
            log.warn("清理车辆缓存失败: {}", e.getMessage());
        }
    }
}
