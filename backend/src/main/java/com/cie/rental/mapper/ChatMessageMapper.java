package com.cie.rental.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cie.rental.entity.ChatMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
}
