package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.entity.Review;
import com.cie.rental.mapper.ReviewMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 评价服务。
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;

    public Page<Review> page(long current, long size, Long carId) {
        return reviewMapper.selectReviewPage(new Page<>(current, size), carId);
    }

    public void save(Long userId, Review review) {
        if (review.getRating() == null || review.getRating() < 1 || review.getRating() > 5) {
            throw new BizException(400, "评分需在1-5之间");
        }
        review.setUserId(userId);
        reviewMapper.insert(review);
    }

    public void delete(Long id) {
        reviewMapper.deleteById(id);
    }

    public Double avgRating(Long carId) {
        Double avg = reviewMapper.selectObjs(new LambdaQueryWrapper<Review>()
                .eq(Review::getCarId, carId)
                .select(Review::getRating)).stream()
                .mapToInt(o -> ((Number) o).intValue())
                .average().orElse(0.0);
        return Math.round(avg * 10) / 10.0;
    }
}
