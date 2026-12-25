package com.cie.rental.service;

import com.cie.rental.common.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 数据库备份服务（mysqldump 生成 .sql）。
 */
@Slf4j
@Service
public class BackupService {

    @Value("${rental.backup-dir}")
    private String backupDir;

    @Value("${rental.mysqldump-path}")
    private String mysqldumpPath;

    @Value("${rental.mysql-host:127.0.0.1}")
    private String mysqlHost;

    @Value("${rental.mysql-port:3306}")
    private int mysqlPort;

    @Value("${rental.mysql-database:rental_system}")
    private String mysqlDatabase;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    public Map<String, Object> backup() {
        try {
            Path dir = Path.of(backupDir);
            Files.createDirectories(dir);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String fileName = "rental_system_" + ts + ".sql";
            String fullPath = dir.resolve(fileName).toAbsolutePath().toString();

            List<String> cmd = new ArrayList<>();
            cmd.add(mysqldumpPath);
            cmd.add("--host=" + mysqlHost);
            cmd.add("--port=" + mysqlPort);
            cmd.add("--user=" + dbUsername);
            cmd.add("--password=" + dbPassword);
            cmd.add("--single-transaction");
            cmd.add("--no-tablespaces");
            cmd.add("--default-character-set=utf8mb4");
            cmd.add("--result-file=" + fullPath);
            cmd.add(mysqlDatabase);

            Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exit = process.waitFor();
            if (exit != 0) {
                log.error("mysqldump failed (exit={}): {}", exit, output);
                throw new BizException(500, "数据库备份失败: " + output.trim());
            }
            File f = new File(fullPath);
            return Map.of(
                    "fileName", fileName,
                    "path", fullPath.replace('\\', '/'),
                    "sizeBytes", f.exists() ? f.length() : 0,
                    "time", LocalDateTime.now().toString()
            );
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("数据库备份失败", e);
            throw new BizException(500, "数据库备份失败: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> list() {
        try {
            Path dir = Path.of(backupDir);
            if (!Files.exists(dir)) {
                return List.of();
            }
            try (var stream = Files.list(dir)) {
                return stream.filter(p -> p.toString().endsWith(".sql"))
                        .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                        .map(p -> {
                            try {
                                return Map.<String, Object>of(
                                        "fileName", p.getFileName().toString(),
                                        "sizeBytes", Files.size(p),
                                        "modified", Files.getLastModifiedTime(p).toString()
                                );
                            } catch (Exception e) {
                                return Map.<String, Object>of("fileName", p.getFileName().toString());
                            }
                        }).toList();
            }
        } catch (Exception e) {
            throw new BizException(500, "读取备份列表失败: " + e.getMessage());
        }
    }
}
