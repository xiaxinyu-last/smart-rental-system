package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 租车订单。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rental_order")
public class RentalOrder extends BaseEntity {

    private String orderNo;

    private Long userId;

    private Long carId;

    private LocalDate startDate;

    private LocalDate endDate;

    private Integer days;

    private BigDecimal totalAmount;

    private String status;

    // 冗余展示字段（联表查询结果）
    @TableField(exist = false)
    private String carName;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String nickname;
}
