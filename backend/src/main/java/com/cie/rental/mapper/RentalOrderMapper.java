package com.cie.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.entity.RentalOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RentalOrderMapper extends BaseMapper<RentalOrder> {

    @Select("""
            <script>
            SELECT o.*, c.name AS car_name, u.username AS username, u.nickname AS nickname
            FROM rental_order o
            LEFT JOIN car c ON o.car_id = c.id
            LEFT JOIN sys_user u ON o.user_id = u.id
            WHERE o.deleted = 0
            <if test="keyword != null and keyword != ''">
                AND o.order_no LIKE CONCAT('%', #{keyword}, '%')
            </if>
            <if test="status != null and status != ''">
                AND o.status = #{status}
            </if>
            <if test="userId != null">
                AND o.user_id = #{userId}
            </if>
            ORDER BY o.id DESC
            </script>
            """)
    Page<RentalOrder> selectOrderPage(Page<RentalOrder> page,
                                      @Param("keyword") String keyword,
                                      @Param("status") String status,
                                      @Param("userId") Long userId);
}
