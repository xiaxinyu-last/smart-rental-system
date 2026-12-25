package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 车辆评价。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("review")
public class Review extends BaseEntity {

    private Long userId;

    private Long carId;

    private Long orderId;

    private Integer rating;

    private String content;

    @TableField(exist = false)
    private String nickname;

    @TableField(exist = false)
    private String carName;
}
