package com.cie.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.entity.Car;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CarMapper extends BaseMapper<Car> {

    @Select("""
            <script>
            SELECT c.*, cc.name AS category_name, s.name AS store_name
            FROM car c
            LEFT JOIN car_category cc ON c.category_id = cc.id
            LEFT JOIN store s ON c.store_id = s.id
            WHERE c.deleted = 0
            <if test="keyword != null and keyword != ''">
                AND (c.name LIKE CONCAT('%', #{keyword}, '%') OR c.brand LIKE CONCAT('%', #{keyword}, '%') OR c.plate_no LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="categoryId != null">
                AND c.category_id = #{categoryId}
            </if>
            <if test="status != null and status != ''">
                AND c.status = #{status}
            </if>
            ORDER BY c.id DESC
            </script>
            """)
    Page<Car> selectCarPage(Page<Car> page,
                            @Param("keyword") String keyword,
                            @Param("categoryId") Long categoryId,
                            @Param("status") String status);
}
