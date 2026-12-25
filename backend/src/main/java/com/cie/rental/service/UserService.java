package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.entity.SysUser;
import com.cie.rental.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 用户管理服务。
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public Page<SysUser> page(long current, long size, String keyword, String role) {
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            w.and(q -> q.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (StringUtils.hasText(role)) {
            w.eq(SysUser::getRole, role);
        }
        w.orderByDesc(SysUser::getId);
        return userMapper.selectPage(new Page<>(current, size), w);
    }

    public SysUser getById(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u != null) {
            u.setPassword(null);
        }
        return u;
    }

    public void save(SysUser user) {
        if (!StringUtils.hasText(user.getUsername()) || !StringUtils.hasText(user.getPassword())) {
            throw new BizException(400, "用户名和密码不能为空");
        }
        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, user.getUsername()));
        if (count != null && count > 0) {
            throw new BizException(400, "用户名已存在");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userMapper.insert(user);
    }

    public void update(SysUser user) {
        if (user.getId() == null) {
            throw new BizException(400, "缺少用户ID");
        }
        SysUser db = userMapper.selectById(user.getId());
        if (db == null) {
            throw new BizException(404, "用户不存在");
        }
        // 不修改密码时置空，避免覆盖
        if (StringUtils.hasText(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
        user.setUsername(null);
        userMapper.updateById(user);
    }

    public void delete(Long id) {
        userMapper.deleteById(id);
    }
}
