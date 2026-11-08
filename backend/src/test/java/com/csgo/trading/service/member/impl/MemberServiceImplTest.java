package com.csgo.trading.service.member.impl;

import com.csgo.trading.entity.member.MemberSubscription;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.mapper.member.MemberSubscriptionMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.user.RbacService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员开通与续期规则测试。
 * <p>
 * 重点覆盖订阅支付依赖的顺延语义：同等级未过期时在剩余到期时间上累加，
 * 升级、降级或已过期时从当前时间重新起算，避免用户续费时剩余天数被覆盖。
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class MemberServiceImplTest {

    private static final Long USER_ID = 7L;
    private static final int DAYS_PER_MONTH = 30;

    @Mock
    private UserMapper userMapper;
    @Mock
    private MemberSubscriptionMapper memberSubscriptionMapper;
    @Mock
    private MemberPlanService memberPlanService;
    @Mock
    private MemberQuotaService memberQuotaService;
    @Mock
    private RbacService rbacService;

    @InjectMocks
    private MemberServiceImpl memberService;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
    }

    /**
     * 构造指定等级与到期时间的用户。
     * @param level 会员等级
     * @param expireTime 到期时间，可空
     * @return 用户实体
     */
    private User user(String level, LocalDateTime expireTime) {
        User user = new User();
        user.setId(USER_ID);
        user.setUsername("tester");
        user.setRole("USER");
        user.setMemberLevel(level);
        user.setMemberExpireTime(expireTime);
        return user;
    }

    @Test
    @DisplayName("同等级未过期续费：在剩余到期时间上顺延，不覆盖剩余天数")
    void renewSameLevelExtendsFromExistingExpire() {
        LocalDateTime expire = LocalDateTime.now().plusDays(10);
        when(userMapper.selectById(USER_ID)).thenReturn(user("PLUS", expire));

        LocalDateTime end = memberService.apply(USER_ID, "PLUS", DAYS_PER_MONTH, null,
                MemberSubscription.SOURCE_PAY, null, null, "支付续费");

        assertEquals(expire.plusDays(DAYS_PER_MONTH), end);
    }

    @Test
    @DisplayName("已过期后再次购买：从当前时间重新起算")
    void repurchaseAfterExpiredStartsFromNow() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("PLUS", LocalDateTime.now().minusDays(3)));
        LocalDateTime before = LocalDateTime.now();

        LocalDateTime end = memberService.apply(USER_ID, "PLUS", DAYS_PER_MONTH, null,
                MemberSubscription.SOURCE_PAY, null, null, "支付续费");

        assertTrue(end.isAfter(before.plusDays(DAYS_PER_MONTH - 1)));
        assertTrue(end.isBefore(LocalDateTime.now().plusDays(DAYS_PER_MONTH + 1)));
    }

    @Test
    @DisplayName("升级到更高档位：从当前时间起算，不继承原档位剩余天数")
    void upgradeStartsFromNow() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("PLUS", LocalDateTime.now().plusDays(20)));
        LocalDateTime before = LocalDateTime.now();

        LocalDateTime end = memberService.apply(USER_ID, "PRO", DAYS_PER_MONTH, null,
                MemberSubscription.SOURCE_PAY, null, null, "支付升级");

        assertTrue(end.isBefore(before.plusDays(DAYS_PER_MONTH + 1)));
    }

    @Test
    @DisplayName("降为免费档位：清空到期时间")
    void downgradeToFreeClearsExpire() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("PLUS", LocalDateTime.now().plusDays(20)));

        assertNull(memberService.apply(USER_ID, "FREE", null, null,
                MemberSubscription.SOURCE_ADMIN, null, 1L, "管理员降级"));
    }

    @Test
    @DisplayName("时长为 0 或负数时拒绝开通")
    void rejectsNonPositiveDuration() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("FREE", null));

        assertThrows(RuntimeException.class, () -> memberService.apply(USER_ID, "PLUS", 0, null,
                MemberSubscription.SOURCE_PAY, null, null, "支付"));
    }

    @Test
    @DisplayName("到期时间必须晚于当前时间")
    void rejectsPastExpireTime() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("FREE", null));

        assertThrows(RuntimeException.class, () -> memberService.apply(USER_ID, "PLUS", null,
                LocalDateTime.now().minusHours(1), MemberSubscription.SOURCE_PAY, null, null, "支付"));
    }

    @Test
    @DisplayName("支付续费写入的订阅记录来源为 PAY 且等级正确")
    void paySubscriptionRecordsSource() {
        when(userMapper.selectById(USER_ID)).thenReturn(user("PRO", LocalDateTime.now().plusDays(5)));

        memberService.apply(USER_ID, "PRO", DAYS_PER_MONTH, null,
                MemberSubscription.SOURCE_PAY, null, null, "支付订单 20260101000011234");

        ArgumentCaptor<MemberSubscription> captor = ArgumentCaptor.forClass(MemberSubscription.class);
        verify(memberSubscriptionMapper).insert(captor.capture());
        MemberSubscription saved = captor.getValue();
        assertEquals(MemberSubscription.SOURCE_PAY, saved.getSource());
        assertEquals("PRO", saved.getLevel());
        assertEquals(USER_ID, saved.getUserId());
        assertNull(saved.getCodeId());
        assertNull(saved.getOperatorId());
        // 原到期时间还剩 5 天，续费 30 天后应晚于「今天起 30 天」
        assertTrue(saved.getEndTime().isAfter(LocalDateTime.now().plusDays(DAYS_PER_MONTH)));
    }
}
