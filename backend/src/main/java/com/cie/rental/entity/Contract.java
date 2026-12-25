package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 租车合同。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("contract")
public class Contract extends BaseEntity {

    private String contractNo;

    private Long orderId;

    private Long userId;

    private Long carId;

    private String content;

    private String status;

    private LocalDateTime signTime;

    /** 展示字段：承租方昵称（联表查询带出）。 */
    @TableField(exist = false)
    private String nickname;

    /** 展示字段：车辆名称（联表查询带出）。 */
    @TableField(exist = false)
    private String carName;

    /** 展示字段：订单号（联表查询带出）。 */
    @TableField(exist = false)
    private String orderNo;
}
