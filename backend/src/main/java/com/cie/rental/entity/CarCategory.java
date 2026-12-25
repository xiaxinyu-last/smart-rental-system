package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 车辆分类。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("car_category")
public class CarCategory extends BaseEntity {

    private String name;

    private String description;

    private BigDecimal dailyPrice;
}
