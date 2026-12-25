package com.cie.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.entity.Contract;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ContractMapper extends BaseMapper<Contract> {

    /**
     * 合同分页查询（联表带出订单号、承租方昵称、车辆名称）。
     * userId 为 null 时查询全部（管理员/客服），否则仅查询该用户的合同。
     */
    @Select("<script>"
            + "SELECT ct.*, o.order_no AS order_no, u.nickname AS nickname, c.name AS car_name "
            + "FROM contract ct "
            + "LEFT JOIN rental_order o ON ct.order_id = o.id "
            + "LEFT JOIN sys_user u ON ct.user_id = u.id "
            + "LEFT JOIN car c ON ct.car_id = c.id "
            + "WHERE ct.deleted = 0 "
            + "<if test='userId != null'> AND ct.user_id = #{userId} </if>"
            + "ORDER BY ct.id DESC"
            + "</script>")
    Page<Contract> selectContractPage(Page<Contract> page, @Param("userId") Long userId);
}
