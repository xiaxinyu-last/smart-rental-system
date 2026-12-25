package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 车辆。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("car")
public class Car extends BaseEntity {

    private Long categoryId;

    private Long storeId;

    private String name;

    private String brand;

    private String plateNo;

    private Integer seats;

    private String gearbox;

    private String fuelType;

    private String color;

    private BigDecimal dailyPrice;

    private BigDecimal deposit;

    private String status;

    private String image;

    private String description;

    // 冗余展示字段（联表查询结果）
    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private String storeName;
}
