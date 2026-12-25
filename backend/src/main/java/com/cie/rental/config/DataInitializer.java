package com.cie.rental.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.entity.SysUser;
import com.cie.rental.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 启动时确保默认账号存在且密码为 123456。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        ensureUser("admin", "系统管理员", "ADMIN");
        ensureUser("service", "客服小王", "SERVICE");
        ensureUser("user", "普通用户", "USER");
        log.info("默认账号初始化完成（密码 123456）");
    }

    private void ensureUser(String username, String nickname, String role) {
        SysUser exist = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        String encoded = passwordEncoder.encode("123456");
        if (exist == null) {
            SysUser u = new SysUser();
            u.setUsername(username);
            u.setPassword(encoded);
            u.setNickname(nickname);
            u.setRole(role);
            u.setStatus(1);
            u.setPhone("1380000000" + (username.length() % 10));
            userMapper.insert(u);
            log.info("创建默认用户: {}", username);
        } else if (!passwordEncoder.matches("123456", exist.getPassword())) {
            exist.setPassword(encoded);
            userMapper.updateById(exist);
            log.info("重置默认用户密码: {}", username);
        }
    }
}
