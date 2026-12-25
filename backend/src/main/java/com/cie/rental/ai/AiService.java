package com.cie.rental.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cie.rental.common.BizException;
import com.cie.rental.dto.ChatRequest;
import com.cie.rental.entity.*;
import com.cie.rental.mapper.*;
import com.cie.rental.security.SecurityUtils;
import com.cie.rental.service.ContractService;
import com.cie.rental.service.OrderService;
import com.cie.rental.dto.OrderCreateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 智能客服 AI 服务：意图识别 + RAG 检索 + 订单/合同生成。
 */
@Service
@RequiredArgsConstructor
public class AiService {

    /**
     * 闲聊/通用问题的大模型系统提示词（无知识库上下文时使用）。
     */
    private static final String CHITCHAT_SYSTEM =
            "你是智慧租车系统的智能客服，负责解答租车相关问题。"
            + "你可以帮助用户：推荐车型、查询价格、介绍所需证件和租车流程、下单租车、生成合同。"
            + "请用简洁友好的中文回答。如果用户想下单，引导他们说“租XX车X天”；"
            + "如果问题超出你的能力范围，建议用户转人工客服。";

    private final IntentClassifier classifier;
    private final RagService ragService;
    private final LlmClient llmClient;

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final CarMapper carMapper;
    private final KbEntryMapper kbEntryMapper;
    private final OrderService orderService;
    private final ContractService contractService;

    @Transactional
    public Map<String, Object> chat(Long userId, ChatRequest req) {
        ChatSession session = resolveSession(userId, req);
        // 保存用户消息
        saveMessage(session.getId(), "USER", "闲聊", req.getMessage());

        String intent = classifier.classify(req.getMessage());
        String reply = handleIntent(userId, session.getId(), intent, req.getMessage());

        saveMessage(session.getId(), "ASSISTANT", intent, reply);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("sessionId", session.getId());
        result.put("sessionNo", session.getSessionNo());
        result.put("intent", intent);
        result.put("reply", reply);
        return result;
    }

    /**
     * WebSocket 流式对话：知识问答/闲聊调用大模型流式输出（逐段回调），下单/合同等本地意图直接执行。
     */
    @Transactional
    public Map<String, Object> chatStream(Long userId, ChatRequest req,
                                           Consumer<String> onDelta,
                                           Consumer<Map<String, Object>> onMeta) {
        ChatSession session = resolveSession(userId, req);
        saveMessage(session.getId(), "USER", "闲聊", req.getMessage());
        String intent = classifier.classify(req.getMessage());
        if (onMeta != null) {
            Map<String, Object> meta = new java.util.HashMap<>();
            meta.put("sessionId", session.getId());
            meta.put("sessionNo", session.getSessionNo());
            meta.put("intent", intent);
            onMeta.accept(meta);
        }
        String reply = switch (intent) {
            case "下单", "生成合同" -> handleIntent(userId, session.getId(), intent, req.getMessage());
            case "车型推荐", "价格", "证件", "流程" -> handleKnowledgeStream(intent, req.getMessage(), session.getId(), onDelta);
            default -> handleChitchatStream(req.getMessage(), session.getId(), onDelta);
        };
        saveMessage(session.getId(), "ASSISTANT", intent, reply);

        Map<String, Object> result = new java.util.HashMap<>();
        result.put("sessionId", session.getId());
        result.put("sessionNo", session.getSessionNo());
        result.put("intent", intent);
        result.put("reply", reply);
        return result;
    }

    private String handleIntent(Long userId, Long sessionId, String intent, String message) {
        return switch (intent) {
            case "下单" -> handleOrder(userId, message);
            case "生成合同" -> handleContract(userId);
            case "车型推荐", "价格", "证件", "流程" -> handleKnowledge(intent, message, sessionId);
            default -> handleChitchat(message, sessionId);
        };
    }

    private String handleOrder(Long userId, String message) {
        String denied = nonUserDenied("下单");
        if (denied != null) {
            return denied;
        }
        Integer days = classifier.extractDays(message);
        Car car = matchCar(message);
        if (car == null) {
            return "好的，我可以帮您下单。请告诉我您想租哪款车以及租几天，例如：\u201c租本田CR-V 3天\u201d。目前可租车辆有："
                    + availableCarsSummary();
        }
        if (days == null || days < 1) {
            return "请问您要租用「" + car.getName() + "」几天呢？";
        }
        OrderCreateRequest req = new OrderCreateRequest();
        req.setCarId(car.getId());
        req.setStartDate(LocalDate.now());
        req.setEndDate(LocalDate.now().plusDays(days));
        RentalOrder order = orderService.create(userId, req);
        return "已为您生成订单 ✅\n订单号：" + order.getOrderNo()
                + "\n车辆：" + car.getName() + "（" + car.getPlateNo() + "）"
                + "\n租期：" + req.getStartDate() + " 至 " + req.getEndDate() + "（" + days + " 天）"
                + "\n租金总额：¥" + order.getTotalAmount()
                + "\n状态：待确认。您可在\u201c我的订单\u201d中查看，或对我说\u201c生成合同\u201d。";
    }

    private String handleContract(Long userId) {
        String denied = nonUserDenied("生成合同");
        if (denied != null) {
            return denied;
        }
        List<RentalOrder> orders = orderService.page(1, 20, null, null, userId).getRecords();
        RentalOrder latest = orders.stream()
                .filter(o -> !"待确认".equals(o.getStatus()) && !"已取消".equals(o.getStatus()))
                .findFirst().orElse(null);
        if (latest == null) {
            if (orders.stream().anyMatch(o -> "待确认".equals(o.getStatus()))) {
                return "您的订单正在等待客服确认，确认后即可生成合同。请稍后在\u201c我的订单\u201d中查看订单状态。";
            }
            return "您还没有可生成合同的订单，请先下单租车。";
        }
        Contract contract = contractService.generateFromOrder(latest.getId());
        return "已为您生成租车合同 ✅\n合同编号：" + contract.getContractNo()
                + "\n关联订单：" + latest.getOrderNo()
                + "\n签订时间：" + contract.getSignTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                + "\n您可在\u201c合同管理\u201d中查看完整内容。";
    }

    /**
     * 下单与生成合同仅面向普通用户（USER）；管理员 / 客服身份调用时返回提示语，否则返回 null。
     */
    private String nonUserDenied(String feature) {
        if ("USER".equals(SecurityUtils.currentRole())) {
            return null;
        }
        return "当前登录身份为管理员 / 客服，不能通过智能客服" + feature
                + "。下单与生成合同仅面向普通租车用户；客服可在\u201c订单管理\u201d中处理订单状态。";
    }

    private String handleKnowledge(String intent, String message, Long sessionId) {
        List<KbEntry> hits = ragService.retrieve(message, 2);
        String systemPrompt = hits.isEmpty() ? CHITCHAT_SYSTEM : buildKnowledgeSystem(hits);
        // 优先用大模型结合知识库与多轮上下文作答（若配置）
        String llm = llmClient.chat(systemPrompt, buildHistory(sessionId, 10));
        if (llm != null) {
            return llm;
        }
        // 降级：拼接知识库答案
        if (!hits.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (KbEntry h : hits) {
                sb.append(h.getAnswer()).append("\n");
            }
            return sb.toString().trim();
        }
        return fallbackAnswer(intent);
    }

    private String handleKnowledgeStream(String intent, String message, Long sessionId, Consumer<String> onDelta) {
        List<KbEntry> hits = ragService.retrieve(message, 2);
        String systemPrompt = hits.isEmpty() ? CHITCHAT_SYSTEM : buildKnowledgeSystem(hits);
        String llm = llmClient.streamChat(systemPrompt, buildHistory(sessionId, 10), onDelta);
        if (llm != null && !llm.isBlank()) {
            return llm;
        }
        if (!hits.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (KbEntry h : hits) {
                sb.append(h.getAnswer()).append("\n");
            }
            return sb.toString().trim();
        }
        return fallbackAnswer(intent);
    }

    private String buildKnowledgeSystem(List<KbEntry> hits) {
        StringBuilder context = new StringBuilder();
        for (KbEntry h : hits) {
            context.append("【").append(h.getCategory()).append("】").append(h.getAnswer()).append("\n");
        }
        return "你是智慧租车系统的智能客服。以下是与用户问题相关的知识库资料，请优先据此回答：\n"
                + context
                + "回答要求：\n"
                + "1. 涉及价格、押金、门店、证件、租车流程等本系统具体政策时，以知识库为准，不要编造数字；\n"
                + "2. 如果知识库内容不足以回答问题（如写文案、做行程规划、闲聊等），请用你的通用知识自然、友好地实时作答，并说明该部分为参考建议；\n"
                + "3. 使用中文，简洁清晰，可适当使用 Markdown。";
    }

    private String fallbackAnswer(String intent) {
        return switch (intent) {
            case "价格" -> "租金因车型而异：紧凑型约120-150元/天，SUV约260-400元/天，豪华车型600元/天以上，押金2000-8000元不等。";
            case "证件" -> "租车需提供本人有效身份证和驾驶证（C1及以上），部分车型还需信用卡用于押金预授权。";
            case "流程" -> "租车流程：在线选车下单 → 到店取车（出示证件）→ 缴纳押金 → 用车 → 按时还车 → 验车退押金。";
            case "车型推荐" -> "家庭出行推荐SUV，商务接待推荐豪华轿车或MPV，日常代步推荐紧凑型或新能源。";
            default -> "抱歉，我暂时无法回答这个问题，请换个问法，或转人工客服咨询。";
        };
    }

    private String handleChitchat(String message, Long sessionId) {
        String llm = llmClient.chat(CHITCHAT_SYSTEM, buildHistory(sessionId, 10));
        if (llm != null) {
            return llm;
        }
        return chitchatFallback(message);
    }

    private String handleChitchatStream(String message, Long sessionId, Consumer<String> onDelta) {
        String llm = llmClient.streamChat(CHITCHAT_SYSTEM, buildHistory(sessionId, 10), onDelta);
        if (llm != null && !llm.isBlank()) {
            return llm;
        }
        return chitchatFallback(message);
    }

    private String chitchatFallback(String message) {
        if (message.contains("你好") || message.contains("您好") || message.contains("hi") || message.contains("Hi")) {
            return "您好！我是智慧租车智能客服 🤖\n我可以为您：①推荐车型 ②解答价格/证件/流程问题 ③直接下单租车 ④生成合同。请告诉我您的需求～";
        }
        return "您是想咨询租车相关问题吗？可以问我：车型推荐、租金价格、所需证件、租车流程，或直接说\u201c租XX车X天\u201d下单。";
    }

    /**
     * 加载会话最近 N 条消息（含当前用户消息），转为大模型对话格式（按时间正序）。
     */
    private List<Map<String, String>> buildHistory(Long sessionId, int limit) {
        List<ChatMessage> all = messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByDesc(ChatMessage::getId));
        int n = Math.min(limit, all.size());
        List<ChatMessage> recent = new ArrayList<>(all.subList(0, n));
        Collections.reverse(recent);
        List<Map<String, String>> msgs = new ArrayList<>();
        for (ChatMessage m : recent) {
            msgs.add(Map.of("role", "USER".equals(m.getRole()) ? "user" : "assistant",
                    "content", m.getContent()));
        }
        return msgs;
    }

    private Car matchCar(String message) {
        List<Car> cars = carMapper.selectList(new LambdaQueryWrapper<Car>().eq(Car::getStatus, "可租"));
        for (Car c : cars) {
            if (c.getName() != null && message.contains(c.getName())) {
                return c;
            }
        }
        for (Car c : cars) {
            if (c.getBrand() != null && message.contains(c.getBrand())) {
                return c;
            }
        }
        return null;
    }

    private String availableCarsSummary() {
        List<Car> cars = carMapper.selectList(new LambdaQueryWrapper<Car>().eq(Car::getStatus, "可租"));
        if (cars.isEmpty()) {
            return "（暂无）";
        }
        StringBuilder sb = new StringBuilder();
        for (Car c : cars) {
            sb.append("\n· ").append(c.getName()).append("（").append(c.getDailyPrice()).append("元/天）");
        }
        return sb.toString();
    }

    private ChatSession resolveSession(Long userId, ChatRequest req) {
        ChatSession session = null;
        if (req.getSessionId() != null) {
            session = sessionMapper.selectById(req.getSessionId());
            if (session != null && !userId.equals(session.getUserId())) {
                throw new BizException(403, "无权访问该会话");
            }
        }
        if (session == null) {
            session = new ChatSession();
            session.setSessionNo("CS" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
            session.setUserId(userId);
            session.setTitle(req.getMessage().length() > 20 ? req.getMessage().substring(0, 20) : req.getMessage());
            session.setStatus("进行中");
            sessionMapper.insert(session);
        }
        return session;
    }

    private void saveMessage(Long sessionId, String role, String intent, String content) {
        ChatMessage msg = new ChatMessage();
        msg.setSessionId(sessionId);
        msg.setRole(role);
        msg.setIntent(intent);
        msg.setContent(content);
        messageMapper.insert(msg);
    }

    // ===== 会话与知识库管理 =====

    public List<ChatSession> sessions(Long userId) {
        return sessionMapper.selectList(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getId));
    }

    public List<ChatMessage> messages(Long sessionId, Long userId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new BizException(403, "无权查看该会话");
        }
        return messageMapper.selectList(new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, sessionId)
                .orderByAsc(ChatMessage::getId));
    }

    public List<KbEntry> kbList() {
        return kbEntryMapper.selectList(new LambdaQueryWrapper<KbEntry>().orderByAsc(KbEntry::getId));
    }

    public void kbSave(KbEntry entry) {
        if (entry.getQuestion() == null || entry.getQuestion().isBlank()
                || entry.getAnswer() == null || entry.getAnswer().isBlank()) {
            throw new BizException(400, "问题和答案不能为空");
        }
        kbEntryMapper.insert(entry);
    }

    public void kbUpdate(KbEntry entry) {
        if (entry.getId() == null) {
            throw new BizException(400, "缺少知识库条目ID");
        }
        kbEntryMapper.updateById(entry);
    }

    public void kbDelete(Long id) {
        kbEntryMapper.deleteById(id);
    }
}
