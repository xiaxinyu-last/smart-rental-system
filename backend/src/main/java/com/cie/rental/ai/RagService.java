package com.cie.rental.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.entity.KbEntry;
import com.cie.rental.mapper.KbEntryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 检索增强生成（RAG）服务：从知识库检索相关条目。
 */
@Service
@RequiredArgsConstructor
public class RagService {

    private final KbEntryMapper kbEntryMapper;

    /**
     * 按关键词命中数评分，返回最相关的知识库条目。
     */
    public List<KbEntry> retrieve(String query, int topK) {
        List<KbEntry> all = kbEntryMapper.selectList(
                new LambdaQueryWrapper<KbEntry>().orderByAsc(KbEntry::getId));
        List<Scored> scored = new ArrayList<>();
        for (KbEntry kb : all) {
            int score = score(kb, query);
            if (score > 0) {
                scored.add(new Scored(kb, score));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed());
        return scored.stream().limit(topK).map(Scored::entry).toList();
    }

    private int score(KbEntry kb, String query) {
        int s = 0;
        String haystack = (kb.getQuestion() + " " + kb.getKeywords() + " " + kb.getCategory());
        // 问题关键词拆分
        String[] words = query.split("[\\s，。！？、,]+");
        for (String w : words) {
            if (w.length() >= 2 && haystack.contains(w)) {
                s += 2;
            }
        }
        if (kb.getKeywords() != null) {
            for (String kw : kb.getKeywords().split("[,，]")) {
                if (!kw.isBlank() && query.contains(kw.trim())) {
                    s += 3;
                }
            }
        }
        return s;
    }

    private record Scored(KbEntry entry, int score) {
    }
}
