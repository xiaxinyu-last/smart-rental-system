package com.cie.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReviewMapper extends BaseMapper<Review> {

    @Select("""
            <script>
            SELECT r.*, u.nickname AS nickname, c.name AS car_name
            FROM review r
            LEFT JOIN sys_user u ON r.user_id = u.id
            LEFT JOIN car c ON r.car_id = c.id
            WHERE r.deleted = 0
            <if test="carId != null">
                AND r.car_id = #{carId}
            </if>
            ORDER BY r.id DESC
            </script>
            """)
    Page<Review> selectReviewPage(Page<Review> page, @Param("carId") Long carId);
}
