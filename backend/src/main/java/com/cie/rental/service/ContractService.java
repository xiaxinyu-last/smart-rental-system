package com.cie.rental.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cie.rental.common.BizException;
import com.cie.rental.entity.Car;
import com.cie.rental.entity.Contract;
import com.cie.rental.entity.RentalOrder;
import com.cie.rental.entity.Store;
import com.cie.rental.entity.SysUser;
import com.cie.rental.mapper.CarMapper;
import com.cie.rental.mapper.ContractMapper;
import com.cie.rental.mapper.RentalOrderMapper;
import com.cie.rental.mapper.StoreMapper;
import com.cie.rental.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 合同服务：合同分页（按角色过滤）、生成、重新生成、删除。
 */
@Service
@RequiredArgsConstructor
public class ContractService {

    private final ContractMapper contractMapper;
    private final RentalOrderMapper orderMapper;
    private final CarMapper carMapper;
    private final SysUserMapper userMapper;
    private final StoreMapper storeMapper;

    /**
     * 分页查询合同。userId 为空表示管理员 / 客服查看全部；非空时仅返回该用户的合同。
     */
    public Page<Contract> page(long current, long size, Long userId) {
        return contractMapper.selectContractPage(new Page<>(current, size), userId);
    }

    /**
     * 根据订单生成租车合同（幂等：同一订单已存在合同时直接返回）。
     */
    public Contract generateFromOrder(Long orderId) {
        RentalOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        Contract exist = contractMapper.selectOne(new LambdaQueryWrapper<Contract>()
                .eq(Contract::getOrderId, orderId));
        if (exist != null) {
            return exist;
        }
        if ("已取消".equals(order.getStatus())) {
            throw new BizException(400, "已取消的订单不能生成合同");
        }
        if ("待确认".equals(order.getStatus())) {
            throw new BizException(400, "订单尚未经客服确认，确认后才能生成合同");
        }
        Car car = carMapper.selectById(order.getCarId());
        SysUser user = userMapper.selectById(order.getUserId());
        if (car == null || user == null) {
            throw new BizException(404, "订单关联的车辆或用户不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        Contract contract = new Contract();
        contract.setContractNo("HT" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")));
        contract.setOrderId(order.getId());
        contract.setUserId(order.getUserId());
        contract.setCarId(order.getCarId());
        contract.setStatus("已生成");
        contract.setSignTime(now);
        contract.setContent(buildContent(contract.getContractNo(), order, car, user, now));
        contractMapper.insert(contract);
        return contract;
    }

    /**
     * 普通用户仅为自己的订单生成合同。
     */
    public Contract generateForUser(Long orderId, Long userId) {
        RentalOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        if (!order.getUserId().equals(userId)) {
            throw new BizException(403, "只能为自己的订单生成合同");
        }
        return generateFromOrder(orderId);
    }

    /**
     * 按最新规范模板重新生成已有合同的正文（管理员 / 客服修正历史合同时使用）。
     */
    public Contract regenerate(Long contractId) {
        Contract contract = contractMapper.selectById(contractId);
        if (contract == null) {
            throw new BizException(404, "合同不存在");
        }
        RentalOrder order = orderMapper.selectById(contract.getOrderId());
        Car car = carMapper.selectById(contract.getCarId());
        SysUser user = userMapper.selectById(contract.getUserId());
        if (order == null || car == null || user == null) {
            throw new BizException(404, "合同关联的数据不完整");
        }
        LocalDateTime signTime = contract.getSignTime() == null ? LocalDateTime.now() : contract.getSignTime();
        contract.setContent(buildContent(contract.getContractNo(), order, car, user, signTime));
        contractMapper.updateById(contract);
        return contract;
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String buildContent(String contractNo, RentalOrder order, Car car, SysUser user, LocalDateTime signTime) {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter tf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        Store store = car.getStoreId() == null ? null : storeMapper.selectById(car.getStoreId());
        String storeLine = store == null
                ? "智慧租车有限公司门店（以取车通知为准）"
                : store.getName() + "（" + store.getAddress()
                + (store.getPhone() == null || store.getPhone().isBlank() ? "" : "，电话：" + store.getPhone()) + "）";
        BigDecimal dailyPrice = car.getDailyPrice() == null ? BigDecimal.ZERO : car.getDailyPrice();
        BigDecimal deposit = car.getDeposit() == null ? BigDecimal.ZERO : car.getDeposit();
        BigDecimal total = order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount();
        BigDecimal payable = total.add(deposit);

        StringBuilder sb = new StringBuilder();
        sb.append("智慧租车 · 汽车租赁合同（电子版）\n\n");
        sb.append("合同编号：").append(contractNo).append("\n");
        sb.append("订单编号：").append(order.getOrderNo()).append("\n");
        sb.append("签订日期：").append(signTime.format(tf)).append("\n\n");
        sb.append("出租方（甲方）：智慧租车有限公司\n");
        sb.append("承租方（乙方）：").append(user.getNickname()).append("\n");
        sb.append("联系电话：").append(user.getPhone() == null || user.getPhone().isBlank() ? "—" : user.getPhone()).append("\n");
        sb.append("证件信息：取车时以乙方本人有效身份证、机动车驾驶证原件为准。\n\n");
        sb.append("根据《中华人民共和国民法典》及相关法律法规，甲乙双方在平等、自愿、公平、诚实信用的基础上，就乙方承租甲方车辆事宜协商一致，订立本合同，共同遵守。\n\n");

        sb.append("第一条 租赁车辆\n");
        sb.append("1.1 车辆品牌及型号：").append(car.getBrand()).append(" ").append(car.getName()).append("\n");
        sb.append("1.2 车牌号码：").append(car.getPlateNo()).append("\n");
        sb.append("1.3 车辆颜色：").append(car.getColor() == null ? "—" : car.getColor())
                .append("；核定座位：").append(car.getSeats() == null ? "—" : car.getSeats() + "座")
                .append("；变速箱类型：").append(car.getGearbox() == null ? "—" : car.getGearbox())
                .append("；能源类型：").append(car.getFuelType() == null ? "—" : car.getFuelType()).append("\n");
        sb.append("1.4 取车门店：").append(storeLine).append("\n");
        sb.append("1.5 车辆交接：取车、还车时双方应共同检查车辆外观、内饰、随车工具及备胎，并由双方确认。交接确认单与本合同具有同等法律效力。\n\n");

        sb.append("第二条 租赁期限\n");
        sb.append("2.1 起租日期：").append(order.getStartDate().format(df)).append("\n");
        sb.append("2.2 归还日期：").append(order.getEndDate().format(df)).append("\n");
        sb.append("2.3 租赁天数：").append(order.getDays()).append(" 天（自起租日零时起至归还日二十四时止，不足一日按一日计）。\n");
        sb.append("2.4 续租与逾期：乙方需续租的，应至少提前24小时向甲方提出申请，经甲方同意并办理续租手续后方可继续使用；未经同意逾期还车的，每逾期一日按日租金的150%支付超期车辆使用费，并承担由此给甲方造成的损失。\n\n");

        sb.append("第三条 租金、押金与结算\n");
        sb.append("3.1 日租金：人民币 ").append(money(dailyPrice)).append(" 元/天。\n");
        sb.append("3.2 租金总额：人民币 ").append(money(total)).append(" 元（大写：").append(toChineseAmount(total)).append("）。\n");
        sb.append("3.3 车辆押金：人民币 ").append(money(deposit)).append(" 元（大写：").append(toChineseAmount(deposit)).append("）。\n");
        sb.append("3.4 付款方式：乙方应于取车前一次性支付租金及押金，合计人民币 ").append(money(payable)).append(" 元（大写：").append(toChineseAmount(payable)).append("）。\n");
        sb.append("3.5 还车验收与退款：租赁期满，乙方按时还车且车辆验收无误、无交通违法未处理记录的，甲方应于15个工作日内将押金无息原路退还。押金可用于抵扣车辆损坏维修费、超期使用费、交通违法罚款及违约金等乙方应付费用，不足部分甲方有权向乙方追偿。\n\n");

        sb.append("第四条 甲方的权利与义务\n");
        sb.append("4.1 甲方保证对租赁车辆享有合法的所有权或处分权，车辆证照齐全、手续完备，符合国家规定的租赁条件，并处于适租状态。\n");
        sb.append("4.2 甲方按约定向乙方交付车辆，并如实告知车辆性能、操作规范及使用注意事项。\n");
        sb.append("4.3 甲方负责租赁车辆的正常保养和年检。因车辆自身原因发生故障的，乙方应及时通知甲方，甲方应在合理时限内提供救援或更换同级别车辆。\n");
        sb.append("4.4 甲方有权对乙方使用车辆的情况进行必要监督，发现乙方违反约定使用车辆的，有权要求乙方立即纠正；乙方拒不纠正的，甲方有权解除合同并收回车辆。\n\n");

        sb.append("第五条 乙方的权利与义务\n");
        sb.append("5.1 乙方应持有中华人民共和国有效机动车驾驶证（C1及以上，驾龄满1年），取车时须出示本人有效身份证、驾驶证原件，供甲方核验。\n");
        sb.append("5.2 乙方应按车辆操作规范及交通法规驾驶车辆，不得转租、转借、抵押、质押车辆，不得用于营运、竞赛、测试等非约定用途，不得酒后驾驶、吸食毒品后驾驶或疲劳驾驶。\n");
        sb.append("5.3 乙方应妥善保管车辆及随车物品，承担租赁期间车辆的保管责任。因乙方保管不善造成车辆毁损、灭失或被盗的，乙方应承担相应赔偿责任。\n");
        sb.append("5.4 乙方应按约定时间、地点归还车辆并配合甲方验车。还车时车辆应保持清洁，车内不得遗留违禁物品。\n");
        sb.append("5.5 租赁期间发生的交通事故、交通违法等责任，由乙方依法承担；甲方有权配合相关机关调查处理。\n\n");

        sb.append("第六条 保险与事故处理\n");
        sb.append("6.1 甲方已为租赁车辆投保机动车交通事故责任强制保险及商业第三者责任险，保险责任范围及免赔额以保险单约定为准。乙方可在取车时自愿选择购买不计免赔险等附加保险。\n");
        sb.append("6.2 租赁期间发生交通事故的，乙方应立即停车、保护现场、抢救受伤人员及财产，并向公安机关交通管理部门报案、向保险人报案（同时通知甲方），不得擅自撤离现场或私下协商处理。\n");
        sb.append("6.3 因乙方原因造成的保险赔偿范围之外的费用（含免赔额、车辆折旧费、停运损失等），由乙方承担。\n");
        sb.append("6.4 车辆在租赁期间发生法律规定或保险合同约定的免责情形（如酒后驾驶、无证驾驶、故意行为等）的，保险人不承担赔偿责任，由此造成的全部损失由乙方承担。\n\n");

        sb.append("第七条 交通违法处理\n");
        sb.append("7.1 租赁期间发生的交通违法记录，由乙方负责处理并承担全部罚款及记分。\n");
        sb.append("7.2 乙方应在还车后15日内处理完毕；逾期未处理的，甲方有权代为处理，相关费用及合理代办费从押金中扣除。存在未处理交通违法记录的，甲方有权暂缓退还押金直至处理完毕。\n\n");

        sb.append("第八条 违约责任\n");
        sb.append("8.1 甲方未按约定交付车辆的，应承担由此给乙方造成的直接损失。\n");
        sb.append("8.2 乙方逾期还车的，每逾期一日按日租金的150%支付超期车辆使用费；逾期超过3日的，甲方有权解除合同并收回车辆，乙方应赔偿甲方因此遭受的损失。\n");
        sb.append("8.3 乙方擅自转租、转借车辆，或将车辆用于违法活动的，甲方有权立即解除合同并收回车辆，已收取的租金不予退还，乙方还应承担相应违约责任。\n");
        sb.append("8.4 任何一方违反本合同约定，应赔偿守约方因此遭受的直接损失。\n\n");

        sb.append("第九条 合同的变更、解除与争议解决\n");
        sb.append("9.1 经双方协商一致，可以书面方式变更或解除本合同。\n");
        sb.append("9.2 因不可抗力导致合同无法履行的，双方互不承担违约责任，但应在合理期限内通知对方并提供相关证明。\n");
        sb.append("9.3 因本合同发生的争议，双方应友好协商解决；协商不成的，任何一方均可向甲方所在地有管辖权的人民法院提起诉讼。\n\n");

        sb.append("第十条 其他约定\n");
        sb.append("10.1 本合同自双方签字（盖章）之日起生效，一式两份，甲乙双方各执一份，具有同等法律效力。\n");
        sb.append("10.2 本合同未尽事宜，双方可另行签订补充协议，补充协议与本合同具有同等法律效力。\n");
        sb.append("10.3 本合同为系统依据订单信息自动生成的电子文本；乙方取车时签署的《车辆交接确认单》为本合同不可分割的组成部分。\n");
        sb.append("10.4 乙方确认其提供的个人信息真实、有效，并同意甲方在履行本合同所必需的范围内使用该等信息。\n\n");

        sb.append("（以下无正文）\n\n");
        sb.append("甲方（盖章）：智慧租车有限公司\n");
        sb.append("委托代表（签字）：________________\n\n");
        sb.append("乙方（签字）：").append(user.getNickname()).append("\n");
        sb.append("身份证号：________________\n\n");
        sb.append("签订日期：").append(signTime.format(df)).append("\n");
        return sb.toString();
    }

    /**
     * 人民币金额转大写（支持到分）。
     */
    private String toChineseAmount(BigDecimal amount) {
        if (amount == null) {
            return "零元整";
        }
        BigDecimal v = amount.setScale(2, RoundingMode.HALF_UP);
        boolean negative = v.signum() < 0;
        if (negative) {
            v = v.negate();
        }
        String[] digits = {"零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖"};
        String[] units = {"", "拾", "佰", "仟"};
        String[] bigUnits = {"", "万", "亿", "兆"};
        long fen = v.movePointRight(2).longValue();
        long yuan = fen / 100;
        int jiao = (int) ((fen / 10) % 10);
        int fenDigit = (int) (fen % 10);

        StringBuilder sb = new StringBuilder();
        if (negative) {
            sb.append("负");
        }
        if (yuan == 0) {
            sb.append("零元");
        } else {
            String s = String.valueOf(yuan);
            int len = s.length();
            int groupCount = (len + 3) / 4;
            StringBuilder out = new StringBuilder();
            for (int gi = groupCount - 1; gi >= 0; gi--) {
                int end = len - gi * 4;
                int start = Math.max(0, end - 4);
                String g = s.substring(start, end);
                StringBuilder gb = new StringBuilder();
                boolean zeroSeen = false;
                for (int j = 0; j < g.length(); j++) {
                    int d = g.charAt(j) - '0';
                    int pos = g.length() - 1 - j;
                    if (d == 0) {
                        zeroSeen = true;
                    } else {
                        if (zeroSeen && gb.length() > 0) {
                            gb.append("零");
                        }
                        gb.append(digits[d]).append(units[pos]);
                        zeroSeen = false;
                    }
                }
                if (gb.length() > 0) {
                    if (out.length() > 0 && Integer.parseInt(g) < 1000 && !out.toString().endsWith("零")) {
                        out.append("零");
                    }
                    out.append(gb).append(bigUnits[gi]);
                }
            }
            sb.append(out).append("元");
        }
        if (jiao == 0 && fenDigit == 0) {
            sb.append("整");
        } else {
            if (jiao > 0) {
                sb.append(digits[jiao]).append("角");
            } else {
                sb.append("零");
            }
            if (fenDigit > 0) {
                sb.append(digits[fenDigit]).append("分");
            }
        }
        return sb.toString();
    }

    public void delete(Long id) {
        contractMapper.deleteById(id);
    }
}
