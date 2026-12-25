package com.cie.rental.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库条目（AI 检索增强生成 RAG 的数据源）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("kb_entry")
public class KbEntry extends BaseEntity {

    private String category;

    private String question;

    private String answer;

    private String keywords;
}
