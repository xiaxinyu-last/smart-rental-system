package com.cie.rental.ai;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 基于规则的意图识别器（无外部依赖，保证离线可用）。
 * 按「具体意图优先、下单兜底」的顺序匹配，避免"租车"一词被误判为下单。
 */
@Component
public class IntentClassifier {

    /** 下单意图的正则：租 + 若干字 + 数字/中文数字 + 天/日，如"租本田CR-V 3天"、"租三天"。 */
    private static final Pattern ORDER_PATTERN =
            Pattern.compile("租.{0,12}[0-9一二三四五六七八九十两半]+[天日]");

    public String classify(String text) {
        if (text == null) {
            return "闲聊";
        }
        String t = text.trim();
        if (t.isEmpty()) {
            return "闲聊";
        }

        // 按优先级从具体到泛化依次匹配（后面的"下单"作为兜底）
        if (contains(t, "合同", "签约", "协议")) return "生成合同";
        if (contains(t, "证件", "身份证", "驾照", "驾驶证", "材料", "需要什么")) return "证件";
        if (contains(t, "价格", "多少钱", "租金", "费用", "押金", "日租", "优惠", "划算", "贵")) return "价格";
        if (contains(t, "流程", "怎么租", "如何租", "步骤", "取车", "还车", "异地")) return "流程";
        if (contains(t, "车型", "推荐", "适合", "哪款", "哪种车", "选什么", "家庭", "商务", "新能源")) return "车型推荐";
        if (contains(t, "下单", "预订", "预定", "预约", "我要车", "帮我订", "我要租", "帮我租", "租车", "租一辆", "租一台")) return "下单";
        if (ORDER_PATTERN.matcher(t).find()) return "下单";
        return "闲聊";
    }

    private boolean contains(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从文本提取租期天数，例如 "租三天"、"租3天"、"5天"。
     */
    public Integer extractDays(String text) {
        if (text == null) {
            return null;
        }
        var m = Pattern.compile("([一二三四五六七八九十百0-9]+)\\s*[天日]").matcher(text);
        if (m.find()) {
            String num = m.group(1);
            try {
                if (num.matches("\\d+")) {
                    return Integer.parseInt(num);
                }
                return chineseToInt(num);
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private Integer chineseToInt(String s) {
        return switch (s) {
            case "一" -> 1;
            case "二", "两" -> 2;
            case "三" -> 3;
            case "四" -> 4;
            case "五" -> 5;
            case "六" -> 6;
            case "七" -> 7;
            case "八" -> 8;
            case "九" -> 9;
            case "十" -> 10;
            case "半" -> 0;
            default -> null;
        };
    }
}
